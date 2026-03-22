@echo off
echo ============================================
echo   Custom Crafting Table - Mod Setup
echo ============================================
echo.

:: Create the .github/workflows directory
if not exist ".github\workflows" (
    mkdir ".github\workflows"
    echo Created .github\workflows\ directory
) else (
    echo .github\workflows\ already exists
)

:: Write the workflow file
(
echo name: Build Mod
echo on:
echo   push:
echo     branches: [ "**" ]
echo jobs:
echo   build:
echo     runs-on: ubuntu-latest
echo     steps:
echo       - uses: actions/checkout@v4
echo       - name: Set up JDK 17
echo         uses: actions/setup-java@v4
echo         with:
echo           java-version: '17'
echo           distribution: 'temurin'
echo       - name: Setup Gradle
echo         uses: gradle/actions/setup-gradle@v3
echo         with:
echo           gradle-version: '8.1.1'
echo       - name: Build with Gradle
echo         run: gradle build
echo       - name: Upload JAR
echo         uses: actions/upload-artifact@v4
echo         with:
echo           name: customcrafting-mod
echo           path: build/libs/*.jar
) > ".github\workflows\main.yml"

echo.
echo Workflow file created at: .github\workflows\main.yml
echo.

:: Verify essential files exist
set MISSING=0
if not exist "build.gradle" (
    echo [ERROR] build.gradle not found! Make sure you unzipped into your repo root.
    set MISSING=1
)
if not exist "src\main\java" (
    echo [ERROR] src\main\java not found! Make sure you unzipped into your repo root.
    set MISSING=1
)
if not exist "settings.gradle" (
    echo [ERROR] settings.gradle not found!
    set MISSING=1
)

if %MISSING%==0 (
    echo ============================================
    echo   ALL GOOD! Your project is ready.
    echo.
    echo   Next steps:
    echo     1. git add -A
    echo     2. git commit -m "Initial mod setup"
    echo     3. git push
    echo.
    echo   The Actions tab will show the build running.
    echo ============================================
) else (
    echo.
    echo [ERROR] Some files are missing. Did you unzip
    echo         into the correct directory?
)

echo.
pause
