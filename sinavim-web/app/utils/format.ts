/** 75000 ms -> "1:15", 3_725_000 -> "1:02:05" */
export function formatDuration(ms: number): string {
  const total = Math.max(0, Math.floor(ms / 1000))
  const h = Math.floor(total / 3600)
  const m = Math.floor((total % 3600) / 60)
  const s = total % 60
  const ss = String(s).padStart(2, '0')
  return h > 0 ? `${h}:${String(m).padStart(2, '0')}:${ss}` : `${m}:${ss}`
}

/** Sunucu (UTC) ve tarayıcı aynı metni üretsin diye tarihler hep Türkiye saatiyle biçimlenir. */
export const TIME_ZONE = 'Europe/Istanbul'

export function formatDateTime(iso: string): string {
  return new Date(iso).toLocaleString('tr-TR', {
    day: 'numeric',
    month: 'long',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    timeZone: TIME_ZONE,
  })
}

export function formatDate(iso: string): string {
  return new Date(iso).toLocaleDateString('tr-TR', { day: 'numeric', month: 'short', year: 'numeric', timeZone: TIME_ZONE })
}

/** "3 dakika önce", "2 gün önce" gibi göreli zaman. */
export function formatRelative(iso: string | null): string {
  if (!iso) return '—'
  const diff = (new Date(iso).getTime() - Date.now()) / 1000
  const rtf = new Intl.RelativeTimeFormat('tr', { numeric: 'auto' })
  const units: [Intl.RelativeTimeFormatUnit, number][] = [
    ['year', 31536000], ['month', 2592000], ['week', 604800], ['day', 86400], ['hour', 3600], ['minute', 60],
  ]
  for (const [unit, sec] of units) {
    if (Math.abs(diff) >= sec) return rtf.format(Math.round(diff / sec), unit)
  }
  return 'az önce'
}

/** Puan rengi: öğrenci ekranlarındaki eşiklerle aynı. */
export function scoreTone(score: number | null | undefined): string {
  if (score === null || score === undefined) return 'bg-slate-100 text-slate-500'
  if (score >= 85) return 'bg-emerald-100 text-emerald-700'
  if (score >= 50) return 'bg-indigo-100 text-indigo-700'
  return 'bg-rose-100 text-rose-700'
}

export const OPTION_LETTERS = ['A', 'B', 'C', 'D', 'E', 'F']

/** API'den gelen ProblemDetail ya da ağ hatasından kullanıcıya gösterilecek mesaj. */
export function errorMessage(err: unknown, fallback = 'Bir hata oluştu. Lütfen tekrar deneyin.'): string {
  const e = err as { data?: { detail?: string }, statusCode?: number }
  return e?.data?.detail || fallback
}
