# Git Push Sorun Giderme

## Sorun: Permission Denied (403)

Eğer "Permission denied" hatası alıyorsanız:

### Çözüm 1: GitHub Desktop Kullanın (En Kolay)

1. GitHub Desktop'ı indirin: https://desktop.github.com/
2. File > Clone Repository > URL sekmesi
3. `https://github.com/ThatMert/Atlas.git` yazın
4. Clone edin
5. Dosyaları kopyalayın
6. Commit ve Push yapın

### Çözüm 2: Personal Access Token

1. GitHub'da Settings > Developer settings > Personal access tokens > Tokens (classic)
2. "Generate new token" tıklayın
3. İsim verin (örn: "Atlas Project")
4. `repo` scope'unu seçin
5. "Generate token" tıklayın
6. Token'ı kopyalayın (bir daha gösterilmez!)

Sonra şu komutu çalıştırın:

```bash
git remote set-url origin https://TOKEN@github.com/ThatMert/Atlas.git
git push -u origin main
```

### Çözüm 3: SSH Kullanın

1. SSH key oluşturun:
```bash
ssh-keygen -t ed25519 -C "your_email@example.com"
```

2. Public key'i GitHub'a ekleyin:
```bash
cat ~/.ssh/id_ed25519.pub
```
Bu çıktıyı GitHub > Settings > SSH and GPG keys > New SSH key

3. Remote URL'i değiştirin:
```bash
git remote set-url origin git@github.com:ThatMert/Atlas.git
git push -u origin main
```

### Çözüm 4: Windows Credential Manager

1. Control Panel > Credential Manager
2. Windows Credentials sekmesi
3. `git:https://github.com` entry'sini bulun ve silin
4. Tekrar push deneyin, GitHub kullanıcı adı/şifre isteyecek

