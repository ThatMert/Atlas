# APK Yükleme ve Sunma Rehberi

## Seçenek 1: Basit Dosya Sunucusu (Hızlı Başlangıç)

### GitHub Releases (ÜCRETSİZ - Önerilen)

1. **GitHub'da repository oluşturun**
2. **Release oluşturun:**
   - Repository > Releases > "Draft a new release"
   - Tag: `v1.1` (versiyon numarası)
   - Title: `Version 1.1`
   - APK dosyasını sürükleyip bırakın
   - "Publish release" tıklayın

3. **APK Linkini Alın:**
   - Release sayfasında APK dosyasına sağ tıklayın
   - "Copy link address" seçin
   - Link şöyle olacak: `https://github.com/kullaniciadi/repo/releases/download/v1.1/app-release.apk`

4. **API Endpoint Oluşturun:**
   - GitHub Pages veya basit bir JSON dosyası kullanabilirsiniz
   - Örnek: `https://raw.githubusercontent.com/kullaniciadi/repo/main/update.json`

**update.json örneği:**
```json
{
  "versionCode": 2,
  "versionName": "1.1",
  "downloadUrl": "https://github.com/kullaniciadi/repo/releases/download/v1.1/app-release.apk",
  "minVersionCode": 1,
  "releaseNotes": "Yeni özellikler eklendi",
  "forceUpdate": false
}
```

---

### Google Drive / Dropbox (Basit)

1. **APK'yı Google Drive'a yükleyin**
2. **Paylaşım linkini alın** (herkese açık)
3. **Direkt indirme linkine çevirin:**
   - Google Drive: `https://drive.google.com/uc?export=download&id=FILE_ID`
   - Dropbox: `https://www.dropbox.com/s/FILE_ID/app.apk?dl=1`

**Not:** Bu yöntemler bazen redirect yapar, bu yüzden daha iyi alternatifler aşağıda.

---

## Seçenek 2: Kendi Sunucunuz (Önerilen)

### VPS / Cloud Sunucu (DigitalOcean, AWS, vb.)

#### 1. APK Dosyasını Sunucuya Yükleyin

**SCP ile (Linux/Mac):**
```bash
scp app-release.apk kullanici@sunucu.com:/var/www/downloads/jarvis-v1.1.apk
```

**FTP/SFTP ile:**
- FileZilla gibi bir FTP client kullanın
- APK'yı `/var/www/downloads/` klasörüne yükleyin

#### 2. Web Sunucusu Yapılandırması

**Nginx Örneği:**
```nginx
server {
    listen 80;
    server_name your-domain.com;
    
    # APK dosyaları için
    location /downloads/ {
        alias /var/www/downloads/;
        types {
            application/vnd.android.package-archive apk;
        }
        add_header Content-Disposition "attachment";
        add_header Content-Type "application/vnd.android.package-archive";
    }
    
    # API endpoint
    location /api/update/check {
        proxy_pass http://localhost:3000/api/update/check;
    }
}
```

**Apache Örneği (.htaccess):**
```apache
<FilesMatch "\.apk$">
    Header set Content-Type "application/vnd.android.package-archive"
    Header set Content-Disposition "attachment"
</FilesMatch>
```

#### 3. API Endpoint Oluşturun

**Node.js/Express Örneği:**
```javascript
const express = require('express');
const app = express();

app.get('/api/update/check', (req, res) => {
    const currentVersion = parseInt(req.query.versionCode) || 0;
    
    const latestVersion = {
        versionCode: 2,
        versionName: "1.1",
        downloadUrl: "https://your-domain.com/downloads/jarvis-v1.1.apk",
        minVersionCode: 1,
        releaseNotes: "Yeni özellikler eklendi",
        forceUpdate: false
    };
    
    if (latestVersion.versionCode > currentVersion) {
        res.json(latestVersion);
    } else {
        res.status(204).send();
    }
});

app.listen(3000);
```

---

## Seçenek 3: Firebase Hosting (ÜCRETSİZ - Kolay)

### 1. Firebase Projesi Oluşturun

```bash
npm install -g firebase-tools
firebase login
firebase init hosting
```

### 2. APK ve JSON Dosyalarını Yükleyin

**Klasör yapısı:**
```
public/
  ├── downloads/
  │   └── jarvis-v1.1.apk
  └── api/
      └── update.json
```

