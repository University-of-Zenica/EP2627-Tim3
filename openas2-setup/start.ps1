param([Parameter(Mandatory=$true)][string]$OpenAS2Home)
$ErrorActionPreference = 'Stop'
$homePath = (Resolve-Path -LiteralPath $OpenAS2Home).Path
$bin = Join-Path $homePath 'bin'
if (!(Test-Path (Join-Path $homePath 'config\config.xml'))) { throw 'Run setup.ps1 first.' }
Push-Location $bin
try { & java -Xms32m -Xmx384m -DOPENAS2_LOG_DIR='../logs' -cp '.;../lib/*;../config' org.openas2.app.OpenAS2Server '../config/config.xml'; if ($LASTEXITCODE) { exit $LASTEXITCODE } }
finally { Pop-Location }
