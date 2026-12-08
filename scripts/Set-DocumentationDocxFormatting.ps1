# Copyright (c) 2026 Terry Curran
# SPDX-License-Identifier: Apache-2.0
#Requires -Version 5.1

function Set-DocumentationDocxFormatting {
    <#
    .SYNOPSIS
    Applies the common presentation defaults to a generated Pandoc DOCX.
    .DESCRIPTION
    Preserves the reference template and all document content. The generated
    table grid is explicit, and Source Code / Verbatim Char styles are updated
    without changing the token styles that carry syntax highlighting.
    #>
    [CmdletBinding()]
    param(
        [Parameter(Mandatory)][string] $Path,
        [Parameter(Mandatory)][PSCustomObject] $Presentation
    )

    $ErrorActionPreference = 'Stop'
    $w = 'http://schemas.openxmlformats.org/wordprocessingml/2006/main'
    $colors = @('tableBorderColor','tableHeaderColor','tableHeaderTextColor',
        'tableAlternateColor','codeBackground','codeBorderColor')
    foreach ($name in $colors) {
        if ([string]$Presentation.$name -notmatch '^[0-9A-Fa-f]{6}$') {
            throw ('Invalid presentation colour: {0}' -f $name)
        }
    }
    if ([int]$Presentation.tableBorderSize -lt 2 -or [int]$Presentation.tableBorderSize -gt 96 -or
        [double]$Presentation.codeSizePt -le 0 -or
        [string]::IsNullOrWhiteSpace($Presentation.codeFont)) {
        throw 'Invalid table border size or code font configuration.'
    }

    Add-Type -AssemblyName System.IO.Compression
    Add-Type -AssemblyName System.IO.Compression.FileSystem

    function Read-WordPart {
        param([IO.Compression.ZipArchive] $Archive, [string] $Name)
        $entry = $Archive.GetEntry($Name)
        if ($null -eq $entry) { throw ('Missing DOCX part: {0}' -f $Name) }
        $doc = New-Object System.Xml.XmlDocument
        $doc.PreserveWhitespace = $true
        $inputStream = $entry.Open()
        try { $doc.Load($inputStream) } finally { $inputStream.Dispose() }
        return ,$doc
    }

    function Write-WordPart {
        param([IO.Compression.ZipArchive] $Archive, [string] $Name, [Xml.XmlDocument] $Doc)
        $outputStream = $Archive.GetEntry($Name).Open()
        try {
            $outputStream.SetLength(0)
            $settings = New-Object System.Xml.XmlWriterSettings
            $settings.Encoding = New-Object System.Text.UTF8Encoding($false)
            $writer = [Xml.XmlWriter]::Create($outputStream, $settings)
            try { $Doc.Save($writer) } finally { $writer.Dispose() }
        } finally { $outputStream.Dispose() }
    }

    function Get-WordNamespaces {
        param([Xml.XmlDocument] $Doc)
        $manager = New-Object System.Xml.XmlNamespaceManager($Doc.NameTable)
        $manager.AddNamespace('w', $w)
        return ,$manager
    }

    function Set-WordChild {
        param(
            [Xml.XmlElement] $Parent,
            [string] $Name,
            [hashtable] $Attributes = @{},
            [string[]] $Before = @()
        )
        $manager = Get-WordNamespaces $Parent.OwnerDocument
        $node = $Parent.SelectSingleNode(('w:{0}' -f $Name), $manager)
        if ($null -eq $node) {
            $node = $Parent.OwnerDocument.CreateElement('w', $Name, $w)
            $next = @($Parent.ChildNodes | Where-Object {
                $_.NamespaceURI -eq $w -and $Before -contains $_.LocalName
            } | Select-Object -First 1)
            if ($next.Count -gt 0) {
                [void]$Parent.InsertBefore($node, $next[0])
            } else {
                [void]$Parent.AppendChild($node)
            }
        }
        foreach ($key in $Attributes.Keys) {
            [void]$node.SetAttribute($key, $w, [string]$Attributes[$key])
        }
        return ,$node
    }

    function Set-WordBorders {
        param([Xml.XmlElement] $Parent, [string[]] $Edges, [string] $Color, [int] $Size)
        foreach ($edge in $Edges) {
            $border = Set-WordChild $Parent $edge @{val='single'; sz=$Size; color=$Color; space='0'}
            foreach ($attr in @('themeColor','themeTint','themeShade')) { $border.RemoveAttribute($attr, $w) }
        }
    }

    function Set-WordShading {
        param([Xml.XmlElement] $Parent, [string] $Fill, [string[]] $Before)
        $shade = Set-WordChild $Parent 'shd' @{val='clear'; color='auto'; fill=$Fill} $Before
        foreach ($attr in @('themeFill','themeFillTint','themeFillShade','themeColor','themeTint','themeShade')) {
            $shade.RemoveAttribute($attr, $w)
        }
    }

    $archive = [IO.Compression.ZipFile]::Open((Resolve-Path -LiteralPath $Path).Path, [IO.Compression.ZipArchiveMode]::Update)
    try {
        $styles = Read-WordPart $archive 'word/styles.xml'
        $styleNs = Get-WordNamespaces $styles
        # A null or empty ID keeps the table style chosen by Pandoc.
        # Direct grid formatting is applied regardless of the style selection.
        $requestedStyleId = [string]$Presentation.docxTableStyleId
        $tableStyle = @()
        if (-not [string]::IsNullOrWhiteSpace($requestedStyleId)) {
            $tableStyle = @($styles.SelectNodes('//w:style[@w:type="table"]', $styleNs) | Where-Object {
                $_.GetAttribute('styleId', $w) -eq $requestedStyleId
            } | Select-Object -First 1)
            if ($tableStyle.Count -eq 0) {
                Write-Warning ('Requested DOCX table style {0} is absent; retaining Pandoc table style and applying direct borders.' -f $requestedStyleId)
            }
        }

        $halfPoints = [int][Math]::Round(2 * [double]$Presentation.codeSizePt)
        $codeStyles = $styles.SelectNodes('//w:style[w:name/@w:val="Source Code" or w:name/@w:val="Verbatim Char" or @w:styleId="SourceCode" or @w:styleId="VerbatimChar"]', $styleNs)
        foreach ($style in $codeStyles) {
            if ($style.GetAttribute('type', $w) -eq 'paragraph') {
                $p = Set-WordChild $style 'pPr' @{} @('rPr','tblPr','trPr','tcPr','tblStylePr')
                $b = Set-WordChild $p 'pBdr' @{} @('shd','tabs','spacing','ind','contextualSpacing','jc','rPr')
                Set-WordBorders $b @('top','left','bottom','right','between') $Presentation.codeBorderColor 4
                Set-WordShading $p $Presentation.codeBackground @('tabs','spacing','ind','contextualSpacing','jc','rPr')
                $null = Set-WordChild $p 'wordWrap' @{val='1'} @('spacing','ind','contextualSpacing','jc','rPr')
                $null = Set-WordChild $p 'spacing' @{before='120';after='120';line='240';lineRule='auto'} @('ind','contextualSpacing','jc','rPr')
                $null = Set-WordChild $p 'ind' @{left='142';right='142'} @('contextualSpacing','jc','rPr')
            }
            $r = Set-WordChild $style 'rPr' @{} @('tblPr','trPr','tcPr','tblStylePr')
            $font = Set-WordChild $r 'rFonts' @{ascii=$Presentation.codeFont;hAnsi=$Presentation.codeFont;eastAsia=$Presentation.codeFont;cs=$Presentation.codeFont} @('b','i','color','sz','szCs')
            foreach ($attr in @('asciiTheme','hAnsiTheme','eastAsiaTheme','cstheme')) { $font.RemoveAttribute($attr,$w) }
            $null = Set-WordChild $r 'noProof' @{} @('color','spacing','sz','szCs','highlight','u','shd')
            $null = Set-WordChild $r 'sz' @{val=$halfPoints} @('szCs','highlight','u','shd')
            $null = Set-WordChild $r 'szCs' @{val=$halfPoints} @('highlight','u','shd')
        }

        $doc = Read-WordPart $archive 'word/document.xml'
        $ns = Get-WordNamespaces $doc
        $tables = @($doc.SelectNodes('//w:tbl', $ns))
        foreach ($table in $tables) {
            $p = Set-WordChild $table 'tblPr' @{} @('tblGrid','tr')
            if ($tableStyle.Count -gt 0) {
                $null = Set-WordChild $p 'tblStyle' @{val=$requestedStyleId} @('tblpPr','tblW','jc','tblBorders','tblLook')
            }
            $b = Set-WordChild $p 'tblBorders' @{} @('shd','tblLayout','tblCellMar','tblLook','tblCaption','tblDescription','tblPrChange')
            Set-WordBorders $b @('top','left','bottom','right','insideH','insideV') $Presentation.tableBorderColor $Presentation.tableBorderSize
            $m = Set-WordChild $p 'tblCellMar' @{} @('tblLook','tblCaption','tblDescription','tblPrChange')
            foreach ($edge in @('top','left','bottom','right')) {
                $null = Set-WordChild $m $edge @{w='60';type='dxa'}
            }
            $bodyRow = 0
            foreach ($row in @($table.SelectNodes('w:tr', $ns))) {
                $header = $null -ne $row.SelectSingleNode('w:trPr/w:tblHeader[not(@w:val="0" or @w:val="false" or @w:val="off")]', $ns)
                if (-not $header) { $bodyRow++ }
                foreach ($cell in @($row.SelectNodes('w:tc', $ns))) {
                    $c = Set-WordChild $cell 'tcPr' @{} @('p','tbl')
                    # Table-level borders preserve merged-cell boundaries. Override
                    # contradictory per-cell borders only for ordinary cells.
                    if ($null -eq $c.SelectSingleNode('w:gridSpan|w:vMerge|w:hMerge', $ns)) {
                        $cb = Set-WordChild $c 'tcBorders' @{} @('shd','noWrap','tcMar','textDirection','vAlign')
                        Set-WordBorders $cb @('top','left','bottom','right') $Presentation.tableBorderColor $Presentation.tableBorderSize
                    }
                    $fill = if ($header) { $Presentation.tableHeaderColor } elseif ($bodyRow % 2 -eq 0) { $Presentation.tableAlternateColor } else { 'FFFFFF' }
                    Set-WordShading $c $fill @('noWrap','tcMar','textDirection','tcFitText','vAlign','hideMark','tcPrChange')
                    if ($header) {
                        foreach ($run in @($cell.SelectNodes('w:p/w:r|w:p/w:hyperlink/w:r', $ns))) {
                            $rp = Set-WordChild $run 'rPr' @{} @('t','tab','br','drawing')
                            $null = Set-WordChild $rp 'b' @{val='1'} @('color','sz','szCs','highlight','u','shd')
                            $color = Set-WordChild $rp 'color' @{val=$Presentation.tableHeaderTextColor} @('sz','szCs','highlight','u','shd')
                            foreach ($attr in @('themeColor','themeTint','themeShade')) { $color.RemoveAttribute($attr,$w) }
                        }
                    }
                }
            }
        }
        Write-WordPart $archive 'word/styles.xml' $styles
        Write-WordPart $archive 'word/document.xml' $doc
        Write-Verbose ('Applied presentation formatting to {0} table(s) and {1} code style(s).' -f $tables.Count, $codeStyles.Count)
    } finally {
        $archive.Dispose()
    }
}
