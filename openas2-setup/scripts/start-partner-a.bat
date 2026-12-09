
@echo off
setlocal

if "%~1"=="" (
    set "ROOT=C:\OpenAS2"
) else (
    set "ROOT=%~1"
)

cd /d "%ROOT%\PartnerA\bin" || exit /b 1

echo Pokretanje Partnera A - port 10080

java -Xms32m -Xmx384m ^
-DOPENAS2_LOG_DIR=../logs ^
-cp ".;../lib/*;../config" ^
org.openas2.app.OpenAS2Server "../config/config.xml"

endlocal
