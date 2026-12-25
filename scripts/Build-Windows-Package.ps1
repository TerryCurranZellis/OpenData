<#
.SYNOPSIS
Builds a Windows jpackage image or installer for OpenData.

.DESCRIPTION
Creates a normal GUI launcher named OpenData and an additional console launcher
named OpenData-CLI. The same com.towermarsh.opendata.OpenData entry point is
used by both launchers; the main program selects GUI or CLI behaviour from the
arguments.

The default Type is app-image so the generated application can be acceptance
-tested before an EXE/MSI installer is produced.
#>
[CmdletBinding()]
param(
    [Parameter()]
    [ValidateSet('app-image', 'exe', 'msi')]
    [string] $Type = 'app-image',

    [Parameter()]
    [string] $Version = '',

    [Parameter()]
    [string] $RepositoryPath = (Get-Location).Path,

    [Parameter()]
    [switch] $SkipBuild,

    [Parameter()]
    [switch] $SkipHelpBuild
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$RepositoryPath = (Resolve-Path -LiteralPath $RepositoryPath).Path
$pom = Join-Path $RepositoryPath 'pom.xml'
if (-not (Test-Path -LiteralPath $pom -PathType Leaf)) {
    throw "OpenData pom.xml was not found below $RepositoryPath"
}

$maven = Get-Command 'mvn.cmd' -ErrorAction SilentlyContinue
if ($null -eq $maven) {
    $maven = Get-Command 'mvn' -ErrorAction SilentlyContinue
}
if ($null -eq $maven) {
    throw 'Maven was not found on PATH.'
}

$jpackage = Get-Command 'jpackage.exe' -ErrorAction SilentlyContinue
if ($null -eq $jpackage) {
    $jpackage = Get-Command 'jpackage' -ErrorAction SilentlyContinue
}
if ($null -eq $jpackage) {
    throw 'jpackage was not found. Run this script with the OpenData build JDK on PATH (currently JDK 27 or later).'
}

# Packaging uses the build JDK, not the application's lower runtime floor.
[xml] $project = Get-Content -LiteralPath $pom -Raw -Encoding UTF8
$minimumBuildJdk = [int] $project.project.properties.'opendata.java.build.minimum'
if ($minimumBuildJdk -le 0) {
    throw 'The parent POM must declare opendata.java.build.minimum.'
}
$jpackageVersion = (& $jpackage.Path --version | Out-String).Trim()
if ($LASTEXITCODE -ne 0 -or $jpackageVersion -notmatch '^\s*(\d+)(?:[.\s+-]|$)') {
    throw "Unable to determine jpackage JDK version: $jpackageVersion"
}
if ([int] $Matches[1] -lt $minimumBuildJdk) {
    throw "jpackage $jpackageVersion is too old. Use JDK $minimumBuildJdk or later."
}
Write-Host "Packaging JDK: $jpackageVersion (minimum $minimumBuildJdk)"

# Resolve the CI-friendly parent version. Do not label a package with a
# version different from its built application.
$projectVersion = [string] $project.project.version
if ($projectVersion -eq '${revision}') {
    $projectVersion = [string] $project.project.properties.revision
}
if ($projectVersion -notmatch '^\d+\.\d+\.\d+$') {
    throw "Expected a numeric release version in the parent POM; found '$projectVersion'."
}
if ([string]::IsNullOrWhiteSpace($Version)) {
    $Version = $projectVersion
} elseif ($Version -ne $projectVersion) {
    throw "Package version '$Version' must match the Maven revision '$projectVersion'."
}
Write-Host "Packaging OpenData $Version"

Push-Location $RepositoryPath
try {
    $target = Join-Path $RepositoryPath 'target'
    $input = Join-Path $target 'jpackage-input'
    $destination = Join-Path $target 'jpackage'
    Remove-Item -LiteralPath $input -Recurse -Force -ErrorAction SilentlyContinue

    if (-not $SkipBuild) {
        & $maven.Path '-Dquality.failOnViolation=true' "-Drevision=$Version" clean install
        if ($LASTEXITCODE -ne 0) {
            throw "Maven build failed with exit code $LASTEXITCODE"
        }
    }
    & $maven.Path "-Drevision=$Version" -pl opendata-launcher dependency:copy-dependencies `
        "-DincludeScope=runtime" `
        "-DoutputDirectory=$input"
    if ($LASTEXITCODE -ne 0) {
        throw "Launcher runtime dependency copy failed with exit code $LASTEXITCODE"
    }

    New-Item -ItemType Directory -Path $input -Force | Out-Null
    New-Item -ItemType Directory -Path $destination -Force | Out-Null

    # Reject stale installed sibling artifacts rather than packaging mixed builds.
    foreach ($module in @('opendata-api', 'opendata-core', 'opendata-plugins', 'opendata-launcher')) {
        $jarName = "$module-$Version.jar"
        $builtJar = Join-Path $RepositoryPath "$module/target/$jarName"
        $stagedJar = Join-Path $input $jarName
        if (-not (Test-Path -LiteralPath $builtJar -PathType Leaf)) {
            throw "Missing built reactor artifact: $builtJar. Run the strict reactor install first."
        }
        if ($module -eq 'opendata-launcher') {
            # copy-dependencies omits the invoking project's own JAR.
            Copy-Item -LiteralPath $builtJar -Destination $stagedJar -Force
        }
        if (-not (Test-Path -LiteralPath $stagedJar -PathType Leaf)) {
            throw "Missing staged reactor artifact: $stagedJar"
        }
        if ((Get-FileHash -LiteralPath $builtJar -Algorithm SHA256).Hash -ne
            (Get-FileHash -LiteralPath $stagedJar -Algorithm SHA256).Hash) {
            throw "Installed/staged artifact differs from the built JAR: $module. Reinstall the reactor."
        }
    }
    $expectedJars = @('opendata-api', 'opendata-core', 'opendata-plugins', 'opendata-launcher') |
        ForEach-Object { "$_-$Version.jar" }
    $unexpectedJars = @(Get-ChildItem -LiteralPath $input -Filter 'opendata-*.jar' -File |
        Where-Object { $_.Name -notin $expectedJars })
    if ($unexpectedJars.Count -gt 0) {
        throw "Unexpected OpenData JARs in package input: $($unexpectedJars.Name -join ', ')"
    }
    $applicationJar = Get-Item -LiteralPath (Join-Path $input "opendata-core-$Version.jar")
    # Preserve the established Core main class for both Windows launchers.

    $compiledHelp = Join-Path $RepositoryPath 'docs\build\OpenData-User-Guide.chm'
    if (-not $SkipHelpBuild) {
        # Build only the end-user CHM; no PDF or other manuals are required.
        $documentationScript = Join-Path $RepositoryPath 'scripts\Invoke-Documentation.ps1'
        . $documentationScript
        Invoke-Documentation -ProjectRoot $RepositoryPath -Action Build -Document UserGuide -Format Chm -FailOnWarning
    }
    if ((Test-Path -LiteralPath $compiledHelp -PathType Leaf) -and
        (Get-Item -LiteralPath $compiledHelp).Length -gt 0) {
        $helpDirectory = Join-Path $input 'help'
        New-Item -ItemType Directory -Path $helpDirectory -Force | Out-Null
        Copy-Item -LiteralPath $compiledHelp -Destination $helpDirectory -Force
        Write-Host "Included compiled Help: $compiledHelp"
    } elseif ($SkipHelpBuild) {
        Write-Warning 'User Guide CHM was not found. The packaged GUI will use its built-in JavaFX help fallback.'
    } else {
        throw "User Guide CHM was not created: $compiledHelp"
    }

    $icon = Join-Path $RepositoryPath 'opendata-core\src\main\resources\opendata-icon-multisize.ico'
    $cliProperties = Join-Path $target 'OpenData-CLI.properties'
    $launcherProperties = @(
        "main-jar=$($applicationJar.Name)"
        'main-class=com.towermarsh.opendata.OpenData'
        'win-console=true'
        'description=OpenData command-line interface'
        $(if (Test-Path -LiteralPath $icon) { "icon=$($icon.Replace('\', '/'))" })
    ) | Where-Object { -not [string]::IsNullOrWhiteSpace($_) }
    # Avoid the Windows PowerShell UTF-8 BOM in Java properties.
    [IO.File]::WriteAllLines($cliProperties, [string[]] $launcherProperties, (New-Object Text.UTF8Encoding($false)))

    $arguments = @(
        '--type', $Type,
        '--name', 'OpenData',
        '--app-version', $Version,
        '--description', 'OpenData Processing Framework',
        '--input', $input,
        '--dest', $destination,
        '--main-jar', $applicationJar.Name,
        '--main-class', 'com.towermarsh.opendata.OpenData',
        '--add-launcher', "OpenData-CLI=$cliProperties"
    )

    if (Test-Path -LiteralPath $icon) {
        $arguments += @('--icon', $icon)
    }

    if ($Type -in @('exe', 'msi')) {
        $license = Join-Path $RepositoryPath 'LICENSE'
        if (Test-Path -LiteralPath $license -PathType Leaf) {
            $arguments += @('--license-file', $license)
        }
        $arguments += @('--win-menu', '--win-shortcut')
    }

    # jpackage will not overwrite an existing application image. Remove only
    # the generated image, not other installer files in the destination.
    # Delay cleanup until build inputs and Help have been prepared successfully.
    if ($Type -eq 'app-image') {
        $image = Join-Path $destination 'OpenData'
        if (Test-Path -LiteralPath $image) {
            Write-Host "Removing previous application image: $image"
            try {
                Remove-Item -LiteralPath $image -Recurse -Force -ErrorAction Stop
            } catch {
                throw "Cannot remove previous application image '$image'. Close OpenData and any processes using it, then retry. $($_.Exception.Message)"
            }
            if (Test-Path -LiteralPath $image) {
                throw "Previous application image still exists: $image"
            }
        }
    }

    Write-Host "Running jpackage --type $Type"
    & $jpackage.Path @arguments
    if ($LASTEXITCODE -ne 0) {
        throw "jpackage failed with exit code $LASTEXITCODE"
    }

    Write-Host "Package output: $destination"
} finally {
    Pop-Location
}
