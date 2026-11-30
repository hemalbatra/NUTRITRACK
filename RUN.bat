@echo off
cd /d "%~dp0"

if not exist out mkdir out

echo ================================
echo       NutriTrack Starting
echo ================================

echo Compiling Java files...

dir /s /b src\*.java > sources.txt
javac --release 17 --add-modules jdk.httpserver -d out @sources.txt
del sources.txt

if errorlevel 1 (
    echo.
    echo Compilation failed! Check the errors above.
    pause
    exit /b 1
)

echo.
echo Compilation successful!
echo Starting NutriTrack...
echo Open http://localhost:8080 in your browser.
echo.

java --add-modules jdk.httpserver -cp out main.Main

pause