@echo off
setlocal enabledelayedexpansion

REM 콘솔 한글 깨짐 방지
chcp 65001 >nul

echo == NameChecking(Java) package (jpackage) ==

cd /d %~dp0

set "BUILD_DIR=%~dp0build"
set "CLASSES_DIR=%BUILD_DIR%\classes"
set "LIBS_DIR=%BUILD_DIR%\libs"
set "SOURCES_FILE=%BUILD_DIR%\sources.txt"
set "JAR_PATH=%LIBS_DIR%\namechecking.jar"
set "DIST_DIR=%~dp0dist"

if not exist "%CLASSES_DIR%" mkdir "%CLASSES_DIR%" >nul 2>&1
if not exist "%LIBS_DIR%" mkdir "%LIBS_DIR%" >nul 2>&1
if not exist "%DIST_DIR%" mkdir "%DIST_DIR%" >nul 2>&1

echo Collecting sources...
dir /s /b "src\main\java\*.java" > "%SOURCES_FILE%"

echo Compiling...
javac -encoding UTF-8 -d "%CLASSES_DIR%" @"%SOURCES_FILE%"
if errorlevel 1 (
  echo [ERROR] javac failed. JDK 설치/환경변수를 확인하세요. ^(java -version / javac -version^)
  exit /b 1
)

echo Creating jar...
jar --create --file "%JAR_PATH%" --main-class com.namechecking.App -C "%CLASSES_DIR%" .
if errorlevel 1 (
  echo [ERROR] jar failed.
  exit /b 1
)

echo Preparing resources...
if not exist "%BUILD_DIR%\app-resources\rules" mkdir "%BUILD_DIR%\app-resources\rules" >nul 2>&1
REM rules/ 폴더 전체 포함
xcopy /E /I /Y "rules" "%BUILD_DIR%\app-resources\rules\" >nul

echo Packaging app-image (portable folder)...
if exist "%DIST_DIR%\NameChecking" rmdir /s /q "%DIST_DIR%\NameChecking"
jpackage ^
  --type app-image ^
  --name "NameChecking" ^
  --app-version "0.1.0" ^
  --input "%LIBS_DIR%" ^
  --main-jar "namechecking.jar" ^
  --dest "%DIST_DIR%"

if errorlevel 1 (
  echo [ERROR] jpackage failed. JDK 버전이 낮거나(jpackage 미포함) 환경이 맞지 않을 수 있습니다.
  echo        JDK 17+ 권장. ^(jpackage --version^)
  exit /b 1
)

echo.
echo DONE. Output: %DIST_DIR%\NameChecking\
echo Executable: %DIST_DIR%\NameChecking\NameChecking.exe

REM rules/ 폴더를 app-image 루트(exe 옆)에 포함
if not exist "%DIST_DIR%\NameChecking\rules" mkdir "%DIST_DIR%\NameChecking\rules" >nul 2>&1
xcopy /E /I /Y "rules" "%DIST_DIR%\NameChecking\rules\" >nul

endlocal

