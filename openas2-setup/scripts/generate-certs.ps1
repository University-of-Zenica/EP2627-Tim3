param(
    [string]$Root = 'C:\OpenAS2'
)

$ErrorActionPreference = 'Stop'
$setupRoot = Split-Path $PSScriptRoot -Parent
$configA = Join-Path $Root 'PartnerA\config'
$configB = Join-Path $Root 'PartnerB\config'
$instanceA = Join-Path $Root 'PartnerA'
$instanceB = Join-Path $Root 'PartnerB'

foreach ($instance in @($instanceA, $instanceB)) {
    if (!(Test-Path (Join-Path $instance 'bin')) -or !(Test-Path (Join-Path $instance 'lib'))) {
        throw "OpenAS2 instance must contain bin and lib folders: $instance"
    }
}

$keytool = (Get-Command keytool -ErrorAction Stop).Source
New-Item -ItemType Directory -Force -Path $configA, $configB | Out-Null
$passwordSecure = Read-Host 'Unesi lozinku za testne certifikate (ista za A i B)' -AsSecureString
$passwordPtr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($passwordSecure)
try {
    $password = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($passwordPtr)
} finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordPtr)
}
if ($password -notmatch '^[A-Za-z0-9._-]{6,64}$') {
    throw 'Lozinka mora imati 6–64 slova, brojeva, tačaka, crtica ili donjih crta.'
}

$targets = @(
    (Join-Path $configA 'as2_certs.p12'),
    (Join-Path $configA 'config.xml'),
    (Join-Path $configA 'partnerships.xml'),
    (Join-Path $configA 'partnera.cer'),
    (Join-Path $configA 'partnerb.cer'),
    (Join-Path $configB 'as2_certs.p12'),
    (Join-Path $configB 'config.xml'),
    (Join-Path $configB 'partnerships.xml'),
    (Join-Path $configB 'partnera.cer'),
    (Join-Path $configB 'partnerb.cer')
)
$existingTargets = $targets | Where-Object { Test-Path -LiteralPath $_ }
if ($existingTargets) {
    $backupDir = Join-Path $Root ("backup-before-cert-setup-{0}" -f (Get-Date -Format 'yyyyMMddHHmmss'))
    New-Item -ItemType Directory -Force -Path $backupDir | Out-Null
    foreach ($target in $existingTargets) {
        $partnerFolder = if ($target.StartsWith($configA, [StringComparison]::OrdinalIgnoreCase)) { 'PartnerA' } else { 'PartnerB' }
        $backup = Join-Path $backupDir (Join-Path $partnerFolder (Join-Path 'config' (Split-Path $target -Leaf)))
        New-Item -ItemType Directory -Force -Path (Split-Path $backup -Parent) | Out-Null
        Copy-Item -LiteralPath $target -Destination $backup
    }
    Write-Host "Postojeći config i certifikati sačuvani su u: $backupDir"
}

$storeA = Join-Path $configA 'as2_certs.p12'
$storeB = Join-Path $configB 'as2_certs.p12'
Remove-Item -LiteralPath $storeA, $storeB -Force -ErrorAction SilentlyContinue
$env:AS2_STOREPASS = $password

function Invoke-Keytool {
    & $keytool @args
    if ($LASTEXITCODE -ne 0) {
        throw 'Keytool komanda nije uspjela.'
    }
}

try {
    Invoke-Keytool '-genkeypair' '-alias' 'partnera' '-keyalg' 'RSA' '-keysize' '3072' `
        '-sigalg' 'SHA256withRSA' '-validity' '365' `
        '-dname' 'CN=PartnerA,O=EP2627-Tim3,C=BA' '-storetype' 'PKCS12' `
        '-keystore' $storeA '-storepass:env' 'AS2_STOREPASS'
    Invoke-Keytool '-genkeypair' '-alias' 'partnerb' '-keyalg' 'RSA' '-keysize' '3072' `
        '-sigalg' 'SHA256withRSA' '-validity' '365' `
        '-dname' 'CN=PartnerB,O=EP2627-Tim3,C=BA' '-storetype' 'PKCS12' `
        '-keystore' $storeB '-storepass:env' 'AS2_STOREPASS'

    $certA = Join-Path $configA 'partnera.cer'
    $certB = Join-Path $configB 'partnerb.cer'
    Invoke-Keytool '-exportcert' '-rfc' '-alias' 'partnera' '-keystore' $storeA `
        '-storepass:env' 'AS2_STOREPASS' '-file' $certA
    Invoke-Keytool '-exportcert' '-rfc' '-alias' 'partnerb' '-keystore' $storeB `
        '-storepass:env' 'AS2_STOREPASS' '-file' $certB
    Invoke-Keytool '-importcert' '-noprompt' '-alias' 'partnerb' '-file' $certB `
        '-keystore' $storeA '-storepass:env' 'AS2_STOREPASS'
    Invoke-Keytool '-importcert' '-noprompt' '-alias' 'partnera' '-file' $certA `
        '-keystore' $storeB '-storepass:env' 'AS2_STOREPASS'

    foreach ($partner in @('a', 'b')) {
        $source = Join-Path $setupRoot "partner-$partner"
        $destination = Join-Path $Root ("Partner{0}\config" -f $partner.ToUpperInvariant())
        $config = Get-Content (Join-Path $source 'config.xml.example') -Raw
        $config = $config.Replace('REPLACE_WITH_LOCAL_KEYSTORE_PASSWORD', $password)
        $config = $config.Replace('LOCAL_DB_PASSWORD', $password).Replace('LOCAL_TCP_PASSWORD', $password)
        Set-Content -Path (Join-Path $destination 'config.xml') -Value $config -Encoding utf8
        Copy-Item (Join-Path $source 'partnerships.xml.example') `
            (Join-Path $destination 'partnerships.xml') -Force
    }
    Write-Host 'Certifikati i lokalne konfiguracije A/B su pripremljeni.' -ForegroundColor Green
    Write-Host 'Pokreni start-partner-a i start-partner-b u odvojenim terminalima.'
} finally {
    Remove-Item Env:AS2_STOREPASS -ErrorAction SilentlyContinue
    $password = $null
}
