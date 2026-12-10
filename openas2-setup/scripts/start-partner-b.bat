
@echo off
setlocal

if "%~1"=="" (
    set "ROOT=C:\OpenAS2"
) else (
    set "ROOT=%~1"
)

cd /d "%ROOT%\PartnerB\bin" || exit /b 1

echo Pokretanje Partnera B - port 10081

java -Xms32m -Xmx384m ^
-DOPENAS2_LOG_DIR=../logs ^
-cp ".;../lib/*;../config" ^
org.openas2.app.OpenAS2Server "../config/config.xml"

endlocal
