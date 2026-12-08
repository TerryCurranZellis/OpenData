#Requires -Version 5.1
[CmdletBinding()]
param([string] $ProjectRoot = (Split-Path -Parent $PSScriptRoot))
$ErrorActionPreference = 'Stop'
$config = Get-Content (Join-Path $ProjectRoot 'config/documentation.json') -Raw -Encoding UTF8 | ConvertFrom-Json
$build = Join-Path $ProjectRoot $config.buildDirectory
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$w = 'http://schemas.openxmlformats.org/wordprocessingml/2006/main'
function Get-Part {
    param($Zip, [string] $Name)
    $entry = $Zip.GetEntry($Name)
    if ($null -eq $entry) { throw "Missing $Name" }
    $stream = $entry.Open()
    try { $doc = New-Object Xml.XmlDocument; $doc.Load($stream); return ,$doc } finally { $stream.Dispose() }
}
function Get-NamespaceManager {
    param($Doc)
    $manager = New-Object Xml.XmlNamespaceManager($Doc.NameTable)
    $manager.AddNamespace('w', $w)
    return ,$manager
}
$files = @(Get-ChildItem -LiteralPath $build -Filter '*.docx' -File)
if ($files.Count -eq 0) { throw 'Build DOCX manuals before running the presentation check.' }
$tableCount = 0
$codeCount = 0
foreach ($file in $files) {
    $zip = [IO.Compression.ZipFile]::OpenRead($file.FullName)
    try {
        $doc = Get-Part $zip 'word/document.xml'
        $ns = Get-NamespaceManager $doc
        $styles = Get-Part $zip 'word/styles.xml'
        $sns = Get-NamespaceManager $styles
        foreach ($table in $doc.SelectNodes('//w:tbl', $ns)) {
            foreach ($edge in @('top','left','bottom','right','insideH','insideV')) {
                $border = $table.SelectSingleNode("w:tblPr/w:tblBorders/w:$edge", $ns)
                if ($null -eq $border -or $border.GetAttribute('val',$w) -ne 'single' -or
                    $border.GetAttribute('sz',$w) -ne [string]$config.presentation.tableBorderSize) {
                    throw ('Missing configured {0} table border in {1}' -f $edge,$file.Name)
                }
            }
            $tableCount++
        }
        foreach ($style in $styles.SelectNodes('//w:style[w:name/@w:val="Source Code" or w:name/@w:val="Verbatim Char" or @w:styleId="SourceCode" or @w:styleId="VerbatimChar"]',$sns)) {
            $font = $style.SelectSingleNode('w:rPr/w:rFonts',$sns)
            $size = $style.SelectSingleNode('w:rPr/w:sz',$sns)
            if ($null -eq $font -or $font.GetAttribute('ascii',$w) -ne $config.presentation.codeFont -or
                $null -eq $size -or $size.GetAttribute('val',$w) -ne [string][int][Math]::Round(2 * [double]$config.presentation.codeSizePt)) {
                throw ('Code font or size not applied in {0}' -f $file.Name)
            }
            if ($style.GetAttribute('type',$w) -eq 'paragraph' -and $null -eq $style.SelectSingleNode('w:pPr/w:shd',$sns)) {
                throw ('Code block shading not applied in {0}' -f $file.Name)
            }
            $codeCount++
        }
    } finally { $zip.Dispose() }
}
if ($tableCount -eq 0 -or $codeCount -eq 0) { throw 'No tables or code styles were tested.' }
Write-Host ('Verified {0} DOCX files, {1} table grids and {2} code styles.' -f $files.Count,$tableCount,$codeCount)
