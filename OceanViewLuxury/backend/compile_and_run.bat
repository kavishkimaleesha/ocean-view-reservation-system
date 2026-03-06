@echo off
echo Ocean View Resort - Compiling and Starting Backend...
echo.

cd /d "%~dp0"

dir /b lib\*.jar >nul 2>&1
if errorlevel 1 (
    echo ERROR: MySQL Connector JAR not found in backend\lib\
    echo Download from https://dev.mysql.com/downloads/connector/j/
    echo Place the JAR in: backend\lib\
    pause
    exit /b 1
)

if not exist "out" mkdir out

echo Compiling Java files...
javac -cp "lib/*" -d out -sourcepath src src\com\oceanview\app\Main.java

if errorlevel 1 (
    echo Trying PowerShell compile...
    powershell -Command "javac -cp 'lib/*' -d out (Get-ChildItem -Recurse src -Filter *.java | ForEach-Object { $_.FullName })"
)

if errorlevel 1 (
    echo Compilation failed. Ensure Java JDK is installed and in PATH.
    pause
    exit /b 1
)

echo Compilation successful.
echo.
echo Starting backend server on http://localhost:8080
echo Press Ctrl+C to stop.
echo.
java -cp "out;lib/*" com.oceanview.app.Main

pause
