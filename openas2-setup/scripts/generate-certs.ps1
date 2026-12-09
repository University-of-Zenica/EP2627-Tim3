
param(
    [string]$Root = "C:\OpenAS2"
)

$ErrorActionPreference = "Stop"

$A = Join-Path $Root "PartnerA\config"
$B = Join-Path $Root "PartnerB\config"

New-Item -ItemType Directory -Force -Path $A, $B | Out-Null

if ((Test-Path "$A\as2_certs.p12") -or
    (Test-Path "$B\as2_certs.p12")) {
    throw "Certifikati vec postoje. Koristi cistu instalaciju."
}

$Password = [System.Net.NetworkCredential]::new(
    "",
    (Read-Host "Unesi lozinku za testne certifikate" -AsSecureString)
).Password

if ($Password.Length -lt 6) {
    throw "Lozinka mora imati najmanje 6 znakova."
}

$env:AS2_STOREPASS = $Password

function Invoke-Keytool {
    & keytool @args

    if ($LASTEXITCODE -ne 0) {
        throw "Keytool komanda nije uspjela."
    }
}

try {
    Write-Host "Generisanje certifikata Partnera A..."

    Invoke-Keytool "-genkeypair" `
        "-alias" "partnera" `
        "-keyalg" "RSA" `
        "-keysize" "3072" `
        "-sigalg" "SHA256withRSA" `
        "-validity" "365" `
        "-dname" "CN=PartnerA,O=EP2627-Tim3,C=BA" `
        "-storetype" "PKCS12" `
        "-keystore" "$A\as2_certs.p12" `
        "-storepass:env" "AS2_STOREPASS"

    Write-Host "Generisanje certifikata Partnera B..."

    Invoke-Keytool "-genkeypair" `
        "-alias" "partnerb" `
        "-keyalg" "RSA" `
        "-keysize" "3072" `
        "-sigalg" "SHA256withRSA" `
        "-validity" "365" `
        "-dname" "CN=PartnerB,O=EP2627-Tim3,C=BA" `
        "-storetype" "PKCS12" `
        "-keystore" "$B\as2_certs.p12" `
        "-storepass:env" "AS2_STOREPASS"

    Write-Host "Izvoz javnih certifikata..."

    Invoke-Keytool "-exportcert" "-rfc" `
        "-alias" "partnera" `
        "-keystore" "$A\as2_certs.p12" `
        "-storepass:env" "AS2_STOREPASS" `
        "-file" "$A\partnera.cer"

    Invoke-Keytool "-exportcert" "-rfc" `
        "-alias" "partnerb" `
        "-keystore" "$B\as2_certs.p12" `
        "-storepass:env" "AS2_STOREPASS" `
        "-file" "$B\partnerb.cer"

    Write-Host "Razmjena javnih certifikata..."

    Invoke-Keytool "-importcert" "-noprompt" `
        "-alias" "partnerb" `
        "-file" "$B\partnerb.cer" `
        "-keystore" "$A\as2_certs.p12" `
        "-storepass:env" "AS2_STOREPASS"

    Invoke-Keytool "-importcert" "-noprompt" `
        "-alias" "partnera" `
        "-file" "$A\partnera.cer" `
        "-keystore" "$B\as2_certs.p12" `
        "-storepass:env" "AS2_STOREPASS"

    Write-Host ""
    Write-Host "Certifikati uspjesno generisani i razmijenjeni." -ForegroundColor Green
}
finally {
    Remove-Item Env:AS2_STOREPASS -ErrorAction SilentlyContinue
    $Password = $null
}
