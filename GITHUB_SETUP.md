# GitHub Releases ile Otomatik Güncelleme Kurulumu

## 1. Projeyi GitHub'a Yükleyin

### İlk Kurulum

```bash
# Git repository başlat
git init
git add .
git commit -m "Initial commit"

# GitHub'da yeni repository oluşturun, sonra:
git remote add origin https://github.com/KULLANICI_ADI/REPO_ADI.git
git branch -M main
git push -u origin main
```

### Veya GitHub Desktop ile:
1. GitHub Desktop'ı açın
2. File > Add Local Repository
3. Proje klasörünü seçin
4. Publish repository tıklayın

---

## 2. BuildConfig Ayarları

`app/build.gradle.kts` dosyasında GitHub bilgilerinizi güncelleyin:

```kotlin
buildConfigField("String", "GITHUB_OWNER", "\"KULLANICI_ADI\"")
buildConfigField("String", "GITHUB_REPO", "\"REPO_ADI\"")
```

**Örnek:**
```kotlin
buildConfigField("String", "GITHUB_OWNER", "\"ahmet123\"")
buildConfigField("String", "GITHUB_REPO", "\"jarvis-ai\"")
```

---

## 3. İlk Release Oluşturma

### Yöntem 1: GitHub Web Arayüzü (Kolay)

1. **GitHub repository sayfanıza gidin**
2. **Releases** sekmesine tıklayın
3. **"Create a new release"** butonuna tıklayın
4. **Tag version:** `v1.0` (veya `1.0`)
5. **Release title:** `Version 1.0`
6. **Release notes:** Güncelleme notlarınızı yazın
7. **APK dosyasını sürükleyip bırakın** (`app-release.apk`)
8. **"Publish release"** tıklayın

### Yöntem 2: Git Komutları

```bash
# APK'yı build et
./gradlew assembleRelease

# Tag oluştur
git tag v1.0

# Tag'i GitHub'a gönder
git push origin v1.0

# GitHub'da Release oluşturun ve APK'yı yükleyin
```

---

## 4. Otomatik Build ve Release (GitHub Actions)

Projeye `.github/workflows/release.yml` dosyası eklendi. Bu sayede:

1. **Tag oluşturduğunuzda** otomatik build yapılır
2. **APK otomatik olarak Release'e eklenir**

### Kullanım:

```bash
# Yeni versiyon için tag oluştur
git tag v1.1
git push origin v1.1

# GitHub Actions otomatik olarak:
# 1. APK build eder
# 2. Release oluşturur
# 3. APK'yı release'e ekler
```

**Not:** İlk kez kullanıyorsanız, GitHub Actions'ın çalışması için bir kez manuel release oluşturmanız gerekebilir.

---

## 5. Version Code Yönetimi

### Tag Formatı

GitHub tag'leri şu formatta olmalı:
- `v1.0` → Version Code: 10
- `v1.1` → Version Code: 11
- `v1.2.3` → Version Code: 123
- `v2.0` → Version Code: 200

### APK Version Code'u Güncelleme

Her yeni release için `app/build.gradle.kts` dosyasında version code'u artırın:

```kotlin
defaultConfig {
    versionCode = 2  // Her release'de artırın
    versionName = "1.1"
}
```

**Önemli:** GitHub tag'i ile version code eşleşmeli!

---

## 6. Test

### Manuel Test

1. **Eski versiyon APK'yı yükleyin** (örn: v1.0)
2. **Yeni release oluşturun** (örn: v1.1)
3. **Uygulamayı açın** - 5 saniye sonra güncelleme kontrolü yapılır
4. **Güncelleme bulunursa** otomatik indirilir ve yüklenir

### API Test

GitHub API'yi doğrudan test edin:

```bash
curl https://api.github.com/repos/KULLANICI_ADI/REPO_ADI/releases/latest
```

**Beklenen çıktı:**
```json
{
  "tag_name": "v1.1",
  "name": "Version 1.1",
  "assets": [
    {
      "name": "app-release.apk",
      "browser_download_url": "https://github.com/.../app-release.apk",
      "content_type": "application/vnd.android.package-archive"
    }
  ]
}
```

---

## 7. Release Notları Örneği

Her release'de şunları ekleyin:

```markdown
## Yeni Özellikler
- Yeni intent'ler eklendi
- Performans iyileştirmeleri

## Hata Düzeltmeleri
- Wake word algılama hatası düzeltildi
- OBD bağlantı sorunu çözüldü

## Bilinen Sorunlar
- Android 10'da bazı cihazlarda TTS sorunu var
```

---

## 8. Sorun Giderme

### Güncelleme bulunamıyor

1. **Tag formatını kontrol edin:** `v1.0` şeklinde olmalı
2. **APK dosyasının release'de olduğundan emin olun**
3. **Version code'un tag ile eşleştiğinden emin olun**

### APK indirilemiyor

1. **GitHub token gerekli mi?** Genelde gerekmez (public repo)
2. **APK dosya adı `.apk` ile bitiyor mu?**
3. **Release'de APK var mı?** Assets bölümünü kontrol edin

### Build hatası

1. **Keystore yapılandırması:** Release APK için signing gerekli
2. **Dependencies:** Tüm dependencies doğru mu?
3. **Gradle version:** Uyumlu versiyon kullanılıyor mu?

---

## 9. Güvenlik Notları

- ✅ **Public repository** kullanıyorsanız APK herkes tarafından indirilebilir
- ✅ **Private repository** kullanmak için GitHub token gerekir (ileride eklenebilir)
- ✅ **APK imzalama:** Tüm release'lerde aynı keystore kullanın
- ✅ **HTTPS:** GitHub otomatik HTTPS kullanır

---

## 10. Hızlı Başlangıç Checklist

- [ ] Projeyi GitHub'a yükledim
- [ ] `app/build.gradle.kts` dosyasında GITHUB_OWNER ve GITHUB_REPO ayarladım
- [ ] İlk release oluşturdum (v1.0)
- [ ] APK'yı release'e ekledim
- [ ] Version code'u güncelledim
- [ ] Test ettim (eski versiyon → yeni versiyon)

---

## Örnek Workflow

```bash
# 1. Kod değişiklikleri yap
# 2. Version code'u artır (build.gradle.kts)
versionCode = 2
versionName = "1.1"

# 3. Commit ve push
git add .
git commit -m "Version 1.1 - Yeni özellikler"
git push

# 4. Tag oluştur ve push
git tag v1.1
git push origin v1.1

# 5. GitHub'da Release oluştur (veya GitHub Actions otomatik yapar)
# 6. APK'yı release'e ekle (eğer Actions kullanmıyorsanız)
```

Artık uygulama otomatik olarak GitHub'dan güncellemeleri kontrol edecek! 🚀

