# Soru yazım kuralları

Soru bankası `sinavim-api/src/main/resources/curriculum/<klasör>/` altında durur. Yeni soru yazarken ya da var olanı
değiştirirken bu kurallara uy, bitirince denetim betiğini çalıştır:

```bash
node tools/check-questions.js                 # tüm klasörler
node tools/check-questions.js grade4-math     # bir klasör
node tools/check-questions.js MAT.4.1.1       # belirli konular
```

Betik hata verirse çıkış kodu 1 olur. "uyarı" satırları işi durdurmaz ama düzeltilmesi iyi olur.

## Dosya biçimi

- `curriculum.json`: temalar ve konular (öğrenme çıktıları); konu kodları ve başlıklar buradadır.
- `questions/<KOD>.json`: her konu için **tam 12 soruluk** bir JSON dizisi.

```json
{
  "id": "MAT.4.1.6-01",
  "passage": "Okuma metni",
  "text": "Soru metni",
  "svg": "<svg ...>...</svg>",
  "options": ["...", "...", "...", "..."],
  "answer": 0,
  "explanation": "Çözüm",
  "difficulty": 1
}
```

- `id`: `<KOD>-01` … `<KOD>-12`.
- `svg` isteğe bağlıdır; görsel yoksa alanı hiç yazma.
- `passage` (okuma metni) isteğe bağlıdır: düz metin, HTML yok, 40–140 sözcük; satır sonu `\n`. Soru ve şıkların
  üstünde ayrı kutuda gösterilir. Aynı metne bağlı sorularda metin birebir aynı yazılır; sınavda bu sorular arka
  arkaya gelir.
- Tam 4 seçenek; hepsi farklı ve dolu. `answer` doğru seçeneğin 0 tabanlı sırası.
- Doğru cevabın yeri dengeli dağılsın: 12 soruda her şık 2–4 kez doğru olsun.
- `difficulty`: 1 kolay, 2 orta, 3 zor; yaklaşık 4 kolay, 5 orta, 3 zor.
- `explanation`: çözümü adım adım gösteren, çocuğa hitap eden 1–2 cümle.
- Dosya UTF-8 ve geçerli JSON olmalı.

## Sayı yazımı

- **4 ve daha fazla basamaklı sayılar noktayla bölüklere ayrılır:** `3.000`, `10.000`, `245.380`, `1.000.000`.
  Boşluk (`3 000`) ya da ayırıcısız yazım (`3000`) kullanma. Bu kural soru metni, seçenekler, çözüm ve görseldeki
  yazılar için geçerlidir.
- 1–3 basamaklı sayılarda ayırıcı yok: `250`, `999`.
- **Yıllar noktasız yazılır:** `29 Ekim 1923`, `1923 yılında`. Denetleyici yalnızca ay adından sonra ya da "yıl"
  kelimesiyle birlikte gelen yılları tanır; yılı bu iki biçimden biriyle yaz (`1923'te` değil, `1923 yılında`).
- Saatler `14.30`, `3.00` biçiminde yazılır (noktadan sonra iki rakam olduğu için bölükle karışmaz).
- Kesirler `3/4`, tam sayılı kesirler `2 1/3` biçiminde yazılır.
- Basamak tabloları ve abaküslerde rakamlar tek tek yazılır; bunlar bölük kuralının dışındadır.
- **Ek uyumu:** sayıdan sonraki ek kesme işaretiyle gelir ve sayının okunuşundaki son kelimeye uyar:
  `1.000'e` (bin), `10.000'den` (on bin), `60'ı` (altmış), `40'ı` (kırk).
  Kesir "sekizde üç" diye okunduğu için son kelime **pay** (üstteki sayı) olur, ek ona göre gelir:
  3/8 → `3/8'ü` (üç); 1/6 → `1/6'i` (bir; `1/6'sı` değil); 1/3 → `1/3'i` (`1/3'ü` değil); 2/5 → `2/5'si` (iki);
  7/10 → `7/10'si` (yedi; `7/10'u` değil); 5/14 → `5/14'i` (beş); 1/5 → `1/5'dir` (bir; `1/5'tir` değil);
  3/4 → `3/4'ü` (üç).

## Alt alta işlemler

Toplama, çıkarma ve çarpmayı alt alta göstermek için soru metninde her sayıyı ayrı satıra, işlem işaretini (`+`, `−`,
`×`) ikinci sayının başına yaz; çizgi için en az üç tire kullan. Sonuç satırı isteğe bağlıdır; eksik rakam için `■`
kullanılabilir:

