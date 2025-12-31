# APK Oluşturma Rehberi

## Hızlı Başlangıç

### Yöntem 1: Gradle Komutu (Terminal/Command Prompt)

#### Debug APK (Test için)
```bash
# Windows (PowerShell veya CMD)
.\gradlew assembleDebug

# Linux/Mac
./gradlew assembleDebug
```

APK konumu: `app/build/outputs/apk/debug/app-debug.apk`

#### Release APK (Dağıtım için)
```bash
# Windows
.\gradlew assembleRelease

# Linux/Mac
./gradlew assembleRelease
```

APK konumu: `app/build/outputs/apk/release/app-release.apk`

**ÖNEMLİ**: Release APK için signing (imzalama) gerekir. Aşağıdaki "Release APK İmzalama" bölümüne bakın.

---

### Yöntem 2: Android Studio

1. **Android Studio'yu açın**
2. **Build** menüsünden:
   - Debug APK için: `Build > Build Bundle(s) / APK(s) > Build APK(s)`
   - Release APK için: `Build > Generate Signed Bundle / APK > APK`
3. APK oluşturulduktan sonra bildirimde "locate" linkine tıklayın

---

## Release APK İmzalama (ÖNEMLİ)

Release APK'lar imzalanmalıdır. İki yöntem:

### Yöntem 1: Otomatik Signing (Önerilen)

`app/build.gradle.kts` dosyasına signing config ekleyin:

```kotlin
android {
    // ... mevcut kod ...
    
    signingConfigs {
        create("release") {
            storeFile = file("keystore.jks")  // Keystore dosyası
            storePassword = "your_store_password"
            keyAlias = "jarvis_key"
            keyPassword = "your_key_password"
        }
    }
    
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
            // ... mevcut kod ...
        }
    }
}
```

### Yöntem 2: Manuel İmzalama

1. **Keystore oluştur** (ilk kez):
```bash
keytool -genkey -v -keystore jarvis-release-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias jarvis_key
```

2. **APK'yı imzala**:
```bash
jarsigner -verbose -sigalg SHA1withRSA -digestalg SHA1 -keystore jarvis-release-key.jks app-release-unsigned.apk jarvis_key
```

3. **APK'yı optimize et** (zipalign):
```bash
zipalign -v 4 app-release-unsigned.apk app-release.apk
```

---

## APK Konumları

- **Debug APK**: `app/build/outputs/apk/debug/app-debug.apk`
- **Release APK**: `app/build/outputs/apk/release/app-release.apk`
- **Release Unsigned**: `app/build/outputs/apk/release/app-release-unsigned.apk` (imzalanmamış)

---

## Önemli Notlar

1. **Porcupine Access Key**: APK oluşturmadan önce `app/build.gradle.kts` dosyasındaki `YOUR_ACCESS_KEY_HERE` değerini gerçek access key ile değiştirin.

2. **Model Dosyaları**: Assets klasörüne model dosyalarını eklediğinizden emin olun:
   - `app/src/main/assets/porcupine/jarvis_android.ppn`
   - `app/src/main/assets/vosk/model/` (tüm model dosyaları)
   - `app/src/main/assets/minilm/minilm-l6-v2.onnx`

3. **İlk Build**: İlk build uzun sürebilir (dependencies indirilir).

4. **Gradle Wrapper**: Eğer `gradlew` komutu çalışmıyorsa:
   ```bash
   gradle wrapper
   ```

---

## Sorun Giderme

### "Gradle sync failed" hatası
- Android Studio'da `File > Sync Project with Gradle Files`
- `File > Invalidate Caches / Restart`

### "SDK not found" hatası
- `local.properties` dosyasında SDK yolu doğru olmalı:
  ```
  sdk.dir=C\:\\Users\\YourName\\AppData\\Local\\Android\\Sdk
  ```

### APK çok büyük
- Model dosyaları APK boyutunu artırır (normal)
- ProGuard/R8 ile minify edebilirsiniz (dikkatli olun, model dosyaları korunmalı)

---

## APK Yükleme (Cihaza)

### ADB ile (USB Debugging)
```bash
adb install app-debug.apk
```

### Manuel Yükleme
1. APK dosyasını cihaza kopyalayın
2. Cihazda "Bilinmeyen kaynaklardan yükleme" iznini verin
3. APK dosyasına tıklayarak yükleyin

