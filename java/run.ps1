$ErrorActionPreference = "Stop"

# 콘솔 한글 깨짐 방지 (Windows PowerShell 5.x / 일부 터미널 환경)
[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)

Write-Host "== NameChecking(Java) build & run ==" -ForegroundColor Cyan

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $root

$buildDir = Join-Path $root "build"
$classesDir = Join-Path $buildDir "classes"
$sourcesFile = Join-Path $buildDir "sources.txt"

New-Item -ItemType Directory -Force -Path $classesDir | Out-Null

Write-Host "Collecting sources..." -ForegroundColor DarkGray
$lines = Get-ChildItem -Path ".\src\main\java" -Recurse -Filter "*.java" |
  ForEach-Object { $_.FullName }

# Windows PowerShell 5.x의 -Encoding UTF8은 BOM이 붙을 수 있어 javac가 첫 파일명을 깨뜨립니다.
# BOM 없는 UTF-8로 저장합니다.
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllLines($sourcesFile, $lines, $utf8NoBom)

Write-Host "Compiling..." -ForegroundColor DarkGray
javac -encoding UTF-8 -d $classesDir "@$sourcesFile"

Write-Host "Running UI..." -ForegroundColor Green
# IMPORTANT: 실행 위치가 java/여야 rules/ 상대경로가 맞습니다.
java -cp $classesDir com.namechecking.App