```text
Aşağıdaki toplama işleminde ■ yerine hangi rakam gelmelidir?
  4■7
+ 285
-----
  762
```

- Satır başındaki boşluklar önemsizdir; arayüz basamakları kendisi sağa yaslar, işareti ayrı sütuna koyar ve tireler
  yerine gerçek bir çizgi çizer.
- Bir blokta tek çizgi olur; çizginin üstünde en az iki sayı ve en az bir işlem işareti bulunur. Denetim betiği bu
  biçime uymayan blokları hata olarak bildirir.
- İşlem satırlarına sayı dışında yazı ekleme (ör. `+ 285 TL` olmaz); açıklamayı soru cümlesinde yap.

## İçerik

- Doğal, dil bilgisi doğru Türkçe; 8–10 yaş çocuğa uygun. Türkçe isimler (Elif, Can, Zeynep, Mert, Ayşe, Ali, Deniz,
  Efe …), TL ve günlük yaşam bağlamı.
- Her sorunun tek ve kesin doğru cevabı olur; soru metni seçeneklere bakmadan anlaşılır olmalı.
- Çeldiriciler akla yatkın olsun (tipik öğrenci hataları); saçma seçenek, "Hepsi" ya da "Hiçbiri" kullanma.
- Konunun ve MEB programının sınırları içinde kal (programın kapsam notları). Aynı soru kalıbını bir konuda
  ikiden fazla tekrarlama.
- Soru metni görselin "aşağıda" ya da "şekilde" olduğunu söyleyebilir; görsel olmadan çözülemiyorsa `svg` zorunludur.

## Görseller (SVG)

- `<svg xmlns="http://www.w3.org/2000/svg" viewBox="..." width=".." height="..">` ile başlar; genişlik en fazla
  ~360 px.
- Yalnızca temel öğeler: `rect`, `circle`, `line`, `polyline`, `polygon`, `path`, `text`. `script`, `foreignObject`,
  dış kaynak ve olay öznitelikleri yasak.
- Açık renkli dolgular (`#f4a261`, `#a9dfbf`, `#aed6f1`, `#f9e79f`, `#f5b7b1`), kenarlar `#333333`, yazılar
  `font-family="sans-serif"`.
- Görsel soruyla birebir tutarlı olmalı (parça sayısı, boyalı parça, kare sayısı, etiketler); koordinatları hesapla,
  hiçbir öğe kenardan taşmasın.
- Bilgi yalnızca renkle verilmesin; renk körlüğü olan öğrenci de soruyu çözebilmeli.

## Doğrulama (bitirmeden önce zorunlu)

1. Her sorunun cevabını yeniden çöz; aritmetik içeren soruları hesaplayarak kontrol et
   (ör. `node -e "console.log(4785 + 3926)"`), kesir ve birim dönüşümlerini de.
2. `node tools/check-questions.js <KOD> ...` tüm satırlarda OK verene kadar düzelt.
3. Görsellerin soruyla tutarlı olduğunu tek tek gözden geçir; mümkünse tarayıcıda bak.
4. API'yi başlatınca seeder satırında "0 atlandı" görmelisin.

## 4. sınıf matematik kapsam notları (MEB 2026 programı)

