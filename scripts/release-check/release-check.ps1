param([switch]$SkipGradleBuild)

$ErrorActionPreference = 'Stop'
Set-Location (Resolve-Path (Join-Path $PSScriptRoot '..\..'))

java -version
javac -version
& .\scripts\model-record-smoke-test\run.ps1
if ($LASTEXITCODE -ne 0) { throw 'Standalone Java model tests failed.' }

$temp = Join-Path $env:TEMP ('ancient-builders-parse-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $temp | Out-Null
try {
    & javac --release 21 -d $temp .\scripts\release-check\ParseJavaSources.java
    if ($LASTEXITCODE -ne 0) { throw 'Could not compile Java syntax checker.' }
    & java -cp $temp ParseJavaSources .\src\main\java
    if ($LASTEXITCODE -ne 0) { throw 'Java source syntax check failed.' }
} finally {
    Remove-Item -LiteralPath $temp -Recurse -Force -ErrorAction SilentlyContinue
}

python .\scripts\release-check\validate_assets.py
python .\scripts\release-check\validate_mod_structure.py
if ($LASTEXITCODE -ne 0) { throw 'Resource validation failed.' }

if ($SkipGradleBuild) {
    Write-Host 'NOTE: SkipGradleBuild selected; Gradle/NeoForge type-check was not run.'
} else {
    & .\gradlew.bat --no-daemon clean build
    if ($LASTEXITCODE -ne 0) { throw 'Gradle/NeoForge build failed. Review the first compiler error in the output.' }
    Write-Host 'PASS: build completed. The mod JAR is in build\libs.' -ForegroundColor Green
}
