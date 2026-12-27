@echo off
setlocal
cd /d "%~dp0"
set GRADLE_VERSION=9.2.1
set TOOLS_DIR=%USERPROFILE%\.voss-build-tools
set GRADLE_HOME=%TOOLS_DIR%\gradle-%GRADLE_VERSION%

where java >nul 2>nul
if errorlevel 1 (
  echo Java was not found. Install JDK 21 and try again.
  pause
  exit /b 1
)

java -version 2>&1 | findstr /C:"21." >nul
if errorlevel 1 echo Note: this project targets Java 21. Check that JAVA_HOME points to JDK 21.

if not exist "%GRADLE_HOME%\bin\gradle.bat" (
  if not exist "%TOOLS_DIR%" mkdir "%TOOLS_DIR%"
  echo Downloading Gradle %GRADLE_VERSION%...
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; Invoke-WebRequest 'https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip' -OutFile '%TOOLS_DIR%\gradle.zip'; Expand-Archive -Force '%TOOLS_DIR%\gradle.zip' '%TOOLS_DIR%'; Remove-Item '%TOOLS_DIR%\gradle.zip'"
  if errorlevel 1 (
    echo Could not download Gradle. Check your internet connection.
    pause
    exit /b 1
  )
)

call "%GRADLE_HOME%\bin\gradle.bat" --no-daemon clean build
if errorlevel 1 (
  echo Build failed. Copy the error text when requesting help.
  pause
  exit /b 1
)
echo.
echo Build complete: %CD%\build\libs\voss-client-1.0.0.jar
pause
