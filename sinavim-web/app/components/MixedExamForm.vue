<template>
  <div class="space-y-8">
    <section>
      <h2 class="font-bold">3. Dersler</h2>
      <p class="text-sm text-slate-500 mt-1 mb-3">En az iki ders seç. Türkçe ve Matematik'ten diğer derslerden daha çok soru gelir.</p>
      <div class="grid grid-cols-2 sm:grid-cols-3 gap-3">
        <button v-for="c in courses" :key="c.subject" type="button" :disabled="!c.available"
          :aria-pressed="isSelected(c.subject)"
          class="min-h-11 rounded-2xl border-2 p-4 text-left transition disabled:opacity-60 disabled:cursor-not-allowed"
          :class="isSelected(c.subject) ? 'border-indigo-500 bg-indigo-50' : 'border-slate-200 bg-white enabled:hover:border-indigo-300'"
          @click="toggle(c.subject)">
          <div class="flex items-start justify-between gap-2">
            <span class="text-lg font-extrabold leading-tight">{{ c.subjectTitle }}</span>
            <UIcon :name="isSelected(c.subject) ? 'i-lucide-square-check' : 'i-lucide-square'" aria-hidden="true"
              class="size-5 shrink-0" :class="isSelected(c.subject) ? 'text-indigo-600' : 'text-slate-300'" />
          </div>
          <div class="mt-1 text-sm text-slate-500">{{ c.available ? `${c.topicCount} konu` : 'Yakında' }}</div>
        </button>
      </div>
    </section>

    <section v-if="chosen.length">
      <h2 class="font-bold">4. Konular</h2>
      <p class="text-sm text-slate-500 mt-1 mb-3">Her dersin tüm konularından soru gelir. İstersen bir dersin konu aralığını daralt.</p>
      <ul class="space-y-3">
        <li v-for="c in chosen" :key="c.subject" class="rounded-2xl border border-slate-200 bg-white p-4">
          <div class="flex flex-wrap items-center justify-between gap-2">
            <div class="min-w-0">
              <p class="font-bold">{{ c.subjectTitle }}</p>
              <p class="text-sm text-slate-600">{{ scopeLabel(c.subject) }}</p>
            </div>
            <UButton v-if="!scopes[c.subject]?.open" variant="soft" icon="i-lucide-list-filter" class="min-h-11"
              @click="openScope(c.subject)">
              Konu aralığı seç
            </UButton>
            <UButton v-else variant="ghost" color="neutral" icon="i-lucide-undo-2" class="min-h-11" @click="closeScope(c.subject)">
              Tüm konular
            </UButton>
          </div>
          <div v-if="scopes[c.subject]?.open" class="mt-3">
            <UAlert v-if="loadErrors[c.subject]" color="error" variant="soft" :title="loadErrors[c.subject]" />
            <div v-else-if="!courseData[c.subject]" class="rounded-xl bg-slate-50 p-4 text-center text-slate-500">Konular yükleniyor…</div>
            <TopicRangePicker v-else v-model:from="scopes[c.subject]!.from" v-model:to="scopes[c.subject]!.to"
              :themes="courseData[c.subject]!.themes" :warning="warnings[c.subject]" />
          </div>
          <p v-else-if="warnings[c.subject]" class="mt-2 flex items-start gap-1.5 text-sm font-semibold text-red-700">
            <UIcon name="i-lucide-circle-alert" class="size-4 mt-0.5 shrink-0" aria-hidden="true" />
            <span>{{ warnings[c.subject] }}</span>
          </p>
        </li>
      </ul>
    </section>

    <section>
      <h2 class="font-bold mb-3">{{ chosen.length ? 5 : 4 }}. Soru sayısı</h2>
      <div class="grid grid-cols-3 gap-3">
        <button v-for="n in [10, 20, 30]" :key="n" type="button" :aria-pressed="count === n"
          class="rounded-2xl border-2 p-4 text-left transition"
          :class="count === n ? 'border-indigo-500 bg-indigo-50' : 'border-slate-200 bg-white hover:border-indigo-300'"
          @click="count = n">
          <div class="text-xl sm:text-2xl font-extrabold">{{ n }} soru</div>
          <div class="text-sm text-slate-500">{{ n * 1.5 }} dakika</div>
        </button>
      </div>
    </section>

    <section v-if="chosen.length >= 2" class="rounded-2xl border border-indigo-100 bg-indigo-50 p-4" aria-live="polite">
      <h2 class="font-bold">Soru dağılımı</h2>
      <p v-if="distError" class="mt-1 text-sm text-red-700">{{ distError }}</p>
      <ul v-else-if="distribution" class="mt-2 flex flex-wrap gap-2">
        <li v-for="d in distribution" :key="d.subject" class="rounded-full bg-white border border-indigo-100 px-3 py-1.5 text-sm">
          {{ d.subjectTitle }}
          <b class="tabular">{{ d.min === d.max ? d.min : `${d.min}–${d.max}` }}</b>
        </li>
      </ul>
      <p v-else class="mt-1 text-sm text-slate-500">Hesaplanıyor…</p>
      <p v-if="rotating" class="mt-2 text-sm text-slate-600">
        Aralıkla gösterilen derslerde tam bölünmeyen sorular her sınavda bu dersler arasında dönüşümlü dağıtılır.
      </p>
    </section>
    <p v-else class="text-sm text-slate-500">Soru dağılımını görmek için en az iki ders seç.</p>

    <UAlert v-if="error" color="error" variant="soft" :title="error" icon="i-lucide-circle-alert" />
    <UButton size="xl" block icon="i-lucide-play" :loading="starting" :disabled="!canStart" @click="start">
      Karışık sınavı başlat
    </UButton>
  </div>
