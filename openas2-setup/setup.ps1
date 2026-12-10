param(
    [Parameter(Mandatory = $true)][ValidateSet('A','B')][string]$Partner,
    [Parameter(Mandatory = $true)][string]$OpenAS2Home
)
$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$homePath = (Resolve-Path -LiteralPath $OpenAS2Home).Path
$keytool = (Get-Command keytool -ErrorAction Stop).Source
$name = "Partner$Partner"
$alias = if ($Partner -eq 'A') { 'partnera' } else { 'partnerb' }
$other = if ($Partner -eq 'A') { 'partnerb' } else { 'partnera' }
$exampleDir = Join-Path $root ("partner-{0}" -f $Partner.ToLowerInvariant())
$targetConfig = Join-Path $homePath 'config'
$targetBin = Join-Path $homePath 'bin'
$targetData = Join-Path $homePath 'data'
if (!(Test-Path $targetBin) -or !(Test-Path (Join-Path $homePath 'lib'))) { throw "OpenAS2 folder must contain bin and lib: $homePath" }
New-Item -ItemType Directory -Force $targetConfig,$targetData,(Join-Path $root 'certs') | Out-Null
$password = Read-Host 'Unesi lokalnu lozinku za testne certifikate/keystore' -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($password)
try { $plain = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) } finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
if ($plain.Length -lt 6) { throw 'Lozinka mora imati najmanje 6 znakova (za keytool).' }
$store = Join-Path $root ("certs\Partner{0}.p12" -f $Partner)
$peerName = if ($Partner -eq 'A') { 'B' } else { 'A' }
$peerStore = Join-Path $root ("certs\Partner{0}.p12" -f $peerName)
$peerCert = Join-Path $root ("certs\Partner{0}.cer" -f $(if ($Partner -eq 'A') {'B'} else {'A'}))
if (!(Test-Path $store)) { & $keytool -genkeypair -alias $alias -keyalg RSA -keysize 3072 -validity 365 -dname "CN=$name, OU=AS2 Test, O=Sigurna Razmjena" -storetype PKCS12 -keystore $store -storepass $plain -keypass $plain; if ($LASTEXITCODE) { throw 'keytool nije uspio generisati certifikat.' } }
if (!(Test-Path $peerCert) -and (Test-Path $peerStore)) { & $keytool -exportcert -alias $other -keystore $peerStore -storetype PKCS12 -storepass $plain -rfc -file $peerCert; if ($LASTEXITCODE) { throw 'keytool nije uspio izvesti certifikat partnera.' } }
if (Test-Path $peerCert) {
    & $keytool -list -keystore $store -storetype PKCS12 -storepass $plain -alias $other *> $null
    if ($LASTEXITCODE -ne 0) {
        & $keytool -importcert -noprompt -alias $other -file $peerCert -keystore $store -storetype PKCS12 -storepass $plain
        if ($LASTEXITCODE) { throw 'Uvoz certifikata partnera nije uspio.' }
    }
}
$cfg = Get-Content (Join-Path $exampleDir 'config.xml.example') -Raw
Copy-Item $store (Join-Path $targetConfig 'as2_certs.p12') -Force
$cfg = $cfg.Replace('REPLACE_WITH_LOCAL_KEYSTORE_PASSWORD',$plain)
$cfg = $cfg.Replace('LOCAL_DB_PASSWORD',$plain).Replace('LOCAL_TCP_PASSWORD',$plain)
Set-Content -Encoding utf8 (Join-Path $targetConfig 'config.xml') $cfg
Copy-Item (Join-Path $exampleDir 'partnerships.xml.example') (Join-Path $targetConfig 'partnerships.xml') -Force
Write-Host "Konfiguracija je instalirana: $targetConfig. Ponovi setup za partnera $($(if ($Partner -eq 'A') {'B'} else {'A'})) radi razmjene certifikata."
Write-Host 'Sačuvaj istu lokalnu lozinku za obje instance. Certifikati i konfigurisani config.xml ostaju lokalni.'

