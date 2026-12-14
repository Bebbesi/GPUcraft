@echo off
rem Gradle launcher pinned to JDK 25 for Minecraft 26.4 / NeoForge 26.4 (Gradle 9.9.4).
rem Override with OALGO_JDK25 if the portable JDK lives elsewhere.
setlocal
if defined OALGO_JDK25 (set "JDK25=%OALGO_JDK25%") else (set "JDK25=C:\Users\SHC\Desktop\bebbe\_build\jdk25")
if not exist "%JDK25%\bin\java.exe" (
  echo [gw] JDK 25 not found at "%JDK25%" - set OALGO_JDK25 1>&2
  exit /b 1
)
set "JAVA_HOME=%JDK25%"
if not defined GRADLE_USER_HOME if exist "C:\Users\SHC\Desktop\bebbe\_build\gradle-home" set "GRADLE_USER_HOME=C:\Users\SHC\Desktop\bebbe\_build\gradle-home"
call "%~dp0gradlew.bat" -p "%~dp0." "-Dorg.gradle.java.home=%JDK25%" "-Porg.gradle.java.installations.paths=%JDK25%" "-Porg.gradle.java.installations.auto-download=false" %*
exit /b %ERRORLEVEL%
