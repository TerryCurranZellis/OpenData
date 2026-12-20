<#
.SYNOPSIS
    Collects Maven dependency and build-tool evidence for ADR-0074.
.DESCRIPTION
    Installs the reactor before collecting reports for each POM. Output is
    local under target/dependency-audit and must be reviewed before sharing.
.PARAMETER SkipInstall
    Use only when matching reactor artifacts have already been installed.
#>
[CmdletBinding()]
param([switch] $SkipInstall)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$maven = Get-Command mvn.cmd -ErrorAction SilentlyContinue
if (-not $maven) { $maven = Get-Command mvn -ErrorAction Stop }

function Invoke-AuditMaven {
    param([string[]] $Arguments, [string] $Log)
    # Windows PowerShell represents redirected native stderr as ErrorRecords.
    # Java/Maven warnings are not failures; use the native exit code instead.
    $previousErrorAction = $ErrorActionPreference
    try {
        $ErrorActionPreference = 'Continue'
        # PowerShell 7 can optionally convert non-zero native exit codes into
        # PowerShell errors. Keep exit-code handling consistent across versions.
        $PSNativeCommandUseErrorActionPreference = $false
        & $maven.Source --batch-mode --no-transfer-progress @Arguments 2>&1 |
            ForEach-Object { $_.ToString() } |
            Tee-Object -FilePath $Log -ErrorAction Stop
        $exitCode = $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $previousErrorAction
    }
    if ($exitCode -ne 0) {
        throw "Maven failed ($exitCode); see $Log"
    }
}

Push-Location $root
try {
    # A clean build deletes target; keep initial build output outside it.
    $buildLog = Join-Path ([IO.Path]::GetTempPath()) ("opendata-dependency-audit-" + [guid]::NewGuid() + ".log")
    if (-not $SkipInstall) {
        Invoke-AuditMaven -Arguments @('clean', 'install', '-Dquality.failOnViolation=true') -Log $buildLog
    }
    $out = Join-Path $root 'target/dependency-audit'
    New-Item -ItemType Directory -Path $out -Force | Out-Null
    if (-not $SkipInstall) {
        Move-Item -LiteralPath $buildLog -Destination (Join-Path $out 'baseline-build.log') -Force
    } else {
        Write-Warning 'Using installed reactor artifacts; confirm they match this source revision.'
    }
    $metadata = Join-Path $out 'environment.txt'
    @("Collected UTC: $([DateTime]::UtcNow.ToString('o'))",
      "OS: $([Environment]::OSVersion.VersionString)",
      "Architecture: $env:PROCESSOR_ARCHITECTURE",
      "SkipInstall: $SkipInstall") | Set-Content -LiteralPath $metadata -Encoding UTF8
    & git rev-parse HEAD | Add-Content -LiteralPath $metadata -Encoding UTF8
    & git status --short | Add-Content -LiteralPath $metadata -Encoding UTF8
    & $maven.Source --version | Add-Content -LiteralPath $metadata -Encoding UTF8
    if ($LASTEXITCODE -ne 0) { throw 'Maven version check failed.' }

    $projects = @('parent', 'opendata-api', 'opendata-core', 'opendata-plugins', 'opendata-launcher')
    foreach ($project in $projects) {
        $pom = if ($project -eq 'parent') { Join-Path $root 'pom.xml' } else { Join-Path $root "$project/pom.xml" }
        $dir = Join-Path $out $project
        New-Item -ItemType Directory -Path $dir -Force | Out-Null
        $common = @('-N', '-f', $pom)
        $effective = Join-Path $dir 'effective-pom.xml'
        $tree = Join-Path $dir 'dependency-tree.txt'
        $runtime = Join-Path $dir 'runtime-dependencies.txt'
        Invoke-AuditMaven -Arguments ($common + @('help:effective-pom', '-Dverbose', "-Doutput=$effective")) -Log (Join-Path $dir 'effective-pom.log')
        Invoke-AuditMaven -Arguments ($common + @('dependency:tree', '-Dverbose', "-DoutputFile=$tree")) -Log (Join-Path $dir 'dependency-tree.log')
        Invoke-AuditMaven -Arguments ($common + @('dependency:list', '-DincludeScope=runtime', '-Dsort=true', "-DoutputFile=$runtime")) -Log (Join-Path $dir 'runtime-dependencies.log')
        Invoke-AuditMaven -Arguments ($common + @('dependency:resolve-plugins')) -Log (Join-Path $dir 'build-plugin-resolution.log')
    }
    Write-Host "Dependency evidence: $out"
} finally {
    Pop-Location
}
