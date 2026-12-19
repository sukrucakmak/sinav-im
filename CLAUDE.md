# sinav.im

İlkokul sınav platformu: `sinavim-api` (Java 25, Spring Boot) ve `sinavim-web` (Nuxt). Kurulum ve yapı için README.md, canlı ortam için DEPLOY.md.

## İş akışı (zorunlu)

Repoda değişiklik gerektiren her yeni talepte, dosya değiştirmeden önce `is-akisi` skill'ini kullan
(`.claude/skills/is-akisi/SKILL.md`): issue taslağı → onay → GitHub issue → onay → dalda çözüm → onay → PR ve merge → onay → deploy.
`main`'e doğrudan commit veya push yapma.

## Arayüz

Arayüz her zaman web, tablet ve mobil uyumlu olmalı (kontrol listesi: `is-akisi` skill'i, "Web, tablet ve mobil uyumluluk").
