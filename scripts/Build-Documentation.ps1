<#
    Author:    Terry Curran
    Copyright: Copyright © 2026
    Licence: SPDX-License-Identifier: Apache-2.0
    Version: 4.5.0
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
  [switch] $RenderDiagrams,
  [switch] $FailOnWarning
)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent -Path $PSScriptRoot
. (Join-Path -Path $PSScriptRoot -ChildPath 'Invoke-Documentation.ps1')
$ReferenceDoc = Join-path -Path $projectRoot -ChildPath '\docs\_templates\template.docx'
$parameters = @{
  Action         = 'build'
  ProjectRoot    = $projectRoot
  Document       = $Document
  Format         = $Format
  FailOnWarning  = $FailOnWarning
  RenderDiagrams = $True
  ReferenceDoc   = $ReferenceDoc
}

try {
  Invoke-Documentation @parameters
}
catch {
  Write-Warning -Message $_.Exception.Message
  return
}
Start-Sleep -Seconds 10
return
# SIG # Begin signature block
# MIID5AYJKoZIhvcNAQcCoIID1TCCA9ECAQExCzAJBgUrDgMCGgUAMGkGCisGAQQB
# gjcCAQSgWzBZMDQGCisGAQQBgjcCAR4wJgIDAQAABBAfzDtgWUsITrck0sYpfvNR
# AgEAAgEAAgEAAgEAAgEAMCEwCQYFKw4DAhoFAAQUbHChZrRM+Anf8KoKIx0TqE9w
# kXigggIBMIIB/TCCAWagAwIBAgIQbreDVJvG/LpPcxh8U4GE/DANBgkqhkiG9w0B
# AQUFADAZMRcwFQYDVQQDDA5UZXJlbmNlIEN1cnJhbjAeFw0yNTEyMjcxMTAxMDVa
# Fw0yOTEyMzEwMDAwMDBaMBkxFzAVBgNVBAMMDlRlcmVuY2UgQ3VycmFuMIGfMA0G
# CSqGSIb3DQEBAQUAA4GNADCBiQKBgQDOmBqSOmT16RjrJx2ALyfYZfnLTzIuLx0y
# eezRjSzTuR9u243dhKzfR6fvk1imBaznjzsFaS3AmDftkDAL90kFLokAZGYsHqLh
# key8cfBQRzlroIWE0Z4WSkZn0QOB5Eo1JcxQAywlRlQF9La6P6Vt5YOnnbLgOG4A
# A9yRCsBgfQIDAQABo0YwRDATBgNVHSUEDDAKBggrBgEFBQcDAzAdBgNVHQ4EFgQU
# q+zHTm9SSwMn2UiQjWhkmPoBngwwDgYDVR0PAQH/BAQDAgeAMA0GCSqGSIb3DQEB
# BQUAA4GBAMfu68V+xr0SYSDQJ//5ro3h3nykiwlECoUiDEPRflpfjJkPYc6atdLg
# ZpwHZz94j4S+M9cIHkPY3mjnpYL6kadFYCl4LNgqDaOHSI/3EL9ND372F7bdyJx+
# fVS6vt0EmCk3Nz42MSfq7k8IXFfjyPr1nO67YeIwPMFM6hsDCgnJMYIBTTCCAUkC
# AQEwLTAZMRcwFQYDVQQDDA5UZXJlbmNlIEN1cnJhbgIQbreDVJvG/LpPcxh8U4GE
# /DAJBgUrDgMCGgUAoHgwGAYKKwYBBAGCNwIBDDEKMAigAoAAoQKAADAZBgkqhkiG
# 9w0BCQMxDAYKKwYBBAGCNwIBBDAcBgorBgEEAYI3AgELMQ4wDAYKKwYBBAGCNwIB
# FTAjBgkqhkiG9w0BCQQxFgQU87vB7K1R4XmcLZWGwQJ/uP7UiAowDQYJKoZIhvcN
# AQEBBQAEgYA5EpfElgArEuomVluC5cBPWtoZ92W1C8rbRLW6HgEkIptbN+jCMD4s
# 4/wHxZdnf1K0wpA/cevH/6uCrf1k6Muf5zeEWE/R5cyg0BqpGUs0IaDtLrPY3TXF
# +Dhe2dMLjjRJyWMM7ju6KC9Jwdb0kT9YtrFVTxoG32632ciPuCGdyA==
# SIG # End signature block
