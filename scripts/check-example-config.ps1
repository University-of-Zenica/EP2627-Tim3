$ErrorActionPreference = 'Stop'
$setup = Join-Path (Split-Path $PSScriptRoot -Parent) 'openas2-setup'
$allowed = '^(|REPLACE_WITH_LOCAL_[A-Z_]+|DISABLED_LOCAL_ONLY|NOT_CONFIGURED|LOCAL_DB_PASSWORD|LOCAL_TCP_PASSWORD|\$properties\.[^$]+\$)$'
$problems = @()
$files = @(Get-ChildItem -LiteralPath $setup -Recurse -Filter '*.example' -File)
if ($files.Count -eq 0) { throw 'Nema .example konfiguracija.' }
foreach ($file in $files) {
    [xml]$xml = Get-Content -LiteralPath $file.FullName -Raw
    foreach ($attribute in $xml.SelectNodes('//@*')) {
        if ($attribute.Name -match '(?i)(password|passphrase|secret|(?:^|[._-])(?:pwd|smtppwd|sas_key)(?:$|[._-]))' -and
            $attribute.Value -notmatch $allowed) {
            $problems += "$($file.Name): $($attribute.Name)"
        }
    }
}
if ($problems.Count) {
    throw ("Provjeriti vrijednosti osjetljivih atributa: " + ($problems -join ', '))
}
Write-Host "Provjereno $($files.Count) .example fajlova. Osjetljivi atributi sadrže samo dozvoljene oznake ili reference."
