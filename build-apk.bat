@echo off
echo ========================================
echo Jarvis AI - APK Olusturma
echo ========================================
echo.

echo Debug APK olusturuluyor...
call gradlew.bat assembleDebug

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ========================================
    echo APK basariyla olusturuldu!
    echo.
    echo APK konumu:
    echo app\build\outputs\apk\debug\app-debug.apk
    echo ========================================
) else (
    echo.
    echo HATA: APK olusturulamadi!
    echo.
)

pause

