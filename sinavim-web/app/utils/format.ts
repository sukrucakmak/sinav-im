/** 75000 ms -> "1:15", 3_725_000 -> "1:02:05" */
export function formatDuration(ms: number): string {
  const total = Math.max(0, Math.floor(ms / 1000))
  const h = Math.floor(total / 3600)
  const m = Math.floor((total % 3600) / 60)
  const s = total % 60
  const ss = String(s).padStart(2, '0')
  return h > 0 ? `${h}:${String(m).padStart(2, '0')}:${ss}` : `${m}:${ss}`
}

export function formatDateTime(iso: string): string {
  return new Date(iso).toLocaleString('tr-TR', {
    day: 'numeric',
    month: 'long',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  })
}

export const OPTION_LETTERS = ['A', 'B', 'C', 'D', 'E', 'F']

/** API'den gelen ProblemDetail ya da ağ hatasından kullanıcıya gösterilecek mesaj. */
export function errorMessage(err: unknown, fallback = 'Bir hata oluştu. Lütfen tekrar deneyin.'): string {
  const e = err as { data?: { detail?: string }, statusCode?: number }
  return e?.data?.detail || fallback
}
