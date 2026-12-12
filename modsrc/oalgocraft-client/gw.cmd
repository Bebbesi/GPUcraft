@echo off
rem Gradle launcher pinned to JDK 21 (a user-level ~/.gradle/gradle.properties may point to JDK 25, which Gradle 8.14 cannot run on).
rem Override the JDK with the OALGO_JDK21 environment variable if it lives elsewhere (same as modsrc/oalgocraft-core/gw.cmd).
setlocal
if defined OALGO_JDK21 (set "JDK21=%OALGO_JDK21%") else (set "JDK21=C:\Program Files\Microsoft\jdk-21.0.12.101-hotspot")
if not exist "%JDK21%\bin\java.exe" (
  echo [gw] JDK 21 not found at "%JDK21%" - set OALGO_JDK21 1>&2
  exit /b 1
)
set "JAVA_HOME=%JDK21%"
call "%~dp0gradlew.bat" -p "%~dp0." "-Dorg.gradle.java.home=%JDK21%" %*
exit /b %ERRORLEVEL%
