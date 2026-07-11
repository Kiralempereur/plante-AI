@echo off
setlocal
REM ============================================================
REM  Plantia AI - Compilation "un clic" de l'APK de debug.
REM  L'AGP ne supporte pas Java 25 : on force le JDK 21 fourni
REM  avec Android Studio (JBR).
REM ============================================================

set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
if not exist "%JAVA_HOME%\bin\java.exe" (
  echo [ERREUR] Le JDK d'Android Studio est introuvable a :
  echo     %JAVA_HOME%
  echo Installez Android Studio, ou modifiez la ligne JAVA_HOME de ce script
  echo pour pointer vers un JDK 17 ou 21.
  pause
  exit /b 1
)

echo Compilation de l'APK de debug (JDK 21)...
echo.
call gradlew.bat :app:assembleDebug %*
if errorlevel 1 (
  echo.
  echo [ECHEC] La compilation a echoue. Lisez les messages ci-dessus.
  pause
  exit /b 1
)

echo.
echo [OK] APK genere :
echo     app\build\outputs\apk\debug\app-debug.apk
echo.
echo Pour l'installer sur un telephone branche en USB (debogage USB active) :
echo     "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" install -r app\build\outputs\apk\debug\app-debug.apk
echo.
pause
