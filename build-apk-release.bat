@echo off
echo ========================================
echo Jarvis AI - Release APK Olusturma
echo ========================================
echo.
echo UYARI: Release APK icin signing (imzalama) gerekir!
echo Eger keystore yoksa, once keystore olusturun:
echo keytool -genkey -v -keystore jarvis-release-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias jarvis_key
echo.
pause

echo Release APK olusturuluyor...
call gradlew.bat assembleRelease

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ========================================
    echo Release APK basariyla olusturuldu!
    echo.
    echo APK konumu:
    echo app\build\outputs\apk\release\app-release.apk
    echo.
    echo NOT: Eger imzalanmamissa, manuel olarak imzalamaniz gerekir.
    echo ========================================
) else (
    echo.
    echo HATA: APK olusturulamadi!
    echo.
)

pause

