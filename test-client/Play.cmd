@echo off
setlocal
cd /d "%~dp0"
set "JAVA=java.exe"
if exist "%ProgramFiles%\Java\jdk-11\bin\java.exe" set "JAVA=%ProgramFiles%\Java\jdk-11\bin\java.exe"
set "ROOT=%USERPROFILE%"
if exist "..\profile\.Levincia\main_file_cache.dat" set "ROOT=%CD%\..\profile"
if exist "profile\.Levincia\main_file_cache.dat" set "ROOT=%CD%\profile"
if not exist "%ROOT%\.Levincia\main_file_cache.dat" (
 echo Levincia cache missing. See README.md for setup.
 pause
 exit /b 1
)
"%JAVA%" -Xms64m -Xmx768m -XX:+UseSerialGC "-Duser.home=%ROOT%" -cp "Levincia.jar;lib/*" org.necrotic.client.Client
if errorlevel 1 pause
