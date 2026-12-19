// Soru metnini düz metin ve alt alta yazılmış işlem bloklarına ayırır.
//
// Alt alta işlem soru dosyasında şöyle yazılır (yazım kuralları: docs/soru-yazim-kurallari.md):
//   Aşağıdaki toplama işleminin sonucu kaçtır?
//     256
//   + 137
//   -----
//     393        ← sonuç satırı isteğe bağlı
// Satır başındaki boşluklar önemsizdir; hizalamayı arayüz yapar.

export interface OperationRow {
  /** Satırın başındaki işlem işareti (+, −, ×, ÷) ya da boş */
  operator: string
  /** Rakam hücreleri; binlik noktası önündeki rakamın hücresine eklenir */
  cells: { char: string, dot: boolean }[]
  /** Satır, işlem çizgisinin altında mı (sonuç satırı) */
  belowLine: boolean
}

export interface OperationBlock {
  rows: OperationRow[]
  /** En uzun sayının rakam sayısı (sütun sayısı) */
  width: number
  /** Ekran okuyucu için okunuş (ör. "256 artı 137, sonuç ?") */
  spoken: string
}

export type QuestionSegment =
  | { kind: 'text', text: string }
  | { kind: 'operation', block: OperationBlock }

const NUMBER_LINE = /^\s*([+−\-×x÷])?\s*([0-9■?.]+)\s*$/
const RULE_LINE = /^\s*[-−_]{3,}\s*$/
const OPERATOR_WORDS: Record<string, string> = { '+': 'artı', '−': 'eksi', '-': 'eksi', '×': 'çarpı', 'x': 'çarpı', '÷': 'bölü' }

function toCells(num: string) {
  const cells: { char: string, dot: boolean }[] = []
  for (const ch of num) {
    const last = cells.at(-1)
    if (ch === '.' && last) last.dot = true
    else if (ch !== '.') cells.push({ char: ch, dot: false })
  }
  return cells
}

function toBlock(lines: string[]): OperationBlock | null {
  const rows: OperationRow[] = []
  let belowLine = false
  let rules = 0
  for (const line of lines) {
    if (RULE_LINE.test(line)) {
      rules++
      belowLine = true
      continue
    }
    const m = line.match(NUMBER_LINE)
    if (!m) return null
    const op = m[1] === '-' ? '−' : m[1] === 'x' ? '×' : (m[1] ?? '')
    rows.push({ operator: op, cells: toCells(m[2]!), belowLine })
  }
  const above = rows.filter(r => !r.belowLine)
  // Gerçek bir alt alta işlem: tek çizgi, üstünde en az iki sayı, en az birinde işlem işareti
  if (rules !== 1 || above.length < 2 || !above.some(r => r.operator)) return null
  const width = Math.max(...rows.map(r => r.cells.length))
  const say = (r: OperationRow) => r.cells.map(c => (c.char === '■' ? ' boş kutu ' : c.char)).join('').replace(/\s+/g, ' ').trim()
  const words = above.map(r => (r.operator ? `${OPERATOR_WORDS[r.operator]} ` : '') + say(r))
  const result = rows.filter(r => r.belowLine).map(say)
  const spoken = `${words.join(' ')}, sonuç ${result.length ? result.join(' ') : '?'}`
  return { rows, width, spoken }
}

/** Metni parçalara ayırır; alt alta işlem yoksa tek bir metin parçası döner. */
export function splitQuestionText(text: string): QuestionSegment[] {
  const lines = text.split('\n')
  const segments: QuestionSegment[] = []
  let buffer: string[] = []
  const flush = () => {
    if (buffer.length) segments.push({ kind: 'text', text: buffer.join('\n') })
    buffer = []
  }
  let i = 0
  while (i < lines.length) {
    // İşlem bloğu: sayı ya da çizgi satırlarından oluşan ardışık satırlar
    let j = i
    while (j < lines.length && (NUMBER_LINE.test(lines[j]!) || RULE_LINE.test(lines[j]!))) j++
    const block = j > i ? toBlock(lines.slice(i, j)) : null
    if (block) {
      flush()
      segments.push({ kind: 'operation', block })
      i = j
    }
    else {
      buffer.push(lines[i]!)
      i++
    }
  }
  flush()
  return segments
}
