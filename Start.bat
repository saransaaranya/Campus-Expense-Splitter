@echo off
rem Opens Smart Campus Expense Splitter with the newest Java on this computer.
rem Java 8 is skipped because Windows stretches Java 8 windows on high-resolution screens, which makes text blurry.
setlocal
cd /d "%~dp0"
set "JAVAW="
for /d %%D in ("%ProgramFiles%\Java\*" "%ProgramFiles%\Eclipse Adoptium\*" "%ProgramFiles%\Microsoft\*" "%ProgramFiles%\Zulu\*" "%ProgramFiles%\Amazon Corretto\*" "%ProgramFiles%\BellSoft\*" "%LocalAppData%\Programs\Eclipse Adoptium\*") do call :check "%%~D"
if defined JAVA_HOME call :check "%JAVA_HOME%"
if not defined JAVAW (
    echo Could not find Java 9 or newer on this computer.
    echo The app will still open, but text may look blurry on high-resolution screens.
    echo For sharp text, install Java 17 or newer from https://adoptium.net
    timeout /t 8 >nul
    start "" javaw -jar "SmartCampusExpenseSplitter.jar"
    exit /b
)
start "" "%JAVAW%" -jar "SmartCampusExpenseSplitter.jar"
exit /b

:check
if not exist "%~1\bin\javaw.exe" exit /b
echo %~nx1| findstr /r /i "1\.8 1\.7 jdk8 jre8 jdk-8 jre-8 jdk-8u" >nul && exit /b
set "JAVAW=%~1\bin\javaw.exe"
exit /b