</template>

<script setup lang="ts">
import type { CourseSummary, CourseView, DistributionView, ExamView } from '~/utils/types'

const props = defineProps<{ grade: number, courses: CourseSummary[] }>()

interface Scope { open: boolean, from?: number, to?: number }

const selected = ref<string[]>([])
const scopes = reactive<Record<string, Scope>>({})
const courseData = reactive<Record<string, CourseView>>({})
const loadErrors = reactive<Record<string, string>>({})
const count = ref(20)
const distribution = ref<DistributionView[] | null>(null)
const distError = ref('')
const error = ref('')
const starting = ref(false)

/** Seçilen dersler, sınıftaki ders sırasıyla */
const chosen = computed(() => props.courses.filter(c => selected.value.includes(c.subject)))
const isSelected = (s: string) => selected.value.includes(s)

function toggle(s: string) {
  selected.value = isSelected(s) ? selected.value.filter(x => x !== s) : [...selected.value, s]
  if (!scopes[s]) scopes[s] = { open: false }
}

watch(() => props.grade, () => {
  selected.value = []
  for (const k of Object.keys(scopes)) delete scopes[k]
  for (const k of Object.keys(courseData)) delete courseData[k]
})

async function openScope(s: string) {
  scopes[s] = { open: true }
  if (courseData[s]) return
  delete loadErrors[s]
  try {
    courseData[s] = await useApi()<CourseView>('/curriculum', { query: { grade: props.grade, subject: s } })
  } catch {
    loadErrors[s] = 'Konular yüklenemedi. Sayfayı yenileyin.'
  }
}
function closeScope(s: string) {
  scopes[s] = { open: false }
}

/** Seçilen aralığın konuları; aralık tamamlanmadıysa null (tüm konular) */
function rangeTopics(s: string) {
  const sc = scopes[s]
  const data = courseData[s]
  if (!sc?.open || !data || sc.from === undefined || sc.to === undefined) return null
  const all = data.themes.flatMap(t => t.topics)
  const a = all.find(t => t.id === sc.from)
  const b = all.find(t => t.id === sc.to)
  if (!a || !b) return null
  const lo = Math.min(a.sortOrder, b.sortOrder)
  const hi = Math.max(a.sortOrder, b.sortOrder)
  return all.filter(t => t.sortOrder >= lo && t.sortOrder <= hi)
}

function scopeLabel(s: string) {
  const r = rangeTopics(s)
  if (!r) return scopes[s]?.open ? 'Aralık seçilene kadar tüm konular' : 'Tüm konular'
  const first = r[0]!
  const last = r[r.length - 1]!
  return r.length === 1 ? `Yalnızca ${first.code}` : `${first.code} → ${last.code} (${r.length} konu)`
}

watch([selected, count, () => props.grade], async () => {
  distribution.value = null
  distError.value = ''
  if (selected.value.length < 2) return
  const key = `${props.grade}|${[...selected.value].sort().join(',')}|${count.value}`
  try {
    const d = await useApi()<DistributionView[]>('/exams/distribution', {
      query: { grade: props.grade, subjects: selected.value.join(','), questionCount: count.value },
    })
    if (key === `${props.grade}|${[...selected.value].sort().join(',')}|${count.value}`) distribution.value = d
  } catch (e) {
    distError.value = errorMessage(e)
  }
}, { immediate: true })

const rotating = computed(() => distribution.value?.some(d => d.min !== d.max) ?? false)

/** Kapsamı dersin alabileceği en çok soruya yetmeyen dersler için uyarı (havuz sayısı gösterilmez) */
const warnings = computed<Record<string, string>>(() => {
  const out: Record<string, string> = {}
  for (const d of distribution.value ?? []) {
    const r = rangeTopics(d.subject)
    const available = r
      ? r.reduce((sum, t) => sum + t.questionCount, 0)
      : props.courses.find(c => c.subject === d.subject)?.questionCount ?? 0
    if (available < d.max) out[d.subject] = 'Seçtiğin konular bu kadar soru için yetmiyor; aralığı genişlet ya da daha az soru seç.'
  }
  return out
})

const canStart = computed(() => selected.value.length >= 2 && !!distribution.value
  && Object.keys(warnings.value).length === 0 && !starting.value)

async function start() {
  error.value = ''
  starting.value = true
  try {
    const parts = chosen.value.map((c) => {
      const r = rangeTopics(c.subject)
      return r ? { subject: c.subject, fromTopicId: scopes[c.subject]!.from, toTopicId: scopes[c.subject]!.to } : { subject: c.subject }
    })
    const exam = await useApi()<ExamView>('/exams', {
      method: 'POST',
      body: { grade: props.grade, questionCount: count.value, parts },
    })
    await navigateTo(`/sinav/${exam.id}`)
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    starting.value = false
  }
}
</script>
