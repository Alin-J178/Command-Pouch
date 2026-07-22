@echo off
setlocal

set "APP_HOME=%~dp0"
set "WRAPPER_JAR=%APP_HOME%gradle\wrapper\gradle-wrapper.jar"
set "WRAPPER_URL=https://raw.githubusercontent.com/gradle/gradle/v8.14.4/gradle/wrapper/gradle-wrapper.jar"
set "WRAPPER_SHA256=7d3a4ac4de1c32b59bc6a4eb8ecb8e612ccd0cf1ae1e99f66902da64df296172"

if not exist "%WRAPPER_JAR%" (
    echo Downloading the official Gradle 8.14.4 wrapper JAR...
    powershell -NoProfile -ExecutionPolicy Bypass -Command ^
      "$ErrorActionPreference='Stop';" ^
      "$path='%WRAPPER_JAR%';" ^
      "New-Item -ItemType Directory -Force -Path (Split-Path $path) | Out-Null;" ^
      "Invoke-WebRequest -UseBasicParsing -Uri '%WRAPPER_URL%' -OutFile $path;" ^
      "$actual=(Get-FileHash -Algorithm SHA256 $path).Hash.ToLowerInvariant();" ^
      "if ($actual -ne '%WRAPPER_SHA256%') { Remove-Item $path -Force; throw ('Gradle wrapper checksum mismatch: ' + $actual) }"
    if errorlevel 1 exit /b 1
)

if defined JAVA_HOME (
    set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
) else (
    set "JAVA_EXE=java.exe"
)

"%JAVA_EXE%" -classpath "%WRAPPER_JAR%" org.gradle.wrapper.GradleWrapperMain %*
endlocal
