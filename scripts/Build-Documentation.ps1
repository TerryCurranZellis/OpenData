<#
    Author:    Terry Curran
    Copyright: Copyright © 2026
    Licence: SPDX-License-Identifier: Apache-2.0
    Version: 4.6.0
    Version History:
    Purpose:
    Run the process to build all the documentation
#>
#Requires -Version 5.1
[CmdletBinding()]
param(
  [string[]] $Document = @('All'),
  [ValidateSet('All', 'Html', 'Docx', 'Pdf', 'Chm', 'None')]
  [string] $Format = 'all',
  [AllowNull()]
  [string] $ReferenceDoc,
  [switch] $RenderDiagrams = $true,
  [switch] $FailOnWarning
)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent -Path $PSScriptRoot
. (Join-Path -Path $PSScriptRoot -ChildPath 'Invoke-Documentation.ps1')
$parameters = @{
  Action         = 'build'
  ProjectRoot    = $projectRoot
  Document       = $Document
  Format         = $Format
  FailOnWarning  = $FailOnWarning
  RenderDiagrams = $RenderDiagrams
  ReferenceDoc   = $ReferenceDoc
}

# Let terminating errors propagate to the caller and CI. The manifest's
# template is used unless a reference document was explicitly supplied.
Invoke-Documentation @parameters
