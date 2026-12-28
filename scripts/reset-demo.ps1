[CmdletBinding(SupportsShouldProcess = $true, ConfirmImpact = 'High')]
param(
    [string]$ProjectRoot = (Split-Path $PSScriptRoot -Parent),
    [string]$OpenAs2Root
)

$ErrorActionPreference = 'Stop'
$project = (Resolve-Path -LiteralPath $ProjectRoot).Path
$targets = @()
$databaseDirectory = Join-Path $project 'data'
if (Test-Path -LiteralPath $databaseDirectory) {
    $targets += Get-ChildItem -LiteralPath $databaseDirectory -Filter 'as2db*' -File |
        ForEach-Object { @{ Source = $_.FullName; Name = 'database/' + $_.Name } }
}
foreach ($partner in @('partnerA', 'partnerB')) {
    foreach ($folder in @('data', 'processed')) {
        $path = Join-Path $project "openas2-work/$partner/$folder"
        if (Test-Path -LiteralPath $path) {
            $targets += @{ Source = $path; Name = "local/$partner/$folder" }
        }
    }
}
if ($OpenAs2Root) {
    $root = (Resolve-Path -LiteralPath $OpenAs2Root).Path
    foreach ($partner in @('PartnerA', 'PartnerB')) {
        foreach ($folder in @('outbox', 'inbox', 'sent', 'error', 'mdn',
                'PartnerA_OID-PartnerB_OID', 'app-processed')) {
            $path = Join-Path $root "$partner/data/$folder"
            if (Test-Path -LiteralPath $path) {
                $targets += @{ Source = $path; Name = "openas2/$partner/$folder" }
            }
        }
    }
}
if ($targets.Count -eq 0) {
    Write-Host 'Nema demo podataka za arhiviranje.'
    return
}
$backup = Join-Path $project ('demo-backup/' + (Get-Date -Format 'yyyyMMdd-HHmmss-fff'))
if ($PSCmdlet.ShouldProcess(($targets.Source -join ', '), "Premjesti demo podatke u $backup")) {
    foreach ($target in $targets) {
        $destination = Join-Path $backup $target.Name
        New-Item -ItemType Directory -Force -Path (Split-Path $destination -Parent) | Out-Null
        Move-Item -LiteralPath $target.Source -Destination $destination
    }
    Write-Host "Demo podaci su arhivirani u $backup"
}
