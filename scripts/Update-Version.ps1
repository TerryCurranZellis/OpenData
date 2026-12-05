<#
.SYNOPSIS
Updates Java Javadoc @version tags independently of the document version.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory)] [ValidatePattern('^\d+\.\d+\.\d+$')] [string] $Version,
    [string] $RepositoryPath = (Split-Path -Parent $PSScriptRoot)
)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
Get-ChildItem -LiteralPath $RepositoryPath -Filter '*.java' -File -Recurse |
    Where-Object { $_.FullName -notmatch '[\\/]target[\\/]' } | ForEach-Object {
        $content = Get-Content -LiteralPath $_.FullName -Raw
        $updated = $content -replace '(@version\s+)\d+\.\d+\.\d+', ('${1}' + $Version)
        if ($updated -cne $content) {
            [System.IO.File]::WriteAllText($_.FullName, $updated, [System.Text.UTF8Encoding]::new($false))
        }
    }
# Documentation version in config/documentation.json is deliberately independent.
