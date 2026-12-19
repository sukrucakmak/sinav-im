<template>
  <div class="max-w-3xl mx-auto px-4 py-8">
    <section class="rounded-3xl bg-white border border-slate-200 p-6 sm:p-8 shadow-sm text-center">
      <p class="text-slate-500 font-semibold">{{ exam.grade }}. sınıf {{ examSubjectLabel(exam) }} · {{ exam.questionCount }} soru</p>
      <div class="mx-auto my-5 size-36 rounded-full grid place-items-center text-5xl font-extrabold" :class="scoreClass">
        {{ result.score }}
      </div>
      <p v-if="!readonly" class="text-2xl font-extrabold">{{ message }}</p>
      <div class="mt-6 grid grid-cols-3 gap-3">
        <div class="rounded-2xl bg-emerald-50 p-3">
          <div class="text-3xl font-extrabold text-emerald-600">{{ result.correct }}</div>
          <div class="text-sm font-semibold text-emerald-700">Doğru</div>
        </div>
        <div class="rounded-2xl bg-rose-50 p-3">
          <div class="text-3xl font-extrabold text-rose-600">{{ result.wrong }}</div>
          <div class="text-sm font-semibold text-rose-700">Yanlış</div>
        </div>
        <div class="rounded-2xl bg-slate-100 p-3">
          <div class="text-3xl font-extrabold text-slate-600">{{ result.empty }}</div>
          <div class="text-sm font-semibold text-slate-600">Boş</div>
        </div>
      </div>
      <div class="mt-4 flex flex-wrap justify-center gap-x-6 gap-y-1 text-sm text-slate-600">
        <span><UIcon name="i-lucide-timer" class="align-middle" /> Toplam süre: <b class="tabular">{{ formatDuration(totalMs) }}</b></span>
        <span><UIcon name="i-lucide-gauge" class="align-middle" /> Soru başına ortalama: <b class="tabular">{{ formatDuration(avgMs) }}</b></span>
      </div>
      <p v-if="exam.fromTopic && exam.toTopic" class="mt-3 text-sm text-slate-600">
        <span class="text-slate-500">Konu aralığı:</span> <TopicRange :from="exam.fromTopic" :to="exam.toTopic" class="justify-center" />
      </p>
      <!-- Karışık sınav: ders bazlı döküm -->
      <div v-if="exam.mixed && exam.parts.length" class="mt-6 text-left">
        <h2 class="font-extrabold text-center">Derslere göre</h2>
        <ul class="mt-3 grid gap-2">
          <li v-for="p in exam.parts" :key="p.subject" class="rounded-2xl border border-slate-200 p-3">
            <div class="flex flex-wrap items-baseline justify-between gap-x-3 gap-y-1">
              <span class="font-bold">{{ p.subjectTitle }} <span class="font-normal text-slate-500 text-sm">· {{ p.questionCount }} soru</span></span>
              <span v-if="p.result" class="text-lg font-extrabold tabular" :class="partScoreClass(p.result.score)">%{{ p.result.score }}</span>
            </div>
            <p v-if="p.result" class="mt-1 text-sm tabular">
              <span class="text-emerald-700 font-semibold">{{ p.result.correct }} doğru</span><span class="text-slate-400"> · </span>
              <span class="text-rose-700 font-semibold">{{ p.result.wrong }} yanlış</span><span class="text-slate-400"> · </span>
              <span class="text-slate-600 font-semibold">{{ p.result.empty }} boş</span>
            </p>
            <p class="mt-1 text-xs text-slate-500">
              <TopicRange :from="p.fromTopic" :to="p.toTopic" />
            </p>
          </li>
        </ul>
      </div>
      <p class="mt-1 text-xs text-slate-400">{{ formatDateTime(exam.startedAt) }}</p>
      <div v-if="!readonly" class="mt-6 flex flex-wrap justify-center gap-3">
        <UButton icon="i-lucide-rotate-ccw" :loading="retrying" @click="retry">Aynı konulardan yeni sınav</UButton>
        <UButton to="/sinav/yeni" variant="outline" icon="i-lucide-list-checks">Farklı konu seç</UButton>
      </div>
    </section>

    <!-- Hata özeti -->
    <section v-if="mistakes.length" class="mt-8 rounded-3xl bg-white border border-slate-200 p-5 sm:p-6 shadow-sm">
      <h2 class="text-xl font-extrabold">Hataların <span class="text-slate-400 font-bold">({{ mistakes.length }})</span></h2>
      <p class="text-sm text-slate-500">Bir satıra dokununca o sorunun çözümüne gidersin.</p>
      <div v-for="g in mistakeGroups" :key="g.subject">
      <h3 v-if="exam.mixed" class="mt-5 flex items-center gap-2 font-extrabold text-indigo-700">
        {{ g.subjectTitle }} <span class="text-sm font-bold text-slate-400">({{ g.items.length }})</span>
      </h3>
      <ul class="divide-y divide-slate-100" :class="exam.mixed ? 'mt-1' : 'mt-4'">
        <li v-for="q in g.items" :key="q.position">
          <button type="button" class="w-full text-left py-3 px-2 -mx-2 rounded-xl hover:bg-slate-50 focus-visible:outline-2 focus-visible:outline-indigo-500"
            @click="goTo(q, true)">
            <span class="flex flex-wrap items-center gap-2">
              <span class="font-extrabold">Soru {{ q.position }}</span>
              <UBadge :color="badgeColor(q)" variant="subtle">{{ statusText(q) }}</UBadge>
              <TopicLabel :code="q.topicCode" :title="q.topicTitle" />
            </span>
            <span class="mt-1.5 block text-sm">
              <template v-if="q.selectedIndex === null"><span class="text-slate-500">Boş bıraktın</span></template>
              <template v-else>Senin cevabın: <b class="text-rose-600">{{ OPTION_LETTERS[q.selectedIndex] }}</b></template>
              <span class="text-slate-400"> · </span>Doğru: <b class="text-emerald-600">{{ q.correctIndex !== null ? OPTION_LETTERS[q.correctIndex] : '—' }}</b>
            </span>
            <span v-if="q.explanation" class="mt-0.5 block text-sm text-slate-600 line-clamp-2">{{ firstSentence(q.explanation) }}</span>
          </button>
        </li>
      </ul>
      </div>

      <h3 class="mt-6 font-extrabold">Çalışman gereken konular</h3>
      <ul class="mt-2 grid gap-2">
        <li v-for="t in weakTopics" :key="t.code" class="flex flex-wrap items-center gap-2">
          <TopicLabel :code="t.code" :title="t.title" tone="outline" />
          <span class="text-sm font-semibold text-rose-600 whitespace-nowrap">{{ t.count }} hata</span>
        </li>
      </ul>
    </section>
    <section v-else-if="gradable" class="mt-8 rounded-3xl bg-emerald-50 border border-emerald-200 p-5 text-center">
      <p class="text-lg font-extrabold text-emerald-700">Hiç hatan yok, bütün sorular doğru! 🎉</p>
    </section>

    <div class="mt-10 mb-4 flex flex-wrap items-center justify-between gap-3">
      <h2 class="text-xl font-extrabold">Soruların çözümleri</h2>
      <div class="inline-flex rounded-xl bg-slate-100 p-1 text-sm font-semibold" role="group" aria-label="Soruları süz">
        <button v-for="f in filters" :key="f.key" type="button" :aria-pressed="filter === f.key"
          class="min-h-11 rounded-lg px-3 transition"
          :class="filter === f.key ? 'bg-white shadow-sm text-indigo-700' : 'text-slate-600 hover:text-slate-900'"
          @click="setFilter(f.key)">
          {{ f.label }} <span class="tabular text-slate-400">{{ f.count }}</span>
        </button>
      </div>
    </div>
    <p v-if="!visibleQuestions.length" class="rounded-2xl bg-white border border-slate-200 p-6 text-center text-slate-500">
      Bu grupta soru yok.
    </p>
    <ol class="space-y-4">
      <li v-for="q in visibleQuestions" :id="`soru-${q.position}`" :key="q.position"
        class="rounded-3xl bg-white border-2 p-5 scroll-mt-24 transition-shadow duration-500" :class="[borderOf(q), { 'ring-4 ring-indigo-300': highlighted === q.position }]">
        <div class="flex flex-wrap items-center gap-2 mb-3">
          <span class="font-extrabold">Soru {{ q.position }}</span>
          <UBadge :color="badgeColor(q)" variant="subtle">{{ statusText(q) }}</UBadge>
          <UBadge v-if="exam.mixed" color="neutral" variant="soft">{{ q.subjectTitle }}</UBadge>
          <TopicLabel :code="q.topicCode" :title="q.topicTitle" tone="outline" />
          <span class="ml-auto text-sm text-slate-500 tabular" title="Bu soruya harcanan süre">
            <UIcon name="i-lucide-hourglass" class="align-middle" /> {{ formatDuration(q.timeSpentMs) }}
          </span>
        </div>
        <ReadingPassage v-if="q.passage" :text="q.passage" size="md" class="mb-3" />
        <QuestionText :text="q.text" size="md" class="font-semibold" />
        <!-- eslint-disable-next-line vue/no-v-html -->
        <div v-if="q.svg" class="q-svg my-4 max-w-sm mx-auto" v-html="q.svg" />
        <ul class="mt-3 grid gap-2">
          <li v-for="(opt, i) in q.options" :key="i" class="flex items-center gap-2 rounded-xl px-3 py-2 border"
            :class="optionClass(q.correctIndex === i, q.selectedIndex === i)">
            <span class="font-extrabold w-5">{{ OPTION_LETTERS[i] }}</span>
            <span class="flex-1 whitespace-pre-line">{{ opt }}</span>
            <UIcon v-if="q.correctIndex === i" name="i-lucide-check" class="size-5 text-emerald-600" />
            <UIcon v-else-if="q.selectedIndex === i" name="i-lucide-x" class="size-5 text-rose-600" />
          </li>
        </ul>
        <p v-if="q.explanation" class="mt-3 rounded-xl bg-indigo-50 text-indigo-900 px-3 py-2 text-sm">
          <b>Çözüm:</b> {{ q.explanation }}
        </p>
      </li>
    </ol>

    <!-- Hatalar arasında gezinme: aşağı kaydırırken ekranın altında kalır -->
    <div v-if="navList.length" class="sticky bottom-0 z-10 mt-6 -mx-4 px-4 pb-3 pt-2 bg-gradient-to-t from-slate-50 via-slate-50/95 to-slate-50/0">
      <div class="flex items-center justify-between gap-2 rounded-2xl bg-white border border-slate-200 shadow-lg p-2">
        <UButton size="lg" variant="soft" icon="i-lucide-chevron-left" :disabled="navIndex <= 0" class="min-h-11"
          aria-label="Önceki hata" @click="step(-1)">
          <span class="hidden sm:inline">Önceki hata</span>
        </UButton>
        <span class="text-sm font-bold tabular text-slate-700" aria-live="polite">
          <template v-if="navIndex >= 0">{{ navNoun.title }} {{ navIndex + 1 }} / {{ navList.length }}</template>
          <template v-else>{{ navList.length }} {{ navNoun.word }}</template>
        </span>
        <UButton size="lg" variant="soft" trailing-icon="i-lucide-chevron-right" :disabled="navIndex >= navList.length - 1"
          class="min-h-11" aria-label="Sonraki hata" @click="step(1)">
          <span class="hidden sm:inline">Sonraki hata</span>
        </UButton>
      </div>
      <p class="mt-1 hidden text-center text-xs text-slate-400 sm:block">Klavyede ← ve → tuşlarıyla da geçebilirsin.</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { ExamView, QuestionView } from '~/utils/types'

