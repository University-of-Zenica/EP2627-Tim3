param(
    [ValidateSet('PokreniGresku', 'VratiCisto', 'Status')]
    [string]$Akcija = 'Status',

    [ValidateSet('PogresanCertifikat', 'NepoznatPartner')]
    [string]$Scenario = 'PogresanCertifikat',

    [string]$Root = 'C:\OpenAS2'
)

$ErrorActionPreference = 'Stop'

$configB = Join-Path $Root 'PartnerB\config'
$storeB = Join-Path $configB 'as2_certs.p12'
$partnershipsB = Join-Path $configB 'partnerships.xml'
$backupDir = Join-Path $Root 'demo-backup-clean'
$backupStoreB = Join-Path $backupDir 'PartnerB_as2_certs.p12'
$backupPartnershipsB = Join-Path $backupDir 'PartnerB_partnerships.xml'
$markerFile = Join-Path $backupDir 'aktivni-scenario.txt'

function Assert-OpenAs2Exists {
    if (!(Test-Path -LiteralPath $storeB) -or !(Test-Path -LiteralPath $partnershipsB)) {
        throw "Nisu pronađeni aktivni OpenAS2 fajlovi u $configB. Prvo pokreni generate-certs.ps1."
    }
}

function Read-StorePassword {
    $sec = Read-Host 'Unesi lokalnu lozinku za PartnerB as2_certs.p12' -AsSecureString
    $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec)
    try {
        return [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)
    }
}

function Ensure-CleanBackup {
    if (!(Test-Path -LiteralPath $backupDir)) {
        New-Item -ItemType Directory -Force -Path $backupDir | Out-Null
    }
    if (!(Test-Path -LiteralPath $backupStoreB)) {
        Copy-Item -LiteralPath $storeB -Destination $backupStoreB -Force
    }
    if (!(Test-Path -LiteralPath $backupPartnershipsB)) {
        Copy-Item -LiteralPath $partnershipsB -Destination $backupPartnershipsB -Force
    }
}

