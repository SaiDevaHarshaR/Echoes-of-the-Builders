@echo off
setlocal EnableExtensions
set GRADLE_VERSION=8.12.1
set GRADLE_SHA256=8d97a97984f6cbd2b85fe4c60a743440a347544bf18818048e611f5288d46c94
if not defined GRADLE_USER_HOME set GRADLE_USER_HOME=%USERPROFILE%\.gradle
set GRADLE_BASE=%GRADLE_USER_HOME%\ancient-builders-bootstrap
set GRADLE_HOME=%GRADLE_BASE%\gradle-%GRADLE_VERSION%
set GRADLE_EXE=%GRADLE_HOME%\bin\gradle.bat

if not exist "%GRADLE_EXE%" (
    if not exist "%GRADLE_BASE%" mkdir "%GRADLE_BASE%"
    echo Downloading verified Gradle %GRADLE_VERSION%...
    powershell -NoProfile -ExecutionPolicy Bypass -Command ^
      "$ErrorActionPreference='Stop'; $ProgressPreference='SilentlyContinue'; $base='%GRADLE_BASE%'; $zip=Join-Path $base 'gradle-%GRADLE_VERSION%-bin.zip'; $expected='%GRADLE_SHA256%'; $urls=@('https://downloads.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip','https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip'); $ok=$false; foreach($url in $urls){ try { Write-Host ('Trying '+$url); Invoke-WebRequest -Uri $url -OutFile $zip -TimeoutSec 900; $actual=(Get-FileHash -LiteralPath $zip -Algorithm SHA256).Hash.ToLowerInvariant(); if($actual -ne $expected){ throw 'Gradle SHA-256 checksum mismatch' }; $ok=$true; break } catch { Write-Warning $_.Exception.Message; Remove-Item -LiteralPath $zip -Force -ErrorAction SilentlyContinue } }; if(-not $ok){ throw 'Unable to download and verify Gradle 8.12.1 from official hosts.' }; Expand-Archive -LiteralPath $zip -DestinationPath $base -Force; Remove-Item -LiteralPath $zip -Force"
    if errorlevel 1 (
        echo Gradle bootstrap failed. Check your network/DNS or install Gradle 8.12.1 manually.
        exit /b 1
    )
)

call "%GRADLE_EXE%" %*
exit /b %ERRORLEVEL%