const props = defineProps<{ exam: ExamView, readonly?: boolean }>()

/** Bitmemiş sınavda (yönetici görünümü) sonuç o ana kadarki cevaplardan hesaplanır. */
const result = computed(() => {
  if (props.exam.result) return props.exam.result
  const qs = props.exam.questions
  const correct = qs.filter(q => q.correctIndex !== null && q.selectedIndex === q.correctIndex).length
  const empty = qs.filter(q => q.selectedIndex === null).length
  return { correct, wrong: qs.length - correct - empty, empty, score: Math.round((correct * 100) / Math.max(1, qs.length)) }
})
const totalMs = computed(() => props.exam.questions.reduce((s, q) => s + q.timeSpentMs, 0))
const avgMs = computed(() => totalMs.value / Math.max(1, props.exam.questions.length))
const scoreClass = computed(() => {
  const s = result.value.score
  if (s >= 85) return 'bg-emerald-100 text-emerald-700'
  if (s >= 50) return 'bg-indigo-100 text-indigo-700'
  return 'bg-rose-100 text-rose-700'
})
const message = computed(() => {
  const s = result.value.score
  if (s === 100) return 'Muhteşem! Hepsi doğru! 🎉'
  if (s >= 85) return 'Harika iş çıkardın! 🌟'
  if (s >= 50) return 'Güzel! Biraz daha pratikle daha da iyi olacak. 💪'
  return 'Pes etmek yok! Çözümleri inceleyip tekrar dene. 📚'
})

