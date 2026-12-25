# Copyright © 2026 Terry Curran
# SPDX-License-Identifier: Apache-2.0
# Version: 4.6.0
#Requires -Version 5.1
<#
.SYNOPSIS
Validates the expected generated manual files and their basic format signatures.
.DESCRIPTION
Checks every selected format for every discovered manifest. This is a structural
output check, not a substitute for visual inspection, CHM navigation or link
testing. Run after a clean documentation build.
#>
[CmdletBinding()]
param(
    [string] $ProjectRoot = (Split-Path -Parent $PSScriptRoot),
    [ValidateSet('Html', 'Docx', 'Pdf', 'Chm')]
    [string[]] $Format = @('Html', 'Docx', 'Pdf', 'Chm')
)
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path -LiteralPath $ProjectRoot).Path
$config = Get-Content -LiteralPath (Join-Path $root 'config/documentation.json') -Raw -Encoding UTF8 | ConvertFrom-Json
$build = Join-Path $root $config.buildDirectory
$manifestDirectory = Join-Path $root $config.manifestDirectory
$manifests = @(Get-ChildItem -LiteralPath $manifestDirectory -Filter $config.manifestPattern -File)
if ($manifests.Count -eq 0) { throw 'No documentation manifests found.' }
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$results = New-Object 'System.Collections.Generic.List[object]'
$failures = New-Object 'System.Collections.Generic.List[string]'
foreach ($manifestFile in $manifests) {
    $manifest = Get-Content -LiteralPath $manifestFile.FullName -Raw -Encoding UTF8 | ConvertFrom-Json
    $base = [IO.Path]::GetFileNameWithoutExtension([string]$manifest.output)
    if ([string]::IsNullOrWhiteSpace($base)) { throw "Invalid manifest output: $($manifestFile.Name)" }
    foreach ($kind in ($Format | Select-Object -Unique)) {
        $file = Join-Path $build ($base + '.' + $kind.ToLowerInvariant())
        try {
            if (-not (Test-Path -LiteralPath $file -PathType Leaf)) { throw 'Missing output' }
            $item = Get-Item -LiteralPath $file
            if ($item.Length -lt 5) { throw 'Empty or truncated output' }
            switch ($kind) {
                'Html' {
                    $html = Get-Content -LiteralPath $file -Raw -Encoding UTF8
                    if ($html -notmatch '(?i)<html\b' -or $html -notmatch '(?i)</html\s*>') {
                        throw 'Expected a complete HTML document'
                    }
                }
                'Docx' {
                    $zip = [IO.Compression.ZipFile]::OpenRead($file)
                    try {
                        foreach ($part in @('[Content_Types].xml', 'word/document.xml', 'word/styles.xml', 'word/settings.xml')) {
                            $entry = $zip.GetEntry($part)
                            if ($null -eq $entry -or $entry.Length -eq 0) { throw "Missing DOCX part: $part" }
                            $stream = $entry.Open()
                            try {
                                $xml = New-Object Xml.XmlDocument
                                $xml.XmlResolver = $null
                                $xml.Load($stream)
                            } finally { $stream.Dispose() }
                        }
                    } finally { $zip.Dispose() }
                }
                default {
                    $stream = [IO.File]::OpenRead($file)
                    try {
                        $bytes = New-Object byte[] 5
                        if ($stream.Read($bytes, 0, $bytes.Length) -ne 5) { throw 'Truncated header' }
                        $header = [Text.Encoding]::ASCII.GetString($bytes)
                        if ($kind -eq 'Pdf' -and -not $header.StartsWith('%PDF-')) { throw 'Invalid PDF signature' }
                        if ($kind -eq 'Chm' -and -not $header.StartsWith('ITSF')) { throw 'Invalid CHM signature' }
                    } finally { $stream.Dispose() }
                }
            }
            $results.Add([pscustomobject]@{
                Document = $manifest.id
                Format = $kind
                Bytes = $item.Length
                Status = 'PASS'
                SHA256 = (Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash
            })
        } catch {
            $failures.Add(('{0}: {1}' -f $file, $_.Exception.Message))
        }
    }
}
$results | Format-Table Document, Format, Bytes, Status -AutoSize | Out-String | Write-Output
$results | Format-List Document, Format, SHA256 | Out-String | Write-Output
if ($failures.Count -gt 0) {
    throw ("Documentation output validation failed:`n" + ($failures -join [Environment]::NewLine))
}
Write-Output ('Verified {0} output file(s) across {1} manifest(s).' -f $results.Count, $manifests.Count)
