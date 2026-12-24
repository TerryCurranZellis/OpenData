# Copyright (c) 2026 Terry Curran
# SPDX-License-Identifier: Apache-2.0
# Version: 4.6.0
#Requires -Version 5.1
<#
.SYNOPSIS
Compiles the documentation examples independently against the built API.
.DESCRIPTION
Requires a successful reactor install on the build JDK. Does not register or
execute examples. Enforces compiler warnings and private DocLint.
#>
[CmdletBinding()]
param(
    [string] $ProjectRoot = (Split-Path -Parent $PSScriptRoot)
)
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path -LiteralPath $ProjectRoot).Path
[xml]$pom = Get-Content -LiteralPath (Join-Path $root 'pom.xml') -Raw -Encoding UTF8
$release = [string]$pom.project.properties.'maven.compiler.release'
if ($release -notmatch '^\d+$') { throw 'Invalid Maven compiler release.' }
$api = (Resolve-Path -LiteralPath (Join-Path $root 'opendata-api/target/classes')).Path
$javac = Get-Command javac -CommandType Application -ErrorAction Stop | Select-Object -First 1
foreach ($name in @('examples/example-plugin', 'templates/plugin-java')) {
    $sources = @(Get-ChildItem -LiteralPath (Join-Path $root "docs/$name/src/main/java") -Recurse -Filter '*.java' -File |
        ForEach-Object FullName)
    if ($sources.Count -eq 0) { throw "No example sources: $name" }
    $out = Join-Path $root "target/documentation-examples/$name"
    if (Test-Path -LiteralPath $out) { Remove-Item -LiteralPath $out -Recurse -Force }
    New-Item -ItemType Directory -Path $out -Force | Out-Null
    Write-Output "Compiling $name ($($sources.Count) source files)"
    $previous = $ErrorActionPreference
    try {
        $ErrorActionPreference = 'Continue'
        $PSNativeCommandUseErrorActionPreference = $false
        & $javac.Source --release $release -encoding UTF-8 -Xlint:all '-Xdoclint:all/private' -Werror -classpath $api -d $out @sources
        $exitCode = $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $previous
    }
    if ($exitCode -ne 0) { throw "Example compilation failed ($exitCode): $name" }
    Write-Output "PASS: $name"
}
Write-Output 'Both documentation examples passed API-only compilation and DocLint.'