/** Sonucu belli olan sorular (doğru cevabı biliniyor) */
const gradable = computed(() => props.exam.questions.some(q => q.correctIndex !== null))
const isWrong = (q: QuestionView) => q.correctIndex !== null && q.selectedIndex !== null && q.selectedIndex !== q.correctIndex
const isEmpty = (q: QuestionView) => q.correctIndex !== null && q.selectedIndex === null
/** Hatalar: yanlış ve boş sorular, soru sırasıyla */
const mistakes = computed(() => props.exam.questions.filter(q => isWrong(q) || isEmpty(q)))
/** Karışık sınavda hatalar ders ders; tek ders sınavında tek grup */
const mistakeGroups = computed(() => {
  const groups: { subject: string, subjectTitle: string, items: QuestionView[] }[] = []
  for (const q of mistakes.value) {
    const key = props.exam.mixed ? q.subject : ''
    let g = groups.find(x => x.subject === key)
    if (!g) groups.push(g = { subject: key, subjectTitle: q.subjectTitle, items: [] })
    g.items.push(q)
  }
  return groups
})
function partScoreClass(s: number) {
  return s >= 85 ? 'text-emerald-600' : s >= 50 ? 'text-amber-600' : 'text-rose-600'
}
const weakTopics = computed(() => {
  const map = new Map<string, { code: string, title: string, count: number, first: number }>()
  for (const q of mistakes.value) {
    const t = map.get(q.topicCode) ?? { code: q.topicCode, title: q.topicTitle, count: 0, first: q.position }
    t.count++
    map.set(q.topicCode, t)
  }
  return [...map.values()].sort((a, b) => b.count - a.count || a.first - b.first)
})
function firstSentence(text: string) {
  const m = text.match(/^.*?[.!?](?=\s|$)/)
  return m ? m[0] : text
}

