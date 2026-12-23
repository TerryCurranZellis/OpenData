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

Push-Location $RepositoryPath
try {
    $target = Join-Path $RepositoryPath 'target'
    $input = Join-Path $target 'jpackage-input'
    $destination = Join-Path $target 'jpackage'
    Remove-Item -LiteralPath $input -Recurse -Force -ErrorAction SilentlyContinue

    if ([string]::IsNullOrWhiteSpace($Version)) {
        $Version = [string] $project.project.version
    }
    if (-not $SkipBuild) {
        & $maven.Path clean install
        if ($LASTEXITCODE -ne 0) {
            throw "Maven build failed with exit code $LASTEXITCODE"
        }
    }
    & $maven.Path -pl opendata-launcher dependency:copy-dependencies `
        "-DincludeScope=runtime" `
        "-DoutputDirectory=$input"
    if ($LASTEXITCODE -ne 0) {
        throw "Launcher runtime dependency copy failed with exit code $LASTEXITCODE"
    }

    New-Item -ItemType Directory -Path $input -Force | Out-Null
    New-Item -ItemType Directory -Path $destination -Force | Out-Null

    $coreTarget = Join-Path $RepositoryPath 'opendata-core\target'
    $applicationJar = Get-ChildItem -LiteralPath $coreTarget -Filter '*.jar' -File |
        Where-Object {
            $_.Name -notmatch '(-sources|-javadoc|original-).*\.jar$' -and
            $_.DirectoryName -eq $coreTarget
        } |
        Sort-Object LastWriteTime -Descending |
        Select-Object -First 1

    if ($null -eq $applicationJar) {
        throw 'Unable to locate the built OpenData application JAR in opendata-core/target.'
    }
    Copy-Item -LiteralPath $applicationJar.FullName -Destination $input -Force

    $compiledHelp = Join-Path $RepositoryPath 'docs\build\OpenData-User-Guide.chm'
    if (-not $SkipHelpBuild) {
        # Build only the end-user CHM; no PDF or other manuals are required.
        $documentationScript = Join-Path $RepositoryPath 'scripts\Invoke-Documentation.ps1'
        . $documentationScript
        Invoke-Documentation -ProjectRoot $RepositoryPath -Action Build -Document UserGuide -Format Chm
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
    @(
        "main-jar=$($applicationJar.Name)"
        'main-class=com.towermarsh.opendata.OpenData'
        'win-console=true'
        'description=OpenData command-line interface'
        $(if (Test-Path -LiteralPath $icon) { "icon=$icon" })
    ) | Where-Object { -not [string]::IsNullOrWhiteSpace($_) } |
        Set-Content -LiteralPath $cliProperties -Encoding UTF8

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

    Write-Host "Running jpackage --type $Type"
    & $jpackage.Path @arguments
    if ($LASTEXITCODE -ne 0) {
        throw "jpackage failed with exit code $LASTEXITCODE"
    }

    Write-Host "Package output: $destination"
} finally {
    Pop-Location
}
