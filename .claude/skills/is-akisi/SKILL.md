---
name: is-akisi
description: sinav-im projesinde kullanıcının her yeni talebi (özellik, iyileştirme, hata düzeltme, içerik ekleme) için zorunlu iş akışı — issue taslağı, GitHub issue, dalda çözüm, PR ve merge, deploy; her adım arasında kullanıcı onayı. Kullanıcı yeni bir iş istediğinde, kod veya dosya değiştirmeden ÖNCE bu skill'i kullan.
---

# sinav-im iş akışı

Kullanıcı yeni bir talep girdiğinde iş aşağıdaki beş adımla yürür. Her adımın sonunda **dur ve açık onay bekle**;
onay gelmeden bir sonraki adıma geçme. Onay yalnızca kullanıcının sohbette yazdığı mesajdır ("onay", "tamam", "devam",
"issue aç", "pr" gibi). Bir adımın onayı sonraki adımları kapsamaz.

Repo: `sukrucakmak/sinav-im` (GitHub, `gh` CLI ile). Varsayılan dal `main`; canlı sunucu `main`'den yayın yapar.

Küçük sorular, açıklama istekleri ve salt okuma işleri bu akışa girmez; yalnızca repoda değişiklik gerektiren talepler girer.

## 1. Issue taslağı (henüz GitHub'a gönderme)

Önce gerekiyorsa ilgili kodu oku (değiştirmeden), sonra sohbete bir issue taslağı yaz:

- **Başlık** — kısa, Türkçe, ne yapılacağını söyler.
- **Sorun / ihtiyaç** — kullanıcının talebi, bugünkü durum ve neden yetersiz olduğu.
- **Önerilen çözüm** — yapılacak değişiklik, gerekiyorsa arayüz taslağı veya yaklaşım seçenekleri.
- **Kabul kriterleri** — işaretlenebilir madde listesi (`- [ ]`). Arayüze dokunan her issue'ya şu madde kendiliğinden
  eklenir: `- [ ] Web, tablet ve mobilde düzgün görünüyor ve kullanılabiliyor.`
- **Etkilenen alanlar** — API / web / soru bankası / veritabanı / deploy.
- **Etiket önerisi** — `enhancement`, `bug`, `content` vb.

Taslağın sonunda kullanıcıya issue olarak açıp açmayacağını sor. Düzeltme isterse taslağı güncelleyip tekrar sor.

## 2. GitHub issue (onaydan sonra)

```bash
gh issue create --repo sukrucakmak/sinav-im --title "<başlık>" --body-file - --label "<etiket>" <<'EOF'
<taslağın gövdesi>
EOF
```

Etiket repoda yoksa etiketsiz aç (etiket oluşturma). Issue numarasını ve bağlantısını ver, çözüme geçip geçmeyeceğini sor.

## 3. Dalda çözüm (onaydan sonra)

- Güncel `main`'den dal aç: `git switch main && git pull --ff-only && git switch -c <tür>/<issue-no>-<kısa-ad>`
  (tür: `feature`, `fix`, `content`, `chore`; ör. `feature/2-konu-araligi-secimi`).
- Değişikliği yap. Kapsam issue'daki kabul kriterleriyle sınırlı kalsın; kapsam dışı fikirleri ayrıca öner.
- Doğrula:
  - API değiştiyse `cd sinavim-api && ./mvnw test`
  - Web değiştiyse `cd sinavim-web && npx nuxt build`
  - Soru bankası değiştiyse soru biçimini denetle ve seeder'ın "0 atlandı" dediğini gör.
  - Arayüz değiştiyse yerel Docker'da (`docker compose up -d --build`) tarayıcıda masaüstü (1280 px), tablet
    (768 px dikey, 1024 px yatay) ve mobil (375 px) genişlikte bak; kontrol listesi aşağıdaki
    "Web, tablet ve mobil uyumluluk" bölümünde.
  - Denemek için açılan test hesaplarını sonra sil.
- Commit et (mesaj Türkçe, gövdede `Closes #<no>`), ama **push etme**. Neyin yapıldığını, nasıl doğrulandığını ve
  doğrulanamayanları özetleyip PR açıp merge edip etmeyeceğini sor. Arayüz değiştiyse özette hangi genişliklerde
  bakıldığını ve neyin doğrulanamadığını da yaz.

### Web, tablet ve mobil uyumluluk

Arayüz her zaman web, tablet ve mobil uyumlu olmalı. Bu her işte varsayılandır; issue'da ayrıca istenmesi gerekmez.
Arayüz değiştiyse değişen her ekranda kontrol et:

- Genişlikler: masaüstü 1280 px, tablet 768 px dikey ve 1024 px yatay, mobil 375 px.
- Taşma ya da yatay kaydırma yok; metinler kesilmeden okunuyor.
- Hiçbir bilgi yalnızca fareyle görülen ipucuna (`title`, hover) bağlı değil; dokunmatik ekranda da ulaşılabiliyor.
- Dokunma hedefleri (düğme, bağlantı, seçenek) yaklaşık 44 px.
- Ekran klavyeyle de kullanılabiliyor: odak görünür, sıra mantıklı.

## 4. PR ve merge (onaydan sonra)

```bash
git push -u origin <dal>
gh pr create --base main --head <dal> --title "<başlık>" --body-file - <<'EOF'
## Özet
...
## Doğrulama
...
Closes #<no>
EOF
gh pr merge <pr-no> --merge --delete-branch
git switch main && git pull --ff-only
```

CI kontrolü varsa ve başarısızsa merge etme; durumu bildir. PR ve merge sonucunu bildir, deploy edip etmeyeceğini sor.

## 5. Deploy (onaydan sonra)

Ayrıntılar repodaki `DEPLOY.md` (bölüm 10) içinde; sunucu adresi ve SSH anahtarı bu makinedeki proje hafızasında.
Sunucuda, `/opt/sinavim` içinde:

1. Önce yedek: `/opt/sinavim-backups/backup.sh`
2. `git status --short` temiz değilse dur ve kullanıcıya sor (sunucuda elle yapılmış değişiklik olabilir).
3. `git pull --ff-only`
4. `docker compose --profile prod up -d --build`, ardından `docker image prune -f`
5. Doğrula: API loglarında hata yok (`docker compose logs api`), Flyway/seeder satırları beklendiği gibi,
   `https://sinav.im/` 200 dönüyor ve değişiklik canlıda görünüyor.

`.env` dosyasına yalnızca işin gerektirdiği satırı ekle, gizli değerleri sohbete yazma.
Sonunda yedek dosyasının adını, yayınlanan commit'i ve canlıda neyin doğrulandığını (ve doğrulanmadığını) bildir.
