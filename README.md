# sinav.im

İlkokul öğrencileri için MEB müfredatına uygun, süreli online deneme sınavı platformu.
İlk hedef: **3. ve 4. sınıflar** (şu an 3. sınıf matematik içeriği hazır, 4. sınıf "yakında").

- Kullanıcı adı + e-posta + şifre ile üyelik, **Google ile giriş**
- Öğrenci gördüğü **konu aralığını** (hangi öğrenme çıktısından hangisine kadar) seçer
- **10 ya da 20 soruluk** sınav; soru başına 90 sn (10 soru = 15 dk, 20 soru = 30 dk)
- Sınav sırasında üstte **kalan süre** ve **o soruya harcanan süre**; soru haritasında her sorunun süresi
- Süre dolunca sınav sunucuda otomatik biter; sonuçta doğru/yanlış/boş, puan, çözümler ve soru başına süre

## Yapı

| Klasör | İçerik |
| --- | --- |
| `sinavim-api/` | Java 25, Spring Boot 4.2 (Web MVC, Security + OAuth2 Resource Server/JWT, Data JPA, Flyway), PostgreSQL |
| `sinavim-web/` | Nuxt 4.7, Vue 3.5, Nuxt UI 4 (Tailwind CSS 4) |
| `docker-compose.yml` | PostgreSQL 19 + API + Web (+ `prod` profilinde Caddy ile sinav.im için HTTPS, Cloudflare proxy arkasında) |

### Soru bankası

`sinavim-api/src/main/resources/curriculum/grade3-math/`

- `curriculum.json` — [MEB 3. sınıf matematik öğretim programı](https://tymm.meb.gov.tr/ogretim-programlari/ilkokul-matematik-dersi/4)ndaki 6 tema ve 33 öğrenme çıktısı
- `questions/<KOD>.json` — her öğrenme çıktısı için 12 soru (toplam 396). Biçim:

```json
{
  "id": "MAT.3.1.1-01",
  "text": "Soru metni",
  "svg": "<svg ...>...</svg>",
  "options": ["...", "...", "...", "..."],
  "answer": 2,
  "explanation": "Çözüm",
  "difficulty": 1
}
```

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
| POST | `/api/exams` | `{fromTopicId, toTopicId, questionCount: 10\|20}` |
| GET | `/api/exams` | Sınav geçmişi |
| GET | `/api/exams/{id}` | Sınav (bitmeden doğru cevaplar gönderilmez) |
| PUT | `/api/exams/{id}/answers` | `{position, selectedIndex\|null, timeSpentDeltaMs}` |
| POST | `/api/exams/{id}/time` | `{position, timeSpentDeltaMs}` — soru değiştirirken süre kaydı |
| POST | `/api/exams/{id}/finish` | Sınavı bitir, sonucu döner |

## Ortam değişkenleri

| Değişken | Varsayılan | Açıklama |
| --- | --- | --- |
| `POSTGRES_PASSWORD` | `sinavim` | Veritabanı şifresi |
| `JWT_SECRET` | geliştirme değeri | En az 32 karakter; **üretimde mutlaka değiştirin** |
| `JWT_TTL` | `P7D` | Oturum süresi |
| `GOOGLE_CLIENT_ID` | boş | Google ile giriş |
| `EXAM_SECONDS_PER_QUESTION` | `90` | Soru başına süre |
