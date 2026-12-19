#!/usr/bin/env node
// Soru bankası biçim denetimi. Kurallar: docs/soru-yazim-kurallari.md
//
// Kullanım (repo kökünden):
//   node tools/check-questions.js                  tüm klasörler
//   node tools/check-questions.js grade4-math      bir klasör
//   node tools/check-questions.js MAT.4.1.1 ...    belirli konular
// Hata varsa çıkış kodu 1 olur.
const fs = require('fs'), path = require('path')

const ROOT = path.join(__dirname, '..', 'sinavim-api', 'src', 'main', 'resources', 'curriculum')
const args = process.argv.slice(2)

// Sayı yazımı: 4 ve daha fazla basamaklı sayılar noktayla bölüklere ayrılır (3.000, 245.380).
const SPACE_GROUPED = /(?<![\d.,\/])\d{1,3}(?: \d{3})+(?![\d\/])/
const UNGROUPED = /(?<![\d.,\/])\d{4,}(?![\d\/])/
const BAD_DOTS = /(?<![\d.,\/])\d{4,}\.\d{3}(?!\d)|(?<![\d.,\/])\d{1,3}\.\d{3}(?:\.\d{1,2}|\.\d{4,})(?!\d)/

// Yıllar noktasız yazılır: ay adından sonra ("29 Ekim 1923") ya da "yıl" kelimesiyle ("1923 yılında") gelen
// 1000–2099 arası sayılar bölük kuralının dışındadır.
const MONTHS = 'Ocak|Şubat|Mart|Nisan|Mayıs|Haziran|Temmuz|Ağustos|Eylül|Ekim|Kasım|Aralık'
const YEAR_AFTER_MONTH = new RegExp(`((?:${MONTHS}) )(1\\d{3}|20\\d{2})(?!\\d)`, 'g')
const YEAR_BEFORE_WORD = /(?<![\d.,\/])(1\d{3}|20\d{2})(?= yıl)/g
function stripYears(s) {
  return s.replace(YEAR_AFTER_MONTH, '$1YIL').replace(YEAR_BEFORE_WORD, 'YIL')
}

function numberErrors(label, s) {
  s = stripYears(s)
  const errs = []
  let m
  if ((m = s.match(SPACE_GROUPED))) errs.push(`${label}: boşlukla bölünmüş sayı "${m[0]}" (nokta kullan: ${m[0].replace(/ /g, '.')})`)
  if ((m = s.match(UNGROUPED))) errs.push(`${label}: ayırıcısız sayı "${m[0]}" (nokta kullan: ${m[0].replace(/\B(?=(\d{3})+(?!\d))/g, '.')})`)
  if ((m = s.match(BAD_DOTS))) errs.push(`${label}: hatalı bölük "${m[0]}"`)
  return errs
}

// Alt alta işlem: sayı satırları ve tek bir tire çizgisi (sonuç satırı isteğe bağlı); en az bir satırda işlem işareti.
// Arayüz (sinavim-web/app/utils/questionText.ts) aynı kurala göre hizalı tablo çizer.
const OP_NUMBER_LINE = /^\s*([+−\-×x÷])?\s*([0-9■?.]+)\s*$/
const OP_RULE_LINE = /^\s*[-−_]{3,}\s*$/
function operationErrors(id, text) {
  const lines = text.split('\n'), errs = []
  lines.forEach((line, i) => {
    if (!OP_RULE_LINE.test(line)) return
    let a = i, b = i
    while (a > 0 && OP_NUMBER_LINE.test(lines[a - 1])) a--
    while (b < lines.length - 1 && (OP_NUMBER_LINE.test(lines[b + 1]) || OP_RULE_LINE.test(lines[b + 1]))) b++
    const block = lines.slice(a, b + 1)
    const above = lines.slice(a, i)
    if (block.filter(l => OP_RULE_LINE.test(l)).length !== 1 || above.length < 2 || !above.some(l => OP_NUMBER_LINE.exec(l)[1]))
      errs.push(`${id} alt alta işlem tanınmıyor (kurallar: "Alt alta işlemler")`)
  })
  return errs
}

