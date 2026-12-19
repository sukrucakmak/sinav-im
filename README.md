# sinav.im

İlkokul öğrencileri için MEB müfredatına uygun, süreli online deneme sınavı platformu.
İlk hedef: **3. ve 4. sınıflar** (3. ve 4. sınıf matematik; 3. sınıf Türkçe, fen bilimleri, hayat bilgisi ve İngilizce içeriği hazır).

- Kullanıcı adı + e-posta + şifre ile üyelik, **Google ile giriş**
- Öğrenci gördüğü **konu aralığını** (hangi öğrenme çıktısından hangisine kadar) seçer
- **10 ya da 20 soruluk** sınav; soru başına 90 sn (10 soru = 15 dk, 20 soru = 30 dk)
- **Karışık sınav:** en az iki dersten 10, 20 ya da 30 soru. Her ders için tüm konular ya da bir konu aralığı seçilir. Sorular ders ağırlığına göre dağıtılır (`curriculum.json` içindeki `weight`: Türkçe ve Matematik 3, diğerleri 2); ağırlığı yüksek ders her zaman daha çok soru alır, tam bölünmeyen sorular eşit ağırlıktaki dersler arasında dönüşümlü dağılır. Sonuçta ders bazlı döküm gösterilir.
- Sınav sırasında üstte **kalan süre** ve **o soruya harcanan süre**; soru haritasında her sorunun süresi
- Süre dolunca sınav sunucuda otomatik biter; sonuçta doğru/yanlış/boş, puan, çözümler ve soru başına süre

## Yapı

| Klasör | İçerik |
| --- | --- |
| `sinavim-api/` | Java 25, Spring Boot 4.2 (Web MVC, Security + OAuth2 Resource Server/JWT, Data JPA, Flyway), PostgreSQL |
| `sinavim-web/` | Nuxt 4.7, Vue 3.5, Nuxt UI 4 (Tailwind CSS 4) |
| `docker-compose.yml` | PostgreSQL 19 + API + Web (+ `prod` profilinde Caddy ile sinav.im için HTTPS, Cloudflare proxy arkasında) |

### Soru bankası

`sinavim-api/src/main/resources/curriculum/<sınıf>-<ders>/` (ders kodları: `TURKCE`, `MATEMATIK`, `FEN_BILIMLERI`, `HAYAT_BILGISI`, `INGILIZCE`; yeni ders klasörü eklendiğinde yeni sınav sayfasında kendiliğinden açılır)

