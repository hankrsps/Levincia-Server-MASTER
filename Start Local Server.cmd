@echo off
setlocal
cd /d "%~dp0Levincia-Server" || exit /b 1
set "JAVA_HOME=C:\Program Files\Java\jdk-11"
set "MVN=C:\Program Files\JetBrains\IntelliJ IDEA 2026.2.0.1\plugins\maven-plugin\lib\maven3\bin\mvn.cmd"
if not exist "%MVN%" set "MVN=C:\Program Files\JetBrains\IntelliJ IDEA 2026.3.1\plugins\maven-plugin\lib\maven3\bin\mvn.cmd"
echo Starting local Levincia. Keep this window open while playing.
set "MAVEN_OPTS=-Xms128m -Xmx2048m -XX:MinHeapFreeRatio=5 -XX:MaxHeapFreeRatio=12"
call "%MVN%" -B -ntp -Dlevincia.citadel.preview=true compile exec:java
pause
