<#
.SYNOPSIS
Checks Update-Version.ps1 against isolated UTF-8 and invalid encoding fixtures.
.DESCRIPTION
Runs without touching the repository source files. Compatible with Windows
PowerShell 5.1 and PowerShell 7. Throws on any assertion failure.
#>
[CmdletBinding()]
param()
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$updater = Join-Path $PSScriptRoot 'Update-Version.ps1'
$root = Join-Path ([System.IO.Path]::GetTempPath()) ('opendata-encoding-' + [guid]::NewGuid().ToString('N'))
$utf8 = [System.Text.UTF8Encoding]::new($false, $true)
try {
    New-Item -ItemType Directory -Path $root | Out-Null
    # Construct non-ASCII content without relying on this script's source encoding.
    $sample = 'Caf' + [char]0x00E9 + ' ' + [char]0x00A3 + ' ' + [char]0x20AC + ' ' +
        [char]::ConvertFromUtf32(0x1F680)
    $original = "/** $sample @version 1.2.3 */`r`nclass Example {}`r`n"
    $expected = $original.Replace('1.2.3', '4.6.0')
    $file = Join-Path $root 'Example.java'
    foreach ($bom in @($false, $true)) {
        [byte[]] $bytes = $utf8.GetBytes($original)
        if ($bom) {
            [byte[]] $bytes = @(0xEF, 0xBB, 0xBF) + $bytes
        }
        [System.IO.File]::WriteAllBytes($file, $bytes)
        & $updater -Version '4.6.0' -RepositoryPath $root
        [byte[]] $actual = [System.IO.File]::ReadAllBytes($file)
        if ([Convert]::ToBase64String($actual) -cne [Convert]::ToBase64String($utf8.GetBytes($expected))) {
            throw 'UTF-8 version rewrite did not preserve text or line endings.'
        }
    }
    foreach ($hex in @('FF', 'FFFE6100', 'EFBBBFEDA080', '0000FEFF')) {
        [byte[]] $invalid = for ($i = 0; $i -lt $hex.Length; $i += 2) {
            [Convert]::ToByte($hex.Substring($i, 2), 16)
        }
        [System.IO.File]::WriteAllBytes($file, $invalid)
        $rejected = $false
        try {
            & $updater -Version '4.6.0' -RepositoryPath $root
        }
        catch {
            $rejected = $true
        }
        if (-not $rejected) {
            throw 'Invalid or conflicting encoding was not rejected.'
        }
        if ([Convert]::ToBase64String([System.IO.File]::ReadAllBytes($file)) -cne [Convert]::ToBase64String($invalid)) {
            throw 'Invalid source bytes were modified.'
        }
    }
    Write-Output 'UTF-8 version update fixtures passed.'
}
finally {
    if (Test-Path -LiteralPath $root) {
        Remove-Item -LiteralPath $root -Recurse -Force
    }
}
