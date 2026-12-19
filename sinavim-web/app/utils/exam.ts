import type { ExamPartView } from './types'

/** Sınavın ders adı: karışık sınavda "Karışık · Türkçe, Matematik, …" */
export function examSubjectLabel(e: { mixed: boolean, subjectTitle: string, parts?: ExamPartView[], partSubjectTitles?: string[] }) {
  if (!e.mixed) return e.subjectTitle
  const titles = e.partSubjectTitles ?? e.parts?.map(p => p.subjectTitle) ?? []
  return titles.length ? `Karışık · ${titles.join(', ')}` : 'Karışık'
}