function checkTopic(dir, code, title) {
  const errs = []
  const f = path.join(dir, 'questions', code + '.json')
  if (!fs.existsSync(f)) return { errs: [`dosya yok: questions/${code}.json`], warns: [] }
  let qs
  try { qs = JSON.parse(fs.readFileSync(f, 'utf8')) } catch (e) { return { errs: [`geçersiz JSON: ${e.message}`], warns: [] } }
  if (!Array.isArray(qs) || qs.length !== 12) errs.push(`12 soru olmalı (${Array.isArray(qs) ? qs.length : 'dizi değil'})`)
  if (!Array.isArray(qs)) return { errs, warns: [] }
  if (title) errs.push(...numberErrors('konu başlığı', title))
  const pos = [0, 0, 0, 0], texts = new Set()
  qs.forEach((q, i) => {
    const id = `${code}-${String(i + 1).padStart(2, '0')}`
    if (q.id !== id) errs.push(`id ${q.id} != ${id}`)
    if (!q.text || q.text.length < 10) errs.push(`${id} text`)
    // aynı soru kökü farklı görsel ya da seçeneklerle kullanılabilir (ör. saat soruları)
    const key = JSON.stringify([q.passage || '', q.text, q.svg || '', q.options])
    if (texts.has(key)) errs.push(`${id} tekrar eden soru (metin, görsel ve seçenekler aynı)`)
    texts.add(key)
    const opts = Array.isArray(q.options) ? q.options.map(String) : []
    if (opts.length !== 4) errs.push(`${id} 4 seçenek olmalı`)
    else {
      if (new Set(opts.map(o => o.trim())).size !== 4) errs.push(`${id} aynı seçenek`)
      if (opts.some(o => !o.trim())) errs.push(`${id} boş seçenek`)
    }
    if (!Number.isInteger(q.answer) || q.answer < 0 || q.answer > 3) errs.push(`${id} answer`)
    else pos[q.answer]++
    if (![1, 2, 3].includes(q.difficulty)) errs.push(`${id} difficulty`)
    if (!q.explanation) errs.push(`${id} explanation yok`)
    // okuma metni (isteğe bağlı): 9 yaşa uygun kısa metin, 40–140 sözcük
    if (q.passage !== undefined) {
      if (typeof q.passage !== 'string' || !q.passage.trim()) errs.push(`${id} passage boş`)
      else {
        const words = q.passage.trim().split(/\s+/).length
        if (words < 40 || words > 140) errs.push(`${id} okuma metni ${words} sözcük (40–140 olmalı)`)
        if (/[<>]/.test(q.passage)) errs.push(`${id} okuma metninde < ya da > olmamalı`)
      }
    }
    let svgText = ''
    if (q.svg !== undefined) {
      if (typeof q.svg !== 'string' || !q.svg.trim().startsWith('<svg')) errs.push(`${id} svg <svg ile başlamalı`)
      else {
        if (/<script|foreignObject|href=|on\w+=/i.test(q.svg)) errs.push(`${id} svg yasaklı öğe`)
        const open = (q.svg.match(/<svg\b/g) || []).length, close = (q.svg.match(/<\/svg>/g) || []).length
        if (open !== 1 || close !== 1) errs.push(`${id} svg kapanışı`)
        if (!/viewBox=/.test(q.svg)) errs.push(`${id} svg viewBox yok`)
        // yalnızca ekranda görünen yazılar; koordinatlar denetlenmez
        svgText = (q.svg.match(/>[^<]+</g) || []).map(s => s.slice(1, -1)).join(' | ')
      }
    }
    errs.push(...operationErrors(id, q.text || ''))
    errs.push(...numberErrors(`${id} metin`, q.text || ''))
    errs.push(...numberErrors(`${id} okuma metni`, q.passage || ''))
    opts.forEach((o, j) => errs.push(...numberErrors(`${id} seçenek ${j + 1}`, o)))
    errs.push(...numberErrors(`${id} çözüm`, q.explanation || ''))
    errs.push(...numberErrors(`${id} görsel yazısı`, svgText))
  })
  const warns = pos.some(n => n < 2 || n > 4) ? [`cevap dağılımı dengesiz ${JSON.stringify(pos)} (her şık 2–4 kez doğru olmalı)`] : []
  return { errs, warns }
}

const folders = fs.readdirSync(ROOT).filter(d => fs.existsSync(path.join(ROOT, d, 'curriculum.json')))
const wantFolder = args.filter(a => folders.includes(a))
const wantCodes = args.filter(a => !folders.includes(a))
let bad = 0, checked = 0, warned = 0
for (const folder of folders) {
  if (wantFolder.length && !wantFolder.includes(folder)) continue
  const dir = path.join(ROOT, folder)
  const cur = JSON.parse(fs.readFileSync(path.join(dir, 'curriculum.json'), 'utf8'))
  for (const theme of cur.themes) for (const t of theme.topics) {
    if (wantCodes.length && !wantCodes.includes(t.code)) continue
    checked++
    const { errs, warns } = checkTopic(dir, t.code, t.title)
    if (errs.length) { bad++; console.log(`${t.code} HATA`); errs.forEach(e => console.log('   ', e)) }
    else console.log(`${t.code} OK`)
    warns.forEach(w => { warned++; console.log(`    ${t.code} uyarı: ${w}`) })
  }
}
if (wantCodes.length && checked < wantCodes.length) { console.log('bulunamayan konu kodu var'); bad++ }
console.log(`\n${checked} konu denetlendi, ${bad} konuda hata, ${warned} uyarı`)
process.exit(bad ? 1 : 0)
