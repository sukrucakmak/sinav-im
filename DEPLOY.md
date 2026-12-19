# sinav.im — Sunucu kurulumu (Hetzner CX23, Ubuntu 26.04 LTS)

Bu rehber boş bir sunucudan `https://sinav.im` yayınına kadar olan adımları anlatır.
`SUNUCU_IP` yazan yerlere Hetzner panelindeki IPv4 adresini yazın.

## 0. Hetzner Cloud Firewall

Hetzner panelinde **Firewalls → Create Firewall**. Gelen trafik (Inbound) için şu kuralları ekleyip sunucuya bağlayın:

| Protokol | Port | Kaynak |
| --- | --- | --- |
| TCP | 22 | Any (mümkünse yalnızca kendi IP'niz) |
| TCP | 80 | Any |
| TCP | 443 | Any |
| UDP | 443 | Any (HTTP/3) |

> Docker, sunucudaki `ufw` kurallarını atlar. Bu yüzden asıl koruma Hetzner Cloud Firewall'dur.
>
> İsteğe bağlı: site Cloudflare proxy arkasında olduğundan (1. adım), 80/443 kurallarında kaynağı "Any" yerine
> Cloudflare IP aralıklarıyla (https://www.cloudflare.com/ips-v4 ve `/ips-v6`) sınırlarsanız sunucuya
> Cloudflare'ı atlayarak doğrudan ulaşılamaz.

## 1. DNS (Cloudflare)

Alan adı GoDaddy'de kayıtlı, ama nameserver'ları **Cloudflare**'da; kayıtlar Cloudflare panelinden yönetilir
(Cloudflare → sinav.im → **DNS → Records**):

| Tip | Ad | Değer | Proxy |
| --- | --- | --- | --- |
| A | `@` | `SUNUCU_IP` | **Proxied** (turuncu bulut) |
| A veya CNAME | `www` | `SUNUCU_IP` / `sinav.im` | **Proxied** (turuncu bulut) |

Site Cloudflare proxy arkasında çalışır; ziyaretçi Cloudflare'a, Cloudflare sunucuya bağlanır.
Cloudflare panelinde ayrıca:

1. **SSL/TLS → Overview**: şifreleme modu **Full (strict)**. ("Flexible" sonsuz yönlendirme döngüsü yapar.)
2. **SSL/TLS → Edge Certificates**: Universal SSL **Active** olmalı. Zone yeni eklendiyse 24 saate kadar
   sürebilir; o zamana kadar kayıtları gri bulutta tutarsanız ziyaretçiler `ERR_SSL_VERSION_OR_CIPHER_MISMATCH` görmez.
3. **SSL/TLS → Origin Server → Create Certificate**: `sinav.im` ve `*.sinav.im` için 15 yıllık Origin sertifikası.
   Sertifikayı `origin.pem`, anahtarı `origin.key` olarak kaydedin (8. adımda sunucuya konur).

> Origin sertifikasına yalnızca Cloudflare güvenir. Bir kaydı gri buluta çevirirseniz o adreste tarayıcılar
> sertifika hatası verir; ikisini de turuncu bulutta tutun.

Yayılması birkaç dakika sürebilir. Kontrol (Windows; proxy açıkken Cloudflare adresleri görünür, sunucu IP'si değil):

```powershell
Resolve-DnsName sinav.im -Type A -Server 1.1.1.1 -DnsOnly
Resolve-DnsName www.sinav.im -Server 1.1.1.1 -DnsOnly
```

## 2. İlk bağlantı (Windows'tan)

```powershell
ssh -i $HOME\.ssh\hetzner_sinavim root@SUNUCU_IP
```

Kolaylık için Windows'ta `C:\Users\<kullanıcı>\.ssh\config` dosyasına şunu ekleyin; sonra `ssh sinavim` yeterli olur:

```
Host sinavim
    HostName SUNUCU_IP
    User deploy
    IdentityFile ~/.ssh/hetzner_sinavim
```

(`deploy` kullanıcısı 4. adımda oluşturuluyor; o zamana kadar `root` ile bağlanın.)

## 3. Sistem güncellemesi ve swap

Sunucuda, `root` olarak:

```bash
apt update && apt -y upgrade
timedatectl set-timezone Europe/Istanbul

# 2 GB swap (derleme ve ani bellek artışları için)
fallocate -l 2G /swapfile
chmod 600 /swapfile
mkswap /swapfile
swapon /swapfile
echo '/swapfile none swap sw 0 0' >> /etc/fstab
echo 'vm.swappiness=10' > /etc/sysctl.d/99-swap.conf
sysctl --system
```

Ubuntu güvenlik güncellemelerini `unattended-upgrades` ile zaten otomatik kurar.

## 4. `deploy` kullanıcısı ve SSH sıkılaştırma

```bash
adduser --disabled-password --gecos "" deploy
usermod -aG sudo deploy
mkdir -p /home/deploy/.ssh
cp /root/.ssh/authorized_keys /home/deploy/.ssh/
chown -R deploy:deploy /home/deploy/.ssh
chmod 700 /home/deploy/.ssh && chmod 600 /home/deploy/.ssh/authorized_keys

# deploy kullanıcısı sudo'yu parolasız kullanabilsin (parolası yok)
echo 'deploy ALL=(ALL) NOPASSWD:ALL' > /etc/sudoers.d/deploy
chmod 440 /etc/sudoers.d/deploy
```

**Önce yeni kullanıcıyla girebildiğinizi test edin.** Root oturumunu kapatmadan, Windows'ta ikinci bir terminal açın:

```powershell
ssh -i $HOME\.ssh\hetzner_sinavim deploy@SUNUCU_IP
```

Girebildiyseniz (root terminalinde) parolayla ve root ile girişi kapatın:

```bash
cat > /etc/ssh/sshd_config.d/00-hardening.conf <<'EOF'
PasswordAuthentication no
KbdInteractiveAuthentication no
PermitRootLogin no
EOF
sshd -t && systemctl restart ssh
```

Bundan sonra hep `deploy` kullanıcısıyla bağlanın.

### fail2ban (SSH kaba kuvvet koruması)

SSH portuna internetten saatte yüzlerce bot denemesi gelir. Parola girişi kapalı olduğu için içeri giremezler,
ama fail2ban 10 dakikada 5 kez başarısız olan IP'yi 1 saat engeller (tekrar edenlerde süre katlanır, en fazla 1 hafta).

```bash
sudo apt-get install -y fail2ban
sudo tee /etc/fail2ban/jail.d/sinavim.local >/dev/null <<EOF
[DEFAULT]
# Kendi bağlantınız asla engellenmez (IP'niz değişirse güncelleyin)
ignoreip = 127.0.0.1/8 ::1 ${SSH_CLIENT%% *}
bantime = 1h
findtime = 10m
maxretry = 5
bantime.increment = true
bantime.maxtime = 1w

[sshd]
enabled = true
backend = systemd
# Ubuntu 26.04 (OpenSSH 9.8+) girişleri sshd-session sürecinden loglar; Debian'ın varsayılan
# "_COMM=sshd" eşleşmesi bunları kaçırır, bu yüzden yalnızca birime göre eşleştiriyoruz.
journalmatch = _SYSTEMD_UNIT=ssh.service
mode = aggressive
EOF
sudo systemctl enable --now fail2ban
sudo systemctl restart fail2ban
sudo fail2ban-client status sshd
```

Kendinizi yanlışlıkla engellerseniz (1 saat beklemek istemezseniz): başka bir ağdan (ör. telefonun mobil
verisi) bağlanıp `sudo fail2ban-client set sshd unbanip <IP>` çalıştırın. Hiç bağlanamıyorsanız Hetzner
panelinde **Rescue → Reset root password** ile root parolası alıp **Console**'dan root olarak girin
(root'un SSH ile girişi kapalıdır, konsol girişi açıktır).

## 5. Docker kurulumu

`deploy` olarak:

Ubuntu'nun kendi paketleri kullanılır (Docker'ın `get.docker.com` betiği yeni Ubuntu sürümlerini geç destekler):

```bash
sudo apt-get update
sudo apt-get install -y docker.io docker-compose-v2 docker-buildx
sudo systemctl enable --now docker
sudo usermod -aG docker deploy
exit   # grup üyeliğinin geçerli olması için çıkıp tekrar bağlanın
```

`docker-buildx` gerekli: Dockerfile'lar BuildKit önbellek bağlamaları (`--mount=type=cache`) kullanıyor.

Tekrar bağlandıktan sonra kontrol:

```bash
docker version && docker compose version
```

## 6. Kodu sunucuya alma

```bash
sudo mkdir -p /opt/sinavim && sudo chown deploy:deploy /opt/sinavim
git clone https://github.com/sukrucakmak/sinav-im.git /opt/sinavim
cd /opt/sinavim
```

## 7. `.env` (gizli değerler)

```bash
cd /opt/sinavim
cp .env.example .env
sed -i "s|^POSTGRES_PASSWORD=.*|POSTGRES_PASSWORD=$(openssl rand -hex 24)|" .env
sed -i "s|^JWT_SECRET=.*|JWT_SECRET=$(openssl rand -base64 48 | tr -d '\n')|" .env
chmod 600 .env
nano .env   # GOOGLE_CLIENT_ID varsa buraya yazın
```

> `POSTGRES_PASSWORD`, veritabanı ilk oluşturulurken kullanılır. İlk çalıştırmadan **sonra** değiştirirseniz
> API veritabanına bağlanamaz; değiştirmek gerekirse Postgres içinde de `ALTER USER` ile güncelleyin.

Google ile giriş için Google Cloud Console'da OAuth istemcisinin **Authorized JavaScript origins** listesine
`https://sinav.im` ekli olmalı.

### Mail (e-posta doğrulama ve sınav sonuçları)

Mailler Brevo SMTP üzerinden `bildirim@sinav.im` adresinden gider. sinav.im alan adı Brevo'da doğrulanmış olmalı
(Cloudflare DNS'te `brevo-code` TXT, `brevo1/brevo2._domainkey` CNAME, SPF'te `include:spf.brevo.com`, `_dmarc` TXT).
`.env` dosyasına şunları ekleyin (anahtar Brevo > SMTP & API > SMTP sekmesinde):

```bash
MAIL_HOST=smtp-relay.brevo.com
MAIL_PORT=587
MAIL_USERNAME=<Brevo SMTP login, ör. xxxx@smtp-brevo.com>
MAIL_PASSWORD=<Brevo SMTP anahtarı>
MAIL_FROM=sinav.im <bildirim@sinav.im>
APP_BASE_URL=https://sinav.im
```

`MAIL_HOST` boşsa uygulama çalışmaya devam eder, mailler yalnızca loglanır. Gönderimi API loglarından izleyin:
`docker compose logs api | grep -i mail`. Brevo'nun ücretsiz planı günde 300 maille sınırlıdır.

## 8. Yayına alma

Önce Cloudflare Origin sertifikasını sunucuya koyun (Windows'tan; dosya adlarını kendi kaydettiğiniz adlarla değiştirin):

```powershell
ssh -i $HOME\.ssh\hetzner_sinavim deploy@SUNUCU_IP "install -d -m 700 /opt/sinavim/certs"
scp -i $HOME\.ssh\hetzner_sinavim $HOME\.ssh\sinavim.origin.pem deploy@SUNUCU_IP:/opt/sinavim/certs/origin.pem
scp -i $HOME\.ssh\hetzner_sinavim $HOME\.ssh\sinavim.origin.key deploy@SUNUCU_IP:/opt/sinavim/certs/origin.key
ssh -i $HOME\.ssh\hetzner_sinavim deploy@SUNUCU_IP "chmod 600 /opt/sinavim/certs/origin.key"
```

`certs/` klasörü `.gitignore`'da; repoya girmez. Sonra sunucuda:

```bash
cd /opt/sinavim
docker compose --profile prod up -d --build
```

İlk derleme (Maven + npm) birkaç dakika sürer. İzlemek için:

```bash
docker compose --profile prod ps
docker compose --profile prod logs -f api      # "Started ..." satırını bekleyin
docker compose --profile prod logs -f caddy    # hata var mı (OCSP stapling uyarısı normaldir)
```

Tarayıcıda `https://sinav.im` açılmalı; `https://www.sinav.im` ana alan adına yönlenir.

Caddy, Let's Encrypt kullanmaz; `Caddyfile`'daki `tls /certs/origin.pem /certs/origin.key` ile Origin sertifikasını
sunar. Gerçek ziyaretçi IP'sini Cloudflare'ın `CF-Connecting-IP` başlığından alır; bu başlığa yalnızca
Cloudflare IP aralıklarından gelen isteklerde güvenir (`trusted_proxies`). Cloudflare listeyi değiştirirse
(https://www.cloudflare.com/ips-v4, `/ips-v6`) `Caddyfile`'ı güncelleyin.

Sorun giderme:

| Belirti | Neden |
| --- | --- |
| `ERR_SSL_VERSION_OR_CIPHER_MISMATCH` | Cloudflare Universal SSL henüz aktif değil |
| Cloudflare 526 hatası | SSL modu Full (strict), ama Caddy Origin sertifikasını sunmuyor (`certs/` eksik) |
| Sonsuz yönlendirme | SSL modu "Flexible"; Full (strict) yapın |
| Tarayıcı "güvenli değil" diyor | Kayıt gri bulutta; turuncu buluta çevirin |

## 9. Veritabanı yedeği

Her gece 03:30'da sıkıştırılmış yedek alır, 14 günden eskileri siler:

`deploy` olarak:

```bash
sudo install -d -o deploy -g deploy -m 700 /opt/sinavim-backups
cat > /opt/sinavim-backups/backup.sh <<'EOF'
#!/usr/bin/env bash
set -euo pipefail
cd /opt/sinavim
f=/opt/sinavim-backups/sinavim-$(date +%F-%H%M).sql.gz
docker compose exec -T db pg_dump -U sinavim -d sinavim --clean --if-exists | gzip > "$f.tmp"
mv "$f.tmp" "$f"
find /opt/sinavim-backups -name 'sinavim-*.sql.gz' -mtime +14 -delete
echo "$(date '+%F %T') ok $f $(du -h "$f" | cut -f1)"
EOF
chmod 700 /opt/sinavim-backups/backup.sh
/opt/sinavim-backups/backup.sh   # bir kez elle deneyin
echo '30 3 * * * /opt/sinavim-backups/backup.sh >> /opt/sinavim-backups/backup.log 2>&1' | crontab -
crontab -l
```

Yedeğin sağlam olduğunu kontrol etmek için:

```bash
f=$(ls -t /opt/sinavim-backups/*.sql.gz | head -1)
gzip -t "$f" && gunzip -c "$f" | grep -c '^CREATE TABLE'
```

Çalışma geçmişi `/opt/sinavim-backups/backup.log` dosyasındadır.

Yedekler aynı sunucuda durduğu için sunucu kaybolursa yedekler de gider. Ek güvence için Hetzner panelinden
sunucu **Backups** seçeneğini açın ya da yedekleri ara sıra kendi bilgisayarınıza indirin:

```powershell
scp -i $HOME\.ssh\hetzner_sinavim "deploy@SUNUCU_IP:/opt/sinavim-backups/*.sql.gz" .
```

Geri yükleme:

```bash
gunzip -c /opt/sinavim-backups/DOSYA.sql.gz | docker compose exec -T db psql -U sinavim -d sinavim
```

## 10. Güncelleme (yeni sürüm yayınlama)

Kodu GitHub'a gönderdikten sonra sunucuda:

```bash
cd /opt/sinavim
git pull
docker compose --profile prod up -d --build
docker image prune -f
```

Veritabanı şeması Flyway ile, soru bankası `CurriculumSeeder` ile API açılışında otomatik güncellenir.

## Faydalı komutlar

| İş | Komut |
| --- | --- |
| Durum | `docker compose --profile prod ps` |
| Loglar | `docker compose --profile prod logs -f --tail=200 api` |
| Yeniden başlat | `docker compose --profile prod restart api` |
| Veritabanı konsolu | `docker compose exec db psql -U sinavim -d sinavim` |
| Bellek / disk | `free -h`, `df -h`, `docker stats --no-stream` |
