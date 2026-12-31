@echo off
setlocal EnableExtensions
cd /d "%~dp0"
set "GRADLE_VERSION=9.6.0"
set "GRADLE_HOME_LOCAL=%USERPROFILE%\.gradle\manual\gradle-%GRADLE_VERSION%"

if "%ANDROID_HOME%"=="" if exist "%LOCALAPPDATA%\Android\Sdk" set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
if "%ANDROID_SDK_ROOT%"=="" if not "%ANDROID_HOME%"=="" set "ANDROID_SDK_ROOT=%ANDROID_HOME%"

if "%ANDROID_HOME%"=="" (
  echo ERROR: No se encuentra Android SDK.
  echo Instala Android Studio y configura ANDROID_HOME o ANDROID_SDK_ROOT.
  exit /b 1
)

if not exist "%GRADLE_HOME_LOCAL%\bin\gradle.bat" (
  echo Descargando Gradle %GRADLE_VERSION%...
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; $zip=Join-Path $env:TEMP 'gradle-%GRADLE_VERSION%-bin.zip'; $dest=Join-Path $env:USERPROFILE '.gradle\manual'; New-Item -ItemType Directory -Force -Path $dest | Out-Null; Invoke-WebRequest 'https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip' -OutFile $zip; Expand-Archive -LiteralPath $zip -DestinationPath $dest -Force; Remove-Item $zip -Force"
  if errorlevel 1 exit /b 1
)

call "%GRADLE_HOME_LOCAL%\bin\gradle.bat" --no-daemon testDebugUnitTest assembleDebug
if errorlevel 1 exit /b 1

echo.
echo APK creado en: app\build\outputs\apk\debug\app-debug.apk
endlocal
