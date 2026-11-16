@echo off
REM Banking Transaction Simulator - Build and Run Script

echo Building source list...
dir /s /b src\*.java > sources.txt

echo Compiling Java 17 source files...
if not exist out mkdir out
javac --release 17 -d out @sources.txt

if %ERRORLEVEL% EQU 0 (
    echo Compilation successful! Starting application...
    echo.
    java -cp out Main
) else (
    echo.
    echo [ERROR] Compile failed. Please check your JDK 17 installation.
    pause
)
