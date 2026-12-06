@echo off
REM ============================================================
REM  Build the QR Code Generator debug APK.
REM  Sets up the JDK 17 + Android SDK that were installed during
REM  the initial project setup, then runs the Gradle build.
REM ============================================================

setlocal

REM --- JDK 17 (required by the Android build tools) ---
set "JAVA_HOME=%USERPROFILE%\jdk17-dist\jdk-17.0.19+10"

REM --- Android SDK location ---
set "ANDROID_SDK_ROOT=%LOCALAPPDATA%\Android\Sdk"
set "ANDROID_HOME=%ANDROID_SDK_ROOT%"

set "PATH=%JAVA_HOME%\bin;%PATH%"

echo Using JAVA_HOME=%JAVA_HOME%
echo Using ANDROID_SDK_ROOT=%ANDROID_SDK_ROOT%
echo.

cd /d "%~dp0"
call gradlew.bat assembleDebug --console=plain %*
if errorlevel 1 (
    echo.
    echo BUILD FAILED.
    exit /b 1
)

copy /Y "app\build\outputs\apk\debug\app-debug.apk" "QR-Code-Generator.apk" >nul
echo.
echo ============================================================
echo  Build complete.
echo  APK: %~dp0QR-Code-Generator.apk
echo ============================================================

endlocal
