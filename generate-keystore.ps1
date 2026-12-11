<#
.SYNOPSIS
    Generates a release keystore for CleanYourTV and outputs base64 for GitHub Secrets.

.DESCRIPTION
    This script creates a Java keystore (JKS) for signing release APKs/AABs.
    It outputs the base64-encoded keystore and the values needed for GitHub Actions secrets.

.PARAMETER KeyAlias
    Alias for the key entry (default: "release")

.PARAMETER KeyPassword
    Password for the key (default: same as store password)

.PARAMETER StorePassword
    Password for the keystore (required)

.PARAMETER ValidityDays
    Validity period in days (default: 10000 ~ 27 years)

.PARAMETER DName
    Distinguished name for the certificate (default: CleanYourTV project)

.EXAMPLE
    .\generate-keystore.ps1 -StorePassword "MySecurePass123!"

.EXAMPLE
    .\generate-keystore.ps1 -StorePassword "MySecurePass123!" -KeyAlias "clean-yourtv" -ValidityDays 10000
#>

param(
    [Parameter(Mandatory=$false)]
    [string]$KeyAlias = "release",
    
    [Parameter(Mandatory=$false)]
    [string]$KeyPassword = "",
    
    [Parameter(Mandatory=$true)]
    [string]$StorePassword,
    
    [Parameter(Mandatory=$false)]
    [int]$ValidityDays = 10000,
    
    [Parameter(Mandatory=$false)]
    [string]$DName = "CN=CleanYourTV, OU=TV, O=Gathin, L=Moscow, ST=Moscow, C=RU"
)

# Set key password to store password if not provided
if ([string]::IsNullOrEmpty($KeyPassword)) {
    $KeyPassword = $StorePassword
}

$KeystorePath = "keystore/release.jks"
$KeystoreDir = Split-Path $KeystorePath -Parent

# Create keystore directory
if (-not (Test-Path $KeystoreDir)) {
    New-Item -ItemType Directory -Path $KeystoreDir -Force | Out-Null
}

# Check if keystore already exists
if (Test-Path $KeystorePath) {
    Write-Warning "Keystore already exists at $KeystorePath"
    $confirm = Read-Host "Overwrite? (y/N)"
    if ($confirm -ne 'y') {
        Write-Host "Aborted."
        exit 1
    }
    Remove-Item $KeystorePath -Force
}

Write-Host "Generating keystore..." -ForegroundColor Cyan
Write-Host "  Path: $KeystorePath"
Write-Host "  Alias: $KeyAlias"
Write-Host "  Validity: $ValidityDays days"
Write-Host "  DN: $DName"

# Generate keystore using keytool
$keytool = "keytool"
if ($env:JAVA_HOME) {
    $keytool = Join-Path $env:JAVA_HOME "bin\keytool.exe"
    if (-not (Test-Path $keytool)) {
        $keytool = "keytool"
    }
}

$keytoolArgs = @(
    "-genkeypair",
    "-v",
    "-keystore", $KeystorePath,
    "-alias", $KeyAlias,
    "-keyalg", "RSA",
    "-keysize", "2048",
    "-validity", $ValidityDays,
    "-storepass", $StorePassword,
    "-keypass", $KeyPassword,
    "-dname", $DName,
    "-storetype", "JKS"
)

Write-Host "Running: $keytool $($keytoolArgs -join ' ')" -ForegroundColor DarkGray
& $keytool @keytoolArgs

if ($LASTEXITCODE -ne 0) {
    Write-Error "keytool failed with exit code $LASTEXITCODE"
    exit $LASTEXITCODE
}

Write-Host "`nKeystore generated successfully!" -ForegroundColor Green

# Convert to base64 for GitHub Secrets
Write-Host "`nConverting to base64 for GitHub Secrets..." -ForegroundColor Cyan
$bytes = [System.IO.File]::ReadAllBytes($KeystorePath)
$base64 = [Convert]::ToBase64String($bytes)

Write-Host "`n=== GITHUB SECRETS TO ADD ===" -ForegroundColor Yellow
Write-Host "Go to: https://github.com/YOUR_USERNAME/cleanyourtv/settings/secrets/actions" -ForegroundColor Cyan
Write-Host "`nAdd these secrets:" -ForegroundColor White

@(
    @{ Name = "KEYSTORE_BASE64"; Value = $base64 },
    @{ Name = "KEYSTORE_PASSWORD"; Value = $StorePassword },
    @{ Name = "KEY_ALIAS"; Value = $KeyAlias },
    @{ Name = "KEY_PASSWORD"; Value = $KeyPassword }
) | ForEach-Object {
    Write-Host "`n  Name:  $($_.Name)" -ForegroundColor Green
    Write-Host "  Value: $($_.Value)" -ForegroundColor White
}

# Save to file for reference (optional)
$secretsFile = "keystore/secrets.txt"
@"
KEYSTORE_BASE64=$base64
KEYSTORE_PASSWORD=$StorePassword
KEY_ALIAS=$KeyAlias
KEY_PASSWORD=$KeyPassword
"@ | Set-Content -Path $secretsFile -Encoding UTF8

Write-Host "`nSecrets saved to: $secretsFile (KEEP THIS SECURE!)" -ForegroundColor Yellow
Write-Host "`nIMPORTANT:" -ForegroundColor Red
Write-Host "1. Add the secrets to GitHub Actions (see above)" -ForegroundColor White
Write-Host "2. Delete $secretsFile after adding to GitHub" -ForegroundColor White
Write-Host "3. Never commit keystore/release.jks or secrets.txt to git!" -ForegroundColor White
Write-Host "4. Backup the keystore and passwords securely (password manager, USB, etc.)" -ForegroundColor White

# Verify keystore
Write-Host "`nVerifying keystore..." -ForegroundColor Cyan
& $keytool -list -v -keystore $KeystorePath -storepass $StorePassword -alias $KeyAlias