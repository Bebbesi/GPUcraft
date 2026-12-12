@echo off
rem Runs the Gradle wrapper on a Java 21 JDK. Needed because the user-level ~/.gradle/gradle.properties
rem pins org.gradle.java.home to a JDK 25, which Gradle 8.14.3 cannot run on. Command-line -D wins over it.
rem Override the JDK with the OALGO_JDK21 environment variable if it lives elsewhere.
setlocal
if defined OALGO_JDK21 (set "JDK21=%OALGO_JDK21%") else (set "JDK21=C:\Program Files\Microsoft\jdk-21.0.12.101-hotspot")
if not exist "%JDK21%\bin\java.exe" (
  echo [gw] JDK 21 not found at "%JDK21%" - set OALGO_JDK21 1>&2
  exit /b 1
)
set "JAVA_HOME=%JDK21%"
call "%~dp0gradlew.bat" "-Dorg.gradle.java.home=%JDK21%" %*
exit /b %ERRORLEVEL%
