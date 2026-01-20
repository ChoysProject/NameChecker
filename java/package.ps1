$ErrorActionPreference = "Stop"

# 콘솔 한글 깨짐 방지 (Windows PowerShell 5.x / 일부 터미널 환경)
[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)

Write-Host "== NameChecking(Java) package (jpackage) ==" -ForegroundColor Cyan

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $root

$buildDir = Join-Path $root "build"
$classesDir = Join-Path $buildDir "classes"
$libsDir = Join-Path $buildDir "libs"
$sourcesFile = Join-Path $buildDir "sources.txt"
$jarPath = Join-Path $libsDir "namechecking.jar"
$distDir = Join-Path $root "dist"

New-Item -ItemType Directory -Force -Path $classesDir | Out-Null
New-Item -ItemType Directory -Force -Path $libsDir | Out-Null
New-Item -ItemType Directory -Force -Path $distDir | Out-Null

Write-Host "Collecting sources..." -ForegroundColor DarkGray
$lines = Get-ChildItem -Path ".\src\main\java" -Recurse -Filter "*.java" |
  ForEach-Object { $_.FullName }
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllLines($sourcesFile, $lines, $utf8NoBom)

Write-Host "Compiling..." -ForegroundColor DarkGray
javac -encoding UTF-8 -d $classesDir "@$sourcesFile"
if ($LASTEXITCODE -ne 0) { throw "javac failed (exit=$LASTEXITCODE)" }

Write-Host "Creating jar..." -ForegroundColor DarkGray
jar --create --file $jarPath --main-class com.namechecking.App -C $classesDir .
if ($LASTEXITCODE -ne 0) { throw "jar failed (exit=$LASTEXITCODE)" }

Write-Host "Preparing resources..." -ForegroundColor DarkGray
$resDir = Join-Path $buildDir "app-resources"
$resRulesDir = Join-Path $resDir "rules"
New-Item -ItemType Directory -Force -Path $resRulesDir | Out-Null
# rules/ 폴더 전체 포함 (시스템목록/전송타입 등)
Copy-Item -Force -Recurse ".\\rules\\*" $resRulesDir

Write-Host "Packaging app-image (portable folder)..." -ForegroundColor Green
# app-image는 WiX 없이도 dist/ 아래에 실행 가능한 .exe 런처가 포함된 폴더가 생성됩니다.
# rules/ 폴더를 앱에 포함(기본 규칙 파일 제공)합니다.
$outApp = Join-Path $distDir "NameChecking"
if (Test-Path $outApp) {
  Remove-Item -Recurse -Force $outApp
}
jpackage `
  --type app-image `
  --name "NameChecking" `
  --app-version "0.1.0" `
  --input $libsDir `
  --main-jar "namechecking.jar" `
  --dest $distDir
if ($LASTEXITCODE -ne 0) { throw "jpackage failed (exit=$LASTEXITCODE)" }

# rules/ 폴더를 app-image 루트(exe 옆)에 포함
$outRules = Join-Path $outApp "rules"
New-Item -ItemType Directory -Force -Path $outRules | Out-Null
Copy-Item -Force -Recurse ".\\rules\\*" $outRules

Write-Host ""
Write-Host "DONE. Output: $distDir\\NameChecking\\" -ForegroundColor Green
Write-Host ("Executable: " + (Join-Path $distDir "NameChecking\\NameChecking.exe")) -ForegroundColor Green

