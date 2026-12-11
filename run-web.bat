@echo off
REM Banking Transaction Simulator - Compile and Start Web Frontend Server

echo Cleaning previous build...
if exist out rmdir /s /q out
mkdir out

echo Compiling Java 17 sources...
javac --release 17 -d out src\exception\*.java src\model\*.java src\service\*.java src\util\*.java src\Main.java src\WebServer.java

if %ERRORLEVEL% EQU 0 (
    echo Compilation successful! Starting WebServer on http://localhost:8080 ...
    echo.
    java -cp out WebServer
) else (
    echo.
    echo [ERROR] Compile failed.
    pause
)
