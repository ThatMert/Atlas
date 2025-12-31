# Update API Örnek Yapılandırması

## API Endpoint

Update kontrolü için backend'inizde bir endpoint oluşturun:

### Endpoint: `GET /api/update/check`

### Response Format (JSON):

```json
{
  "versionCode": 2,
  "versionName": "1.1",
  "downloadUrl": "https://your-server.com/downloads/jarvis-v1.1.apk",
  "minVersionCode": 1,
  "releaseNotes": "Yeni özellikler ve hata düzeltmeleri",
  "forceUpdate": false
}
```

### Alan Açıklamaları:

- **versionCode**: Yeni APK'nın version code'u (mutlaka mevcut versiyondan büyük olmalı)
- **versionName**: Versiyon adı (örn: "1.1", "2.0.0")
- **downloadUrl**: APK dosyasının direkt indirme linki
- **minVersionCode**: (Opsiyonel) Minimum desteklenen versiyon
- **releaseNotes**: (Opsiyonel) Güncelleme notları
- **forceUpdate**: (Opsiyonel) Zorunlu güncelleme mi?

## Örnek Backend Implementasyonu

### Node.js/Express Örneği:

```javascript
app.get('/api/update/check', (req, res) => {
  const currentVersion = parseInt(req.query.versionCode) || 0;
  
  const latestVersion = {
    versionCode: 2,
    versionName: "1.1",
    downloadUrl: "https://your-server.com/downloads/jarvis-v1.1.apk",
    minVersionCode: 1,
    releaseNotes: "Yeni özellikler eklendi",
    forceUpdate: false
  };
  
  if (latestVersion.versionCode > currentVersion) {
    res.json(latestVersion);
  } else {
    res.status(204).send(); // No update
  }
});
```

### PHP Örneği:

```php
<?php
header('Content-Type: application/json');

$currentVersion = isset($_GET['versionCode']) ? intval($_GET['versionCode']) : 0;

$latestVersion = [
    'versionCode' => 2,
    'versionName' => '1.1',
    'downloadUrl' => 'https://your-server.com/downloads/jarvis-v1.1.apk',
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

## APK Dosya Sunucusu

APK dosyalarınızı sunmak için:

1. **HTTPS kullanın** (güvenlik için)
2. **Doğrudan indirme linki** sağlayın (redirect olmamalı)
3. **Content-Type**: `application/vnd.android.package-archive`
4. **CORS ayarları** yapın (gerekirse)

### Nginx Örneği:

```nginx
location /downloads/ {
    alias /var/www/downloads/;
    types {
        application/vnd.android.package-archive apk;
    }
    add_header Content-Disposition "attachment";
}
```

## Güvenlik Önerileri

1. **APK İmzalama**: Tüm APK'ları aynı keystore ile imzalayın
2. **HTTPS**: Tüm iletişimi HTTPS üzerinden yapın
3. **APK Doğrulama**: İndirilen APK'nın imzasını kontrol edin (opsiyonel)
4. **Rate Limiting**: API'ye rate limiting ekleyin
5. **Authentication**: Gerekirse API key veya token kullanın

## Test

1. Backend'inizi test edin:
```bash
curl https://your-server.com/api/update/check?versionCode=1
```

2. APK linkini test edin:
```bash
curl -I https://your-server.com/downloads/jarvis-v1.1.apk
```

## Otomatik Güncelleme Akışı

1. Uygulama açıldığında veya periyodik olarak (1 saatte bir) API'yi kontrol eder
2. Yeni versiyon varsa, APK'yı indirir
3. İndirme tamamlandığında, kullanıcıya yükleme ekranı gösterilir
4. Kullanıcı "Yükle" butonuna tıklar
5. Uygulama yüklenir ve yeniden başlatılır

