@echo off
REM Banking Transaction Simulator - Build and Run Script

echo Cleaning previous build...
if exist out rmdir /s /q out
mkdir out

echo Compiling...
REM Compile from the root, allowing javac to resolve packages
javac --release 17 -d out src\exception\*.java src\model\*.java src\service\*.java src\util\*.java src\Main.java

if %ERRORLEVEL% EQU 0 (
    echo Compilation successful! Starting application...
    echo.
    java -cp out Main
) else (
    echo.
    echo [ERROR] Compile failed.
    pause
)
