# Copyright © 2026 Terry Curran
# SPDX-License-Identifier: Apache-2.0

#Requires -Version 5.1
[CmdletBinding()]
param(
    [string[]] $Document = @('All'),

    [ValidateSet('All', 'Html', 'Docx', 'Pdf', 'Chm', 'None')]
    [string] $Format = 'pdf',

    [AllowNull()]
    [string] $ReferenceDoc,

    [switch] $RenderDiagrams,

    [switch] $FailOnWarning
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent -Path $PSScriptRoot
. (Join-Path -Path $PSScriptRoot -ChildPath 'Invoke-Documentation.ps1')

$ReferenceDoc = Join-path -Path $projectRoot -ChildPath '\docs\_templates\template.docx'

$parameters = @{
    Action         = 'Build'
    ProjectRoot    = $projectRoot
    Document       = $Document
    Format         = $Format
    FailOnWarning  = $FailOnWarning
    RenderDiagrams = $false
    ReferenceDoc   = $ReferenceDoc
}

Invoke-Documentation @parameters