type Filter = 'all' | 'wrong' | 'empty'
const wrongCount = computed(() => props.exam.questions.filter(isWrong).length)
const emptyCount = computed(() => props.exam.questions.filter(isEmpty).length)
// Hata varsa sayfa "Yanlışlar" ile açılır (yanlış yoksa "Boşlar")
const filter = ref<Filter>(wrongCount.value ? 'wrong' : emptyCount.value ? 'empty' : 'all')
const filters = computed(() => [
  { key: 'all' as const, label: 'Tümü', count: props.exam.questions.length },
  { key: 'wrong' as const, label: 'Yanlışlar', count: wrongCount.value },
  { key: 'empty' as const, label: 'Boşlar', count: emptyCount.value },
])
const visibleQuestions = computed(() => props.exam.questions.filter(q =>
  filter.value === 'wrong' ? isWrong(q) : filter.value === 'empty' ? isEmpty(q) : true))
/** Gezinme çubuğunun dolaştığı hatalar: görünen sorular içindeki yanlış ve boşlar */
const navList = computed(() => visibleQuestions.value.filter(q => isWrong(q) || isEmpty(q)))
/** Çubukta ne dolaşıldığı: süzgece göre yanlışlar, boşlar ya da tüm hatalar */
const navNoun = computed(() => filter.value === 'wrong'
  ? { title: 'Yanlış', word: 'yanlış' }
  : filter.value === 'empty' ? { title: 'Boş', word: 'boş' } : { title: 'Hata', word: 'hata' })
