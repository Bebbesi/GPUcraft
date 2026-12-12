@echo off
rem Gradle launcher pinned to JDK 21 (the shared ~/.gradle/gradle.properties points to JDK 25, which Gradle 8.14 cannot run on).
set "JAVA_HOME=C:\Program Files\Microsoft\jdk-21.0.12.101-hotspot"
call "%~dp0gradlew.bat" -p "%~dp0." "-Dorg.gradle.java.home=%JAVA_HOME%" %*
