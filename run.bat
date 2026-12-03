@echo off
rem Compiles the source code and runs it, using the newest JDK found on this computer.
setlocal
cd /d "%~dp0"
set "JDK="
for /d %%D in ("%ProgramFiles%\Java\*" "%ProgramFiles%\Eclipse Adoptium\*" "%ProgramFiles%\Microsoft\*" "%ProgramFiles%\Zulu\*" "%ProgramFiles%\Amazon Corretto\*" "%ProgramFiles%\BellSoft\*" "%LocalAppData%\Programs\Eclipse Adoptium\*") do call :check "%%~D"
if defined JAVA_HOME call :check "%JAVA_HOME%"
if defined JDK (
    set "JAVAC=%JDK%\bin\javac.exe"
    set "JAVA=%JDK%\bin\java.exe"
) else (
    set "JAVAC=javac"
    set "JAVA=java"
)
if not exist bin mkdir bin
"%JAVAC%" -encoding UTF-8 -d bin -sourcepath src src\splitter\Main.java src\splitter\storage\SampleData.java
if errorlevel 1 (
    echo Compilation failed. Make sure a JDK is installed.
    pause
    exit /b 1
)
xcopy /E /I /Y /Q src\splitter\gui\fonts bin\splitter\gui\fonts >nul
"%JAVA%" -cp bin splitter.Main
exit /b

:check
if not exist "%~1\bin\javac.exe" exit /b
echo %~nx1| findstr /r /i "1\.8 1\.7 jdk8 jdk-8" >nul && exit /b
set "JDK=%~1"
exit /b