const current = ref<number | null>(null)
const navIndex = computed(() => navList.value.findIndex(q => q.position === current.value))
function setFilter(f: Filter) {
  filter.value = f
  current.value = null
}

const highlighted = ref<number | null>(null)
let highlightTimer: ReturnType<typeof setTimeout> | undefined
async function goTo(q: QuestionView, fromList = false) {
  // Listeden seçilen soru mevcut süzgeçte görünmüyorsa "Tümü"ne geç
  if (fromList && !visibleQuestions.value.some(v => v.position === q.position)) filter.value = 'all'
  current.value = q.position
  await nextTick()
  const el = document.getElementById(`soru-${q.position}`)
  if (!el) return
  const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  el.scrollIntoView({ behavior: reduce ? 'auto' : 'smooth', block: 'start' })
  highlighted.value = q.position
  clearTimeout(highlightTimer)
  highlightTimer = setTimeout(() => { highlighted.value = null }, 1600)
}
function step(dir: 1 | -1) {
  const list = navList.value
  if (!list.length) return
  const i = navIndex.value < 0 ? (dir === 1 ? 0 : list.length - 1) : navIndex.value + dir
  const q = list[Math.min(Math.max(i, 0), list.length - 1)]
  if (q) goTo(q)
}
function onKey(e: KeyboardEvent) {
  if (e.altKey || e.ctrlKey || e.metaKey || e.shiftKey) return
  const t = e.target as HTMLElement | null
  if (t && (t.isContentEditable || ['INPUT', 'TEXTAREA', 'SELECT'].includes(t.tagName))) return
  if (e.key === 'ArrowRight' || e.key === 'j' || e.key === 'J') { e.preventDefault(); step(1) }
  else if (e.key === 'ArrowLeft' || e.key === 'k' || e.key === 'K') { e.preventDefault(); step(-1) }
}
onMounted(() => window.addEventListener('keydown', onKey))
onBeforeUnmount(() => { window.removeEventListener('keydown', onKey); clearTimeout(highlightTimer) })

function isCorrect(q: QuestionView) {
  return q.selectedIndex !== null && q.selectedIndex === q.correctIndex
}
function statusText(q: QuestionView) {
  return q.selectedIndex === null ? 'Boş' : isCorrect(q) ? 'Doğru' : 'Yanlış'
}
function badgeColor(q: QuestionView) {
  return q.selectedIndex === null ? 'neutral' : isCorrect(q) ? 'success' : 'error'
}
function borderOf(q: QuestionView) {
  return q.selectedIndex === null ? 'border-slate-200' : isCorrect(q) ? 'border-emerald-200' : 'border-rose-200'
}
function optionClass(correct: boolean, selected: boolean) {
  if (correct) return 'border-emerald-300 bg-emerald-50'
  if (selected) return 'border-rose-300 bg-rose-50'
  return 'border-slate-200'
}

const retrying = ref(false)
async function retry() {
  retrying.value = true
  try {
    const exam = await useApi()<ExamView>('/exams', {
      method: 'POST',
      body: props.exam.mixed
        ? {
            grade: props.exam.grade,
            questionCount: props.exam.questionCount,
            parts: props.exam.parts.map(p => ({ subject: p.subject, fromTopicId: p.fromTopic.id, toTopicId: p.toTopic.id })),
          }
        : { fromTopicId: props.exam.fromTopic?.id, toTopicId: props.exam.toTopic?.id, questionCount: props.exam.questionCount },
    })
    await navigateTo(`/sinav/${exam.id}`)
  } catch (e) {
    useToast().add({ title: 'Sınav oluşturulamadı', description: errorMessage(e), color: 'error' })
  } finally {
    retrying.value = false
  }
}
</script>
