# Jarvis AI Assistant - Android Araç İçi Asistan

Araç içi kullanım için tasarlanmış offline-first AI asistan uygulaması. Wake word detection, offline konuşma tanıma, intent algılama ve OBD-II entegrasyonu içerir.

## 🚀 Özellikler

- **Wake Word Detection**: Porcupine (Picovoice) ile custom wake word algılama
- **Offline Speech Recognition**: Vosk ile offline Türkçe konuşma tanıma
- **Intent Detection**: MiniLM embedding modeli ile intent algılama
- **OBD-II Integration**: Bluetooth ELM327 ile araç verileri okuma
- **Text-to-Speech**: Android TTS ile Türkçe cevap üretimi
- **Foreground Service**: Arka planda sürekli çalışan servis
- **Boot Receiver**: Sistem açılışında otomatik başlatma
- **🆕 Otomatik Güncelleme**: GitHub Releases ile OTA güncelleme

## 📋 Gereksinimler

- Android SDK 29+ (Android 10+)
- Target SDK 34 (Android 14)
- Porcupine Access Key (Picovoice Console'dan alın)
- Model dosyaları (assets klasörüne eklenmeli)

## 🛠️ Kurulum

### 1. Porcupine Access Key

`app/build.gradle.kts` dosyasında Porcupine Access Key'i güncelleyin:

```kotlin
buildConfigField("String", "PORCUPINE_ACCESS_KEY", "\"YOUR_ACCESS_KEY_HERE\"")
```

### 2. GitHub Repository Ayarları

`app/build.gradle.kts` dosyasında GitHub bilgilerinizi güncelleyin:

```kotlin
buildConfigField("String", "GITHUB_OWNER", "\"YOUR_GITHUB_USERNAME\"")
buildConfigField("String", "GITHUB_REPO", "\"YOUR_REPO_NAME\"")
```

### 3. Model Dosyaları

Aşağıdaki model dosyalarını `app/src/main/assets/` klasörüne ekleyin:

- **Porcupine**: `porcupine/jarvis_android.ppn` (Picovoice Console'dan custom wake word oluşturun)
- **Vosk**: `vosk/model/` (Türkçe model: https://alphacephei.com/vosk/models)
- **MiniLM**: `minilm/minilm-l6-v2.onnx` (HuggingFace'ten ONNX formatında)

### 4. Intent Embeddings

`app/src/main/assets/intents.json` dosyasındaki embeddings değerlerini MiniLM modeli kullanarak üretin:

```kotlin
val miniLM = MiniLMEngine.getInstance(context)
miniLM.initialize()
val embedding = miniLM.encode("hızım ne")
// embedding'i JSON'a ekle
```

### 5. Build

```bash
./gradlew build
```

## 📦 APK Oluşturma

### Debug APK
```bash
./gradlew assembleDebug
```

APK konumu: `app/build/outputs/apk/debug/app-debug.apk`

### Release APK
```bash
./gradlew assembleRelease
```

APK konumu: `app/build/outputs/apk/release/app-release.apk`

Detaylı bilgi için `BUILD_APK.md` dosyasına bakın.

## 🔄 Otomatik Güncelleme (GitHub Releases)

Uygulama GitHub Releases'ten otomatik olarak güncellemeleri kontrol eder ve yükler.

### Release Oluşturma

1. GitHub repository'de **Releases** sekmesine gidin
2. **"Create a new release"** tıklayın
3. **Tag version:** `v1.0` (veya `v1.1`, `v2.0` vb.)
4. **Release title:** Versiyon adı
5. **APK dosyasını sürükleyip bırakın**
6. **"Publish release"** tıklayın

### Otomatik Build (GitHub Actions)

Tag oluşturduğunuzda otomatik olarak APK build edilir ve release'e eklenir:

```bash
git tag v1.1
git push origin v1.1
```

Detaylı kurulum için `GITHUB_SETUP.md` dosyasına bakın.

## 📁 Proje Yapısı

```
├── app/                    # Ana uygulama modülü
│   ├── JarvisService.kt    # Foreground service
│   ├── BootReceiver.kt    # Boot receiver
│   └── MainActivity.kt     # Launcher activity
├── core/                   # Ortak utilities
│   ├── PermissionsHelper.kt
│   ├── NotificationHelper.kt
│   ├── UpdateManager.kt
│   └── GitHubUpdateManager.kt
├── data/                   # Veri katmanı
│   ├── WakeWordManager.kt
│   ├── VoskSpeechRecognizer.kt
│   ├── MiniLMEngine.kt
│   ├── ObdManager.kt
│   └── IntentRepository.kt
└── domain/                 # İş mantığı
    ├── IntentDetector.kt
    ├── ResponseGenerator.kt
    ├── CommandOrchestrator.kt
    └── TTSManager.kt
```

## 🎯 Kullanım

1. Uygulamayı açın
2. Gerekli izinleri verin (Mikrofon, Bluetooth)
3. Servis otomatik başlar
4. Wake word söyleyin (custom wake word)
5. Komutunuzu söyleyin (örn: "hızım ne", "devir kaç")

## 🔌 OBD-II Bağlantısı

OBD-II cihazını bağlamak için `CommandOrchestrator.setObdManager()` metodunu kullanın:

```kotlin
val obdManager = ObdManager(context)
orchestrator.setObdManager(obdManager, "XX:XX:XX:XX:XX:XX") // Bluetooth MAC adresi
```

## 🔐 İzinler

- `RECORD_AUDIO`: Mikrofon erişimi
- `FOREGROUND_SERVICE`: Arka plan servisi
- `FOREGROUND_SERVICE_MICROPHONE`: Mikrofon foreground service
- `BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT`: Bluetooth (Android 12+)
- `RECEIVE_BOOT_COMPLETED`: Sistem açılışında başlatma
- `REQUEST_INSTALL_PACKAGES`: APK güncelleme için

## 📚 Dokümantasyon

- `BUILD_APK.md` - APK oluşturma rehberi
- `GITHUB_SETUP.md` - GitHub Releases kurulumu
- `UPDATE_API_EXAMPLE.md` - API endpoint örnekleri
- `APK_UPLOAD_GUIDE.md` - APK yükleme rehberi

## ⚠️ Notlar

- Wake word modeli custom olarak oluşturulmalıdır
- Intent embeddings MiniLM modeli ile üretilmelidir
- OBD-II cihazı ELM327 protokolünü desteklemelidir
- Tüm işlemler offline çalışır (internet sadece güncelleme için gerekli)
- GitHub Releases için public repository önerilir

## 📄 Lisans

Bu proje örnek amaçlıdır. Kullanılan kütüphanelerin kendi lisansları geçerlidir.
# Atlas