| Klasör | Program | Tema | Öğrenme çıktısı | Soru |
| --- | --- | --- | --- | --- |
| `grade3-math` | [MEB 3. sınıf matematik](https://tymm.meb.gov.tr/ogretim-programlari/ilkokul-matematik-dersi/4) | 6 | 33 | 396 |
| `grade4-math` | [MEB 4. sınıf matematik](https://tymm.meb.gov.tr/ogretim-programlari/ilkokul-matematik-dersi/5) | 7 | 34 | 408 |
| `grade3-science` | [MEB 3. sınıf fen bilimleri](https://tymm.meb.gov.tr/ogretim-programlari/fen-bilimleri-dersi/4) | 8 | 20 | 240 |
| `grade3-life` | [MEB 3. sınıf hayat bilgisi](https://tymm.meb.gov.tr/ogretim-programlari/hayat-bilgisi-dersi/4) | 6 | 20 | 240 |
| `grade3-turkish` | [MEB 3. sınıf Türkçe](https://tymm.meb.gov.tr/ogretim-programlari/ilkokul-turkce-dersi/4) | 8 | 24 konu* | 288 |
| `grade3-english` | [MEB 3. sınıf İngilizce](https://tymm.meb.gov.tr/ogretim-programlari/ingilizce-dersi-temel-egitim/4) | 6 | 18** | 216 |

\* Türkçede öğrenme çıktıları her temada tekrar ettiği için her tema sınavla ölçülebilen üç konuya ayrıldı: okuduğunu anlama, söz varlığı, yazım ve noktalama (`T.3.<tema>.<konu>`). Konuşma, dinleme süreci ve serbest yazma çıktıları çoktan seçmeli sınavla ölçülemediği için kapsam dışı; ayrıntı `curriculum.json` içindeki `note` alanında.

\*\* İngilizcede her ünitenin 23 çıktısından sınavla ölçülebilen üçü konu olarak alındı: kelimeler (V1), dil kalıpları ve günlük ifadeler (G1), okuma (R3). Dinleme, telaffuz, konuşma ve yazma çıktıları kapsam dışı.

- `curriculum.json` — temalar ve öğrenme çıktıları
- `questions/<KOD>.json` — her öğrenme çıktısı için 12 soru. Biçim:

```json
{
  "id": "MAT.3.1.1-01",
  "passage": "Okuma metni (isteğe bağlı; soru ve şıkların üstünde ayrı kutuda gösterilir)",
  "text": "Soru metni",
  "svg": "<svg ...>...</svg>",
  "options": ["...", "...", "...", "..."],
  "answer": 2,
  "explanation": "Çözüm",
  "difficulty": 1
}
```

Soru yazım kuralları (sayı yazımı, ek uyumu, görseller, kapsam notları): [docs/soru-yazim-kurallari.md](docs/soru-yazim-kurallari.md).
Biçim denetimi: `node tools/check-questions.js` (tüm klasörler) ya da `node tools/check-questions.js MAT.4.1.1`.

API her açılışta bu dosyaları veritabanına senkronize eder (`CurriculumSeeder`): yeni sorular eklenir, değişenler güncellenir, dosyadan silinenler pasife alınır. Yeni sınıf/ders için `curriculum/<klasör>/` altına aynı yapıda dosya eklemek yeterlidir.

## Çalıştırma (Docker)

```bash
cp .env.example .env   # şifreleri ve JWT_SECRET'ı değiştirin
docker compose up -d --build
```

- Web: http://localhost:3000
- API: http://localhost:8080 (yalnızca localhost'a açık; web, `/api/**` isteklerini kendi üzerinden API'ye aktarır)

### Yayın (sinav.im)

DNS'te `sinav.im` ve `www.sinav.im` A kayıtlarını sunucuya yönlendirip:

```bash
docker compose --profile prod up -d --build
```

Site Cloudflare proxy arkasında çalışır; Caddy, `certs/` altındaki Cloudflare Origin sertifikasını sunar. Boş bir sunucudan adım adım kurulum için: [DEPLOY.md](DEPLOY.md).

## Google ile giriş

1. Google Cloud Console → APIs & Services → Credentials → **OAuth client ID** (Web application)
2. Authorized JavaScript origins: `https://sinav.im`, `http://localhost:3000`
3. Client ID'yi `.env` içinde `GOOGLE_CLIENT_ID` olarak verin. Boşsa Google butonu görünmez.

Akış: tarayıcıda Google Identity Services bir ID token üretir → `POST /api/auth/google` → API token'ı Google'ın anahtarlarıyla doğrular (issuer + audience) → kendi JWT'sini döner. Aynı e-postayla şifreli hesap varsa Google hesabı ona bağlanır.

## Yönetim paneli

`/admin` adresinde; yalnızca **ADMIN** rolündeki hesaplar görebilir.

- **Genel bakış:** toplam/yeni/aktif üye, sınav sayıları, ortalama puan, son 30 günün günlük üye ve sınav grafikleri, puan dağılımı, konulara göre başarı, son katılanlar ve en çok sınava girenler
- **Üyeler:** arama, sıralama (üyelik, son giriş, sınav sayısı, ortalama puan …), sayfalama; üye detayında giriş türü, tarihler, puan gelişimi, konu bazlı başarı ve tüm sınavları
- **Sınavlar:** tüm sınavlar (tamamlanan / devam eden), her sınavın soru soru cevapları ve süreleri

Yönetici yapmak için kullanıcı adını ya da e-postayı `.env` içinde `ADMIN_USERS` olarak verin (virgülle birden fazla) ve `docker compose up -d` ile API'yi yeniden başlatın. Hesap zaten varsa açılışta, yoksa kayıt/giriş anında yönetici olur. Yetki her istekte veritabanından kontrol edilir; rolü geri almak için `UPDATE app_user SET role = 'USER' WHERE username = '...';`.

Süresi dolup yarım kalan sınavlar API tarafından dakikada bir otomatik bitirilir; istatistikler bu sayede tutarlı kalır.

## Docker'sız geliştirme

```bash
# API: gömülü PostgreSQL ile (veriler target/dev-pg altında kalır)
cd sinavim-api && ./mvnw spring-boot:test-run

# Web
cd sinavim-web && npm install && npm run dev   # http://localhost:3000
```

Testler (gömülü PostgreSQL ile uçtan uca akış): `cd sinavim-api && ./mvnw test`

## API özeti

| Metot | Yol | Açıklama |
| --- | --- | --- |
| GET | `/api/auth/config` | Google girişi açık mı, client id |
| POST | `/api/auth/register` | `{username, email, password}` → `{token, user}` |
| POST | `/api/auth/login` | `{login, password}` (kullanıcı adı ya da e-posta) |
| POST | `/api/auth/google` | `{credential}` (Google ID token) |
| GET | `/api/auth/me` | Oturumdaki kullanıcı |
| GET | `/api/curriculum?grade=3&subject=MATEMATIK` | Temalar, konular, soru sayıları |
| POST | `/api/exams` | Tek ders: `{fromTopicId, toTopicId, questionCount: 10\|20}`; karışık: `{grade, questionCount: 10\|20\|30, parts: [{subject, fromTopicId?, toTopicId?}]}` |
| GET | `/api/exams/distribution?grade=&subjects=A,B&questionCount=` | Karışık sınavın derslere dağılımı (önizleme; `min`–`max` farklıysa ders dönüşümlü) |
| GET | `/api/exams` | Sınav geçmişi |
| GET | `/api/exams/{id}` | Sınav (bitmeden doğru cevaplar gönderilmez) |
| PUT | `/api/exams/{id}/answers` | `{position, selectedIndex\|null, timeSpentDeltaMs}` |
| POST | `/api/exams/{id}/time` | `{position, timeSpentDeltaMs}` — soru değiştirirken süre kaydı |
| POST | `/api/exams/{id}/finish` | Sınavı bitir, sonucu döner |
| GET | `/api/admin/overview` | Yönetim: özet istatistikler (ADMIN) |
| GET | `/api/admin/users?q&sort&dir&page&size` | Yönetim: üye listesi |
| GET | `/api/admin/users/{id}` | Yönetim: üye detayı, sınavları, konu başarısı |
| GET | `/api/admin/exams?q&status&page&size` | Yönetim: tüm sınavlar |
| GET | `/api/admin/exams/{id}` | Yönetim: sınav detayı (cevaplar dahil) |

## Ortam değişkenleri

| Değişken | Varsayılan | Açıklama |
| --- | --- | --- |
| `POSTGRES_PASSWORD` | `sinavim` | Veritabanı şifresi |
| `JWT_SECRET` | geliştirme değeri | En az 32 karakter; **üretimde mutlaka değiştirin** |
| `JWT_TTL` | `P7D` | Oturum süresi |
| `GOOGLE_CLIENT_ID` | boş | Google ile giriş |
| `ADMIN_USERS` | boş | Yönetici yapılacak kullanıcı adları / e-postalar (virgülle) |
| `EXAM_SECONDS_PER_QUESTION` | `90` | Soru başına süre |
