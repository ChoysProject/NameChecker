@echo off
setlocal enabledelayedexpansion

REM 콘솔 한글 깨짐 방지
chcp 65001 >nul

echo == NameChecking(Java) build ^& run ==

cd /d %~dp0

set "BUILD_DIR=%~dp0build"
set "CLASSES_DIR=%BUILD_DIR%\classes"
set "SOURCES_FILE=%BUILD_DIR%\sources.txt"

if not exist "%CLASSES_DIR%" mkdir "%CLASSES_DIR%" >nul 2>&1

echo Collecting sources...
dir /s /b "src\main\java\*.java" > "%SOURCES_FILE%"

echo Compiling...
javac -encoding UTF-8 -d "%CLASSES_DIR%" @"%SOURCES_FILE%"
if errorlevel 1 (
  echo.
  echo [ERROR] javac failed. JDK 설치/환경변수를 확인하세요. ^(java -version / javac -version^)
  exit /b 1
)

echo Running UI...
REM IMPORTANT: 실행 위치가 java\여야 rules\ 상대경로가 맞습니다.
java -cp "%CLASSES_DIR%" com.namechecking.App

endlocal