**update.json:**
```json
{
  "versionCode": 2,
  "versionName": "1.1",
  "downloadUrl": "https://your-project.web.app/downloads/jarvis-v1.1.apk",
  "minVersionCode": 1,
  "releaseNotes": "Yeni özellikler",
  "forceUpdate": false
}
```

### 3. Deploy Edin

```bash
firebase deploy --only hosting
```

### 4. API Endpoint

Firebase Hosting'de `rewrites` kullanın:

**firebase.json:**
```json
{
  "hosting": {
    "public": "public",
    "rewrites": [
      {
        "source": "/api/update/check",
        "destination": "/api/update.json"
      }
    ]
  }
}
```

---

## Seçenek 4: Basit PHP Backend (En Kolay)

### 1. Web Hosting'e Yükleyin

**Klasör yapısı:**
```
public_html/
  ├── downloads/
  │   └── jarvis-v1.1.apk
  └── api/
      └── check.php
```

### 2. check.php Dosyası

```php
<?php
header('Content-Type: application/json');
header('Access-Control-Allow-Origin: *');

$currentVersion = isset($_GET['versionCode']) ? intval($_GET['versionCode']) : 0;

$latestVersion = [
    'versionCode' => 2,
    'versionName' => '1.1',
    'downloadUrl' => 'https://your-domain.com/downloads/jarvis-v1.1.apk',
    'minVersionCode' => 1,
    'releaseNotes' => 'Yeni özellikler eklendi',
    'forceUpdate' => false
];

if ($latestVersion['versionCode'] > $currentVersion) {
    echo json_encode($latestVersion);
} else {
    http_response_code(204);
}
?>
```

### 3. .htaccess (APK için)

```apache
<FilesMatch "\.apk$">
    Header set Content-Type "application/vnd.android.package-archive"
</FilesMatch>
```

---

## Hızlı Test Yöntemi (Geliştirme İçin)

### Local Network (Aynı WiFi)

1. **APK'yı bilgisayarınızda bir klasöre koyun**
2. **Python basit sunucu başlatın:**
```bash
cd /path/to/apk/folder
python -m http.server 8000
```

3. **IP adresinizi öğrenin:**
```bash
# Windows
ipconfig

# Linux/Mac
ifconfig
```

4. **API URL:**
```
http://192.168.1.100:8000/api/update.json
```

5. **APK URL:**
```
http://192.168.1.100:8000/app-release.apk
```

**Not:** Bu sadece test için! Production'da HTTPS kullanın.

---

## Önerilen Yapı

```
Sunucu/
├── api/
│   └── update/
│       └── check.php (veya check.json)
├── downloads/
│   ├── jarvis-v1.0.apk
│   ├── jarvis-v1.1.apk
│   └── jarvis-v1.2.apk
└── index.html (opsiyonel)
```

---

## Güvenlik Kontrol Listesi

- [ ] HTTPS kullanın (HTTP değil!)
- [ ] APK dosyalarını aynı keystore ile imzalayın
- [ ] API'ye rate limiting ekleyin
- [ ] APK dosyalarının doğru Content-Type ile sunulduğundan emin olun
- [ ] CORS ayarlarını yapın (gerekirse)

---

## Test

### 1. APK Linkini Test Edin:
```bash
curl -I https://your-domain.com/downloads/jarvis-v1.1.apk
```

**Beklenen çıktı:**
```
HTTP/1.1 200 OK
Content-Type: application/vnd.android.package-archive
Content-Length: 12345678
```

### 2. API'yi Test Edin:
```bash
curl "https://your-domain.com/api/update/check?versionCode=1"
```

**Beklenen çıktı:**
```json
{
  "versionCode": 2,
  "versionName": "1.1",
  "downloadUrl": "https://your-domain.com/downloads/jarvis-v1.1.apk",
  ...
}
```

---

## En Kolay Yöntem (Önerilen)

**GitHub Releases + GitHub Pages JSON:**

1. APK'yı GitHub Release'e yükleyin
2. `update.json` dosyasını repository'ye ekleyin
3. GitHub Pages'i aktif edin
4. API URL: `https://kullaniciadi.github.io/repo/update.json`

Bu yöntem **tamamen ücretsiz** ve **kolay kurulum** sağlar!

