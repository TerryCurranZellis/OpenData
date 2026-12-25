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
# Explicit strict UTF-8 on both PowerShell 5.1 and 7; never use the host ANSI code page.
$utf8 = [System.Text.UTF8Encoding]::new($false, $true)
Get-ChildItem -LiteralPath $RepositoryPath -Filter '*.java' -File -Recurse |
    Where-Object { $_.FullName -notmatch '[\\/]target[\\/]' } | ForEach-Object {
        $bytes = [System.IO.File]::ReadAllBytes($_.FullName)
        $offset = 0
        if ($bytes.Length -ge 3 -and $bytes[0] -eq 0xEF -and
            $bytes[1] -eq 0xBB -and $bytes[2] -eq 0xBF) {
            $offset = 3
        }
        # Decode only UTF-8. UTF-16/32 signatures or invalid bytes must fail,
        # rather than rewriting a file in an incorrectly inferred encoding.
        if (($bytes.Length -ge 2 -and
                (($bytes[0] -eq 0xFF -and $bytes[1] -eq 0xFE) -or
                 ($bytes[0] -eq 0xFE -and $bytes[1] -eq 0xFF))) -or
            ($bytes.Length -ge 4 -and $bytes[0] -eq 0 -and $bytes[1] -eq 0 -and
                $bytes[2] -eq 0xFE -and $bytes[3] -eq 0xFF)) {
            throw ('Unexpected Unicode BOM in UTF-8 Java source: {0}' -f $_.FullName)
        }
        $content = $utf8.GetString($bytes, $offset, $bytes.Length - $offset)
        $updated = $content -replace '(@version\s+)\d+\.\d+\.\d+', ('${1}' + $Version)
        if ($updated -cne $content) {
            [System.IO.File]::WriteAllText($_.FullName, $updated, $utf8)
        }
    }
# Documentation version in config/documentation.json is deliberately independent.