- 4.1.1–4.1.3: en fazla 6 basamaklı sayılar (1.000.000'a kadar karşılaştırma); okunuş ve yazılış, basamak, bölük
  (birler bölüğü, binler bölüğü), basamak değeri, sayı değeri; sıralama (<, >); yuvarlama yalnızca en fazla dört
  basamaklı sayılarda en yakın onluk, yüzlük ya da binliğe.
- 4.1.4: 10.000 içinde onar, yüzer, biner ileri ve geri sayma; hedef sayıya ulaşma.
- 4.1.5: artan ve azalan sayı örüntüleri, şekil örüntüleri; kural, sonraki ya da eksik terim, tekrar eden öge.
- 4.1.6: basit, bileşik ve tam sayılı kesirler; modelle gösterim; bileşik kesir ↔ tam sayılı kesir (modelle).
- 4.1.7: denk kesirler (modelle; ör. 1/2 = 2/4 = 4/8). Paydalar en çok 20.
- 4.1.8: birim kesirleri karşılaştırma (payda en çok 20).
- 4.1.9: paydaları eşit kesirleri karşılaştırma ve sıralama (payda en çok 20).
- 4.1.10: bir çokluğun basit kesir kadarı (ör. 24'ün 3/4'ü) ve basit kesir kadarı verilen çokluğun tamamı
  (ör. 2/5'i 30 olan sayı). Çokluk en çok üç basamaklı. "sayı × kesir" gösterimi kullanma; eş parçalara bölerek anlat.
- 4.1.11–4.1.12: yalnızca paydaları eşit kesirlerle toplama, çıkarma ve günlük yaşam problemleri (payda en çok 20).
  Sonuç bileşik kesir olabilir.
- 4.1.13: uzunluk (mm, cm, m, km) ve kütle (g, kg, ton) birimlerinin kendi içinde dönüşümü
  (1 cm = 10 mm, 1 m = 100 cm, 1 km = 1.000 m, 1 kg = 1.000 g, 1 ton = 1.000 kg). "Her basamakta 10 kat" kuralından
  bahsetme.
- 4.2.1: zihinden toplama ve çıkarma (uygun parçalara ayırma, onluğa ve yüzlüğe tamamlama).
- 4.2.2: en çok dört basamaklı sayılarla toplama (toplam 10.000'i geçmez) ve çıkarma (eksilen en çok 10.000);
  eldeli ve onluk bozmalı; bilinmeyen toplanan ya da eksilen.
- 4.2.3: çarpma ve bölmenin sonucunu yuvarlayarak tahmin etme: üç basamaklı × en çok iki basamaklı; en çok dört
  basamaklı ÷ bir basamaklı.
- 4.2.4: en çok üç basamaklı sayıları 10, 100, 1.000 ve bunların en çok 9 katı (20, 300, 5.000 …) ile zihinden
  çarpma; son üç basamağı sıfır olan en çok 5 basamaklı sayıları 10, 100, 1.000'e bölme; 5, 25, 50 ile çarpma gibi
  kısa yollar.
- 4.2.5: çarpma (üç basamaklı × en çok iki basamaklı) ve bölme (1.000'e kadar sayılar, bir ya da iki basamaklı bölen;
  kalanlı ve kalansız), çarpma-bölme ilişkisi, sağlama (bölen × bölüm + kalan = bölünen).
- 4.2.6: dört işlemli adım adım yönergeler (ör. "Bir sayıyı 3 ile çarp, 15 ekle, 4'e böl"); yönergenin sonucu,
  yönerge ↔ işlem eşleştirme. Parantezli işlem kullanma.
- 4.2.7: dört işlem gerektiren bir, iki ya da üç adımlı günlük yaşam problemleri; 10.000'e kadar sayılar.
- 4.2.8: verilen bilgilerle problem kurma ve yorumlama; gereken işlemi belirleme; litre ve mililitre
  (1 L = 1.000 mL).
- 4.2.9: eşittir işaretinin "denge" anlamı (ör. 6 × 4 = 30 − ?), eşitliği sağlayan bilinmeyen; harf yerine boş kutu
  ya da ? kullan.
- 4.3.1: küp, kare prizma, dikdörtgen prizma, üçgen prizma ve silindirin temel açınımları; yüz sayıları ve şekilleri;
  açınımdan cismi tanıma. Küre açınımı yok.
- 4.3.2: üçgen, kare, dikdörtgenin kenar ve köşe sayıları; kenarlarına göre üçgenler (eşkenar, ikizkenar,
  çeşitkenar); her kare bir dikdörtgendir.
- 4.3.3: üçgen, kare ve dikdörtgenin çevre uzunluğu (cm, m, kareli kâğıt); eksik kenarı bulma.
- 4.3.4: standart olmayan birimlerle alan tahmini ve ölçme (birim kare, birim üçgen …); kareli zeminde boyalı alan,
  yarım kareleri birleştirme. cm² ve m² yok.
- 4.3.5: açı = dönme miktarı; çeyrek (dik açı), yarım ve tam dönüş. Derece kullanma.
- 4.3.6: standart olmayan birimlerle açı ölçme; farklı birimlerle farklı sonuç → standart birim gerekliliği.
  Açı ölçer ve derece yok.
- 4.3.7: dik açıyı referans alarak dar ve geniş açı; şekillerdeki açıları sınıflama; akrep ile yelkovan arasındaki
  açının türü. Derece kullanma.
- 4.3.8: doğruya göre (yansıma) simetri; simetri doğrusu olan ve olmayan şekil ve harfler; simetri doğrusu sayısı.
  Simetriği çizdirilen sorularda yalnızca yatay ya da dikey doğru.
- 4.3.9: kareli kâğıtta dikey ya da yatay doğruya göre simetrik şekil oluşturma; eksik yarıyı tamamlama. Eğik doğru yok.
- 4.3.10: kareli zeminde yön ve adım kodlarıyla şekil çizme; kodun çizdiği şekli belirleme, hatalı kodu bulma.
- 4.4.1: olasılık sözel ifadelerle: "imkânsız", "olabilir", "kesin". Kesir, yüzde ve oran kullanma.
- 4.4.2: en çok iki veri grubu; çetele, sıklık tablosu, nesne ve şekil grafiği, nokta grafiği okuma ve yorumlama.

## 3. sınıf fen bilimleri kapsam notları (MEB 2026 programı)

Klasör `grade3-science`, ders kodu `FEN_BILIMLERI`, konu kodları `FB.3.<tema>.<çıktı>`.

- **Canlılar:** yalnızca dört grup: mikroskopla görülebilen canlılar, mantarlar, bitkiler, hayvanlar.
  Âlem, cins, tür terimleri yok; grupların alt çeşitlerine (omurgalı/omurgasız, çiçekli/çiçeksiz, mantar türleri) girilmez.
  Mantar bitki değildir; ekmek küfü mantardır.
- **Canlı çeşitliliği:** bir yaşam alanındaki *farklı* canlı sayısıdır. Aynı canlının çok sayıda olması çeşitliliği
  artırmaz; taş, su gibi cansız varlıklar sayılmaz.
- **Yer bilimi:** kayaç türlerine (magmatik, tortul, başkalaşım), mineral sınıflandırmasına ve fosil çeşitlerine girilmez.
  Mermer bir kayaçtır, maden değildir.
- **Madde:** katı, sıvı, gaz; maddenin tanecikli yapısına girilmez.
- **Karışımları ayırma:** yalnızca eleme, süzme, dinlendirme, yüzdürme ve mıknatısla ayırma. Suda çözünmüş
  maddeler (tuzlu su, şekerli su) kullanılmaz. Alüminyum mıknatısa çekilmez; demir ve çelik çekilir.
- **Kuvvet ve hareket:** kuvvet itme veya çekmedir; hız formülü, birimler, newton ve dinamometre yok.
- **Elektrik:** elektrik devresi, akım, gerilim ve devre sembolleri yok (sonraki sınıfların konusu).
- **Bitkiler:** bitkinin su, ışık, hava ve uygun sıcaklığa ihtiyacı vardır; "toprak bitkinin besinidir" denmez,
  fotosentez ve besin zinciri terimleri kullanılmaz.
- **Süreç becerileri** (sorgulama, çıkarım, genelleme, deney): ezber tanım yerine çocuk adlı kısa senaryolarla sorulur
  ("Ece … gözlemledi. Buna göre hangisi söylenebilir?").

## 3. sınıf hayat bilgisi kapsam notları (MEB 2026 programı)

Klasör `grade3-life`, ders kodu `HAYAT_BILGISI`, konu kodları `HB.3.<alan>.<çıktı>`.

- **Tek doğru cevap:** değer ve davranış kazanımları günlük yaşamdan senaryolara çevrilir; doğru şık açıkça doğru,
  diğerleri açıkça yanlış ya da belirtilen bir nedenle uygunsuz olur. Zevk veya görüş soran soru yazılmaz.
- **Süreç becerileri** (karar verme, plan yapma/uygulama/değerlendirme, kaynaklardan bilgi toplama ve kaynağın
  uygunluğu, sınıflandırma) senaryoyla sorulur: "Elif plan yaparken önce ne yapmalıdır?", "Hangisi güvenilir bir
  kaynaktır?", "Bu davranış afet öncesine mi, anına mı, sonrasına mı aittir?".
- **Hassas konular** (Atatürk, cumhuriyet, TBMM, seçim, millî birlik, şehit ve gaziler, afetler, trafik, kişisel
  güvenlik): yalnızca ders kitabı düzeyinde yerleşik bilgiler; bugünün siyaseti, yaşayan siyasetçi ve parti adı yok.
  Emin olunmayan tarih ya da bilgi kullanılmaz.
- **Kişisel güvenlik:** korkutmadan, yapılması gerekene odaklanır (hayır demek, uzaklaşmak, yardım istemek, güvenilen bir
  yetişkine haber vermek, kişisel bilgileri internette paylaşmamak).
- **Kroki:** kuzey yukarıdadır ve "K" okuyla gösterilir; doğu sağ, batı sol. Ana yönler ve ara yönler (KD, KB, GD,
  GB) sorulur; her cevap çizimdeki konumlarla denetlenir.
- **Sanatçılar:** programdakiler: Muzaffer Sarısözen, Afife Jale, Neşet Ertaş, Barış Manço, Vincent van Gogh,
  Leonardo da Vinci.

## 3. sınıf Türkçe kapsam notları (MEB 2026 programı)

- **Konu düzeni:** çıktılar her temada tekrar ettiği için her tema üç konuya ayrılır: `T.3.<tema>.1` okuduğunu
  anlama, `.2` söz varlığı, `.3` yazım ve noktalama. Alt maddeler temaya göre seçilir (ör. kısaltmalara gelen
  ekler 2. tema, benzetme 5. tema, gerçek-mecaz anlam, deyim ve atasözü 6. tema, pekiştirmeli sözcükler 8. tema;
  büyük harf kuralları 1. ve 3. tema).
- **Kapsam dışı:** konuşma çıktıları, dinleme ve okuma süreçlerini yöneten ve değerlendiren çıktılar, serbest yazma;
  sesli ya da yazılı üretim gerektirdikleri için çoktan seçmeli soruya çevrilmez.
- **Okuma metinleri:** okuduğunu anlama konularında 4 metin × 3 soru; her metin 60–120 sözcük, ilk satırı başlık.
  Metinler özgündür; ders kitabından ya da yayımlanmış eserlerden alıntı ve uyarlama yapılmaz. Tür çeşitlenir:
  hikâye, fabl, bilgilendirici metin, mektup, günlük, kısa şiir, diyalog. Bir metnin üç sorusu farklı şeyleri
  ölçer ve yalnızca metinden cevaplanabilir.
- **Tek doğru cevap:** ana fikir ve konu sorularında çeldiriciler açıkça yanlıştır (konu dışı, ayrıntı ya da metinle
  çelişen); "kısmen doğru" şık olmaz.
- **Yazım:** her kök, şık, çözüm ve metin TDK Yazım Kılavuzu'na uyar. Yazım sorularında yanlış şıklar tek ve açık bir
  hatayla yanlıştır; "hangisinde yanlışlık vardır?" sorularında yalnızca bir şıkta hata bulunur.
- **Terimler:** 3. sınıf düzeyi (eş anlamlı, zıt anlamlı, gerçek ve mecaz anlam, benzetme, deyim, atasözü, özel ad,
  kısaltma, pekiştirme); dil bilgisi terimlerine girilmez.
- **Deyim ve atasözü:** yalnızca sık karşılaşılanlar.
- **Hassas konular:** Atatürk, Millî Mücadele, İstiklâl Marşı ve millî bayramlarda yalnızca yerleşik bilgiler;
  gerçek kişilere söz uydurulmaz.

## 3. sınıf İngilizce kapsam notları (MEB 2026 programı)

- **Konu düzeni:** her ünitede sınavla ölçülebilen üç MEB çıktısı konu olur: `ENG.3.N.V1` kelimeler, `ENG.3.N.G1` dil
  kalıpları ve günlük ifadeler, `ENG.3.N.R3` okuma. Dinleme, telaffuz, konuşma ve yazma kapsam dışı.
- **Dil:** yönerge ve çözüm Türkçe; içerik, şıklar ve okuma metinleri İngiliz İngilizcesiyle (colour, Maths, mum, jumper).
- **Sınırlar:** yalnızca ünitenin hedef kelime ve kalıpları; dil bilgisi terimi, kural açıklaması ve telaffuz sembolü yok.
  1. ve 2. ünitede there is/are ve have got yalnızca sayılabilir isimler ve sayılarla; 2. ünitede sayılar 20–50.
  Saat yalnızca sözcükle ("It's five o'clock."). Some/any açıklamasız kullanılır.
- **Kalıp soruları:** çeldiriciler anlamca ya da duruma göre açıkça yanlış olur; ince dil bilgisi tuzağı kurulmaz.
- **Okuma:** 4 özgün metin × 3 soru; metin 40–80 sözcük, ilk satırı İngilizce başlık; diyalog, not, davetiye, afiş, menü.
- **Görseller:** kelime sorularında nesne açıkça tanınır; cevap kelimesi görselde yazmaz; hiçbir soru yalnızca renge dayanmaz.
- **Kişiler:** "fat", "ugly" gibi sözcükler kişileri tanımlamak için kullanılmaz.