if ($Akcija -eq 'Status') {
    if (Test-Path -LiteralPath $markerFile) {
        $aktivni = Get-Content -LiteralPath $markerFile -Raw
        Write-Host "TRENUTNO STANJE: Aktivna simulacija greške -> $($aktivni.Trim())" -ForegroundColor Yellow
        Write-Host "Za povratak pokreni: ./openas2-setup/scripts/demo-greska-certifikat.ps1 -Akcija VratiCisto -Root `"$Root`""
    } else {
        Write-Host "TRENUTNO STANJE: Čisto (nema aktivne simulacije greške)." -ForegroundColor Green
    }
    exit 0
}

if ($Akcija -eq 'VratiCisto') {
    if (!(Test-Path -LiteralPath $backupStoreB) -and !(Test-Path -LiteralPath $backupPartnershipsB)) {
        Write-Host 'Nema sačuvanog demo backupa; konfiguracija je već u čistom stanju.' -ForegroundColor Green
        exit 0
    }

    if (Test-Path -LiteralPath $backupStoreB) {
        Copy-Item -LiteralPath $backupStoreB -Destination $storeB -Force
    }
    if (Test-Path -LiteralPath $backupPartnershipsB) {
        Copy-Item -LiteralPath $backupPartnershipsB -Destination $partnershipsB -Force
    }
    Remove-Item -LiteralPath $backupDir -Recurse -Force -ErrorAction SilentlyContinue

    Write-Host 'Čisto stanje Partnera B je uspješno vraćeno (certifikati i partnerships.xml).' -ForegroundColor Green
    Write-Host 'VAŽNO: Restartuj OpenAS2 PartnerB (Ctrl+C pa start-partner-b.bat) kako bi učitao originalni keystore/config.' -ForegroundColor Cyan
    exit 0
}

Assert-OpenAs2Exists
Ensure-CleanBackup

if ($Scenario -eq 'PogresanCertifikat') {
    $keytool = (Get-Command keytool -ErrorAction Stop).Source
    $password = Read-StorePassword
    if ([string]::IsNullOrWhiteSpace($password)) {
        throw 'Lozinka ne smije biti prazna.'
    }

    $tempDir = Join-Path $env:TEMP ("openas2-wrong-cert-" + [Guid]::NewGuid().ToString('N'))
    New-Item -ItemType Directory -Force -Path $tempDir | Out-Null
    $wrongStore = Join-Path $tempDir 'wrong_partnera.p12'
    $wrongCert = Join-Path $tempDir 'wrong_partnera.cer'
    $env:AS2_DEMO_STOREPASS = $password

    try {
        # Prvo vrati čisti keystore prije zamjene, da se komanda može sigurno ponoviti
        Copy-Item -LiteralPath $backupStoreB -Destination $storeB -Force

        & $keytool -genkeypair -alias partnera_wrong -keyalg RSA -keysize 2048 `
            -sigalg SHA256withRSA -validity 30 `
            -dname 'CN=PogresanPartnerA,O=EP2627-Tim3-Demo,C=BA' -storetype PKCS12 `
            -keystore $wrongStore -storepass:env AS2_DEMO_STOREPASS
        if ($LASTEXITCODE -ne 0) { throw 'Generisanje pogrešnog testnog certifikata nije uspjelo.' }

        & $keytool -exportcert -rfc -alias partnera_wrong -keystore $wrongStore `
            -storepass:env AS2_DEMO_STOREPASS -file $wrongCert
        if ($LASTEXITCODE -ne 0) { throw 'Izvoz pogrešnog testnog certifikata nije uspjelo.' }

        & $keytool -delete -alias partnera -keystore $storeB -storepass:env AS2_DEMO_STOREPASS
        if ($LASTEXITCODE -ne 0) { throw 'Brisanje aliasa partnera iz PartnerB keystorea nije uspjelo (provjeri lozinku).' }

        & $keytool -importcert -noprompt -alias partnera -file $wrongCert `
            -keystore $storeB -storepass:env AS2_DEMO_STOREPASS
        if ($LASTEXITCODE -ne 0) { throw 'Uvoz pogrešnog certifikata u PartnerB keystore nije uspio.' }

        Set-Content -LiteralPath $markerFile -Value "PogresanCertifikat ($(Get-Date -Format 'yyyy-MM-dd HH:mm:ss'))" -Encoding utf8

        Write-Host 'SIMULACIJA AKTIVIRANA: PartnerB sada ima POGREŠAN javni certifikat za alias "partnera".' -ForegroundColor Yellow
        Write-Host '1. Restartuj OpenAS2 PartnerB (Ctrl+C pa start-partner-b.bat).' -ForegroundColor Cyan
        Write-Host '2. Pošalji dokument iz aplikacije -> očekivani status: ODBIJENO (kod AS2_POTVRDA_POTPIS).' -ForegroundColor Cyan
        Write-Host "3. Za povratak pokreni: ./openas2-setup/scripts/demo-greska-certifikat.ps1 -Akcija VratiCisto -Root `"$Root`"" -ForegroundColor Cyan
    } finally {
        Remove-Item Env:AS2_DEMO_STOREPASS -ErrorAction SilentlyContinue
        $password = $null
        Remove-Item -LiteralPath $tempDir -Recurse -Force -ErrorAction SilentlyContinue
    }
}
elseif ($Scenario -eq 'NepoznatPartner') {
    Copy-Item -LiteralPath $backupPartnershipsB -Destination $partnershipsB -Force
    $xml = Get-Content -LiteralPath $partnershipsB -Raw -Encoding UTF8
    if ($xml -notmatch 'as2_id="PartnerA_OID"') {
        throw 'Nije pronađen as2_id="PartnerA_OID" u PartnerB/config/partnerships.xml.'
    }
    $izmijenjeno = $xml.Replace('as2_id="PartnerA_OID"', 'as2_id="NepoznatPartner_OID"')
    Set-Content -LiteralPath $partnershipsB -Value $izmijenjeno -Encoding utf8
    Set-Content -LiteralPath $markerFile -Value "NepoznatPartner ($(Get-Date -Format 'yyyy-MM-dd HH:mm:ss'))" -Encoding utf8

    Write-Host 'SIMULACIJA AKTIVIRANA: PartnerB sada očekuje "NepoznatPartner_OID" umjesto "PartnerA_OID".' -ForegroundColor Yellow
    Write-Host '1. Restartuj OpenAS2 PartnerB (Ctrl+C pa start-partner-b.bat).' -ForegroundColor Cyan
    Write-Host '2. Pošalji dokument iz aplikacije -> očekivani status: ODBIJENO ili GRESKA (nepoznat AS2 partner).' -ForegroundColor Cyan
    Write-Host "3. Za povratak pokreni: ./openas2-setup/scripts/demo-greska-certifikat.ps1 -Akcija VratiCisto -Root `"$Root`"" -ForegroundColor Cyan
}