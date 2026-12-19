<template>
  <div>
    <!-- Üst çubuk: kalan süre ve bu soruda geçen süre -->
    <header class="sticky top-0 z-20 bg-white/95 backdrop-blur border-b border-slate-200">
      <div class="max-w-5xl mx-auto px-4 h-16 flex items-center gap-3">
        <NuxtLink to="/" class="hidden sm:flex items-center gap-2 font-extrabold text-indigo-600 mr-2">
          <img src="/favicon.svg" alt="" class="size-7">
          sinav.im
        </NuxtLink>
        <template v-if="exam && !finished">
          <div class="flex items-center gap-2 rounded-xl px-3 py-1.5 font-extrabold tabular text-lg"
            :class="remainingClass" title="Kalan süre">
            <UIcon name="i-lucide-timer" class="size-5" />
            <span>{{ formatDuration(remainingMs) }}</span>
            <span class="hidden md:inline text-xs font-semibold opacity-80">kalan</span>
          </div>
          <div class="flex items-center gap-2 rounded-xl bg-slate-100 px-3 py-1.5 font-bold tabular text-slate-700"
            title="Bu soruya harcanan süre">
            <UIcon name="i-lucide-hourglass" class="size-4" />
            <span>{{ formatDuration(currentQuestionMs) }}</span>
            <span class="hidden md:inline text-xs font-semibold opacity-80">bu soruda</span>
          </div>
          <div class="ml-auto flex items-center gap-3">
            <span class="hidden sm:inline text-sm font-semibold text-slate-500">{{ answeredCount }}/{{ exam.questionCount }} cevaplandı</span>
            <UButton color="success" icon="i-lucide-flag" @click="askFinish">Bitir</UButton>
          </div>
        </template>
        <template v-else-if="exam">
          <span class="font-bold">Sınav sonucu</span>
          <UButton class="ml-auto" to="/sinavlarim" variant="ghost" icon="i-lucide-history">Sınavlarım</UButton>
        </template>
      </div>
      <UProgress v-if="exam && !finished" :model-value="elapsedPercent" size="xs" :color="remainingMs < 60000 ? 'error' : 'primary'" />
    </header>

    <div v-if="loadError" class="max-w-md mx-auto px-4 py-16">
      <UAlert color="error" variant="soft" :title="loadError" icon="i-lucide-circle-alert" />
      <UButton class="mt-4" to="/sinav/yeni">Yeni sınav başlat</UButton>
    </div>

    <div v-else-if="!exam" class="max-w-3xl mx-auto px-4 py-10 space-y-4">
      <USkeleton class="h-8 w-40" />
      <USkeleton class="h-48 rounded-2xl" />
    </div>

    <ExamResult v-else-if="finished" :exam="exam" />

    <div v-else class="max-w-5xl mx-auto px-4 py-6 grid lg:grid-cols-[1fr_260px] gap-6">
      <!-- Soru -->
      <section v-if="question" class="rounded-3xl bg-white border border-slate-200 p-5 sm:p-8 shadow-sm">
        <div class="flex flex-wrap items-center justify-between gap-2 mb-4">
          <span class="text-indigo-600 font-extrabold text-lg">Soru {{ question.position }} / {{ exam.questionCount }}</span>
          <span class="flex flex-wrap items-center gap-2">
            <UBadge v-if="exam.mixed" color="primary" variant="soft" size="lg">{{ question.subjectTitle }}</UBadge>
            <TopicLabel :code="question.topicCode" :title="question.topicTitle" />
          </span>
        </div>
        <ReadingPassage v-if="question.passage" :text="question.passage" class="mb-4" />
        <QuestionText :text="question.text" class="text-lg sm:text-xl font-semibold leading-relaxed" />
        <!-- eslint-disable-next-line vue/no-v-html -->
        <div v-if="question.svg" class="q-svg my-5 max-w-md mx-auto" v-html="question.svg" />
        <div class="mt-6 grid gap-3">
          <button v-for="(opt, i) in question.options" :key="i" type="button"
            class="flex items-center gap-3 rounded-2xl border-2 px-4 py-3 text-left text-lg font-semibold transition"
            :class="question.selectedIndex === i
              ? 'border-indigo-500 bg-indigo-50 text-indigo-900'
              : 'border-slate-200 hover:border-indigo-300 hover:bg-slate-50'"
            @click="select(i)">
            <span class="size-9 shrink-0 rounded-full grid place-items-center font-extrabold"
              :class="question.selectedIndex === i ? 'bg-indigo-600 text-white' : 'bg-slate-100 text-slate-600'">
              {{ OPTION_LETTERS[i] }}
            </span>
            <span class="whitespace-pre-line">{{ opt }}</span>
          </button>
        </div>
        <p class="mt-3 text-sm text-slate-400">İpucu: Seçili şıkka tekrar dokunursan cevabın silinir.</p>
        <div class="mt-6 flex justify-between gap-3">
          <UButton variant="soft" color="neutral" icon="i-lucide-arrow-left" :disabled="current === 0" @click="go(current - 1)">
            Önceki
          </UButton>
          <UButton v-if="current < exam.questions.length - 1" trailing-icon="i-lucide-arrow-right" @click="go(current + 1)">
            Sonraki
          </UButton>
          <UButton v-else color="success" icon="i-lucide-flag" @click="askFinish">Sınavı bitir</UButton>
        </div>
      </section>

      <!-- Soru haritası -->
      <aside class="rounded-3xl bg-white border border-slate-200 p-4 h-fit lg:sticky lg:top-20">
        <h2 class="font-bold mb-3">Sorular</h2>
        <div class="grid grid-cols-5 gap-2">
          <template v-for="(q, i) in exam.questions" :key="q.position">
          <p v-if="exam.mixed && (i === 0 || exam.questions[i - 1]!.subject !== q.subject)"
            class="col-span-5 text-xs font-extrabold uppercase tracking-wide text-indigo-700" :class="{ 'mt-2 border-t border-slate-100 pt-2': i > 0 }">
            {{ q.subjectTitle }}
          </p>
          <button type="button"
            class="rounded-xl py-1.5 text-center border-2 transition"
            :class="[
              q.selectedIndex !== null ? 'bg-indigo-600 border-indigo-600 text-white' : 'bg-white border-slate-200 text-slate-700',
              i === current ? 'ring-2 ring-offset-2 ring-amber-400' : '',
            ]"
            :title="`Soru ${q.position}${exam.mixed ? ` · ${q.subjectTitle}` : ''} · ${formatDuration(timeOf(i))}`"
            :aria-label="`Soru ${q.position}${exam.mixed ? `, ${q.subjectTitle}` : ''}`"
            @click="go(i)">
            <div class="font-extrabold leading-tight">{{ q.position }}</div>
            <div class="text-[10px] tabular opacity-80">{{ formatDuration(timeOf(i)) }}</div>
          </button>
          </template>
        </div>
        <div class="mt-4 text-xs text-slate-500 space-y-1">
          <p><span class="inline-block size-3 rounded bg-indigo-600 align-middle mr-1" /> Cevaplandı</p>
          <p><span class="inline-block size-3 rounded border-2 border-slate-300 align-middle mr-1" /> Boş</p>
          <p>Kutucuklardaki süre o soruya harcadığın zamandır.</p>
        </div>
      </aside>
    </div>

    <UModal v-model:open="confirmOpen" title="Sınavı bitirmek istiyor musun?">
      <template #body>
        <p v-if="emptyCount > 0">
          <strong>{{ emptyCount }}</strong> soruyu boş bıraktın. Bitirirsen bu sorular boş sayılır.
        </p>
        <p v-else>Tüm soruları cevapladın. Sonucunu görmek için sınavı bitir.</p>
        <p class="mt-2 text-sm text-slate-500">Kalan süre: {{ formatDuration(remainingMs) }}</p>
      </template>
      <template #footer>
        <div class="flex justify-end gap-2 w-full">
          <UButton variant="soft" color="neutral" @click="confirmOpen = false">Devam et</UButton>
          <UButton color="success" :loading="finishing" icon="i-lucide-flag" @click="doFinish">Bitir</UButton>
        </div>
      </template>
    </UModal>
  </div>
</template>

<script setup lang="ts">
import type { ExamView } from '~/utils/types'

definePageMeta({ middleware: 'auth', layout: 'exam' })
useHead({ title: 'Sınav — sinav.im' })

const route = useRoute()
const examId = String(route.params.id)
const api = useApi()
const toast = useToast()

const exam = ref<ExamView | null>(null)
const loadError = ref('')
const current = ref(0)
const now = ref(Date.now())
const confirmOpen = ref(false)
const finishing = ref(false)

/** Sunucu saati - istemci saati; kalan süre sunucuya göre hesaplanır. */
let clockOffset = 0
/** Geçerli soru için sürenin en son kaydedildiği an (istemci saati). */
let markAt = Date.now()
let ticker: ReturnType<typeof setInterval> | undefined
let expiring = false

const finished = computed(() => exam.value?.status === 'FINISHED')
const question = computed(() => exam.value?.questions[current.value])
const remainingMs = computed(() =>
  exam.value ? Math.max(0, Date.parse(exam.value.endsAt) - (now.value + clockOffset)) : 0,
)
const elapsedPercent = computed(() =>
  exam.value ? 100 - (remainingMs.value / (exam.value.durationSeconds * 1000)) * 100 : 0,
)
const remainingClass = computed(() => {
  if (remainingMs.value < 60_000) return 'bg-rose-100 text-rose-700 animate-pulse'
  if (remainingMs.value < 5 * 60_000) return 'bg-amber-100 text-amber-700'
  return 'bg-emerald-100 text-emerald-700'
})
const answeredCount = computed(() => exam.value?.questions.filter(q => q.selectedIndex !== null).length ?? 0)
const emptyCount = computed(() => (exam.value?.questionCount ?? 0) - answeredCount.value)
const currentQuestionMs = computed(() => timeOf(current.value))

/** Bir soruya harcanan süre: kaydedilen + (geçerli soruysa) canlı geçen süre. */
function timeOf(i: number) {
  const q = exam.value?.questions[i]
  if (!q) return 0
  const live = i === current.value && !finished.value ? Math.max(0, now.value - markAt) : 0
  return q.timeSpentMs + live
}

function apply(v: ExamView) {
  exam.value = v
  clockOffset = Date.parse(v.serverTime) - Date.now()
}

/** Geçerli soruda biriken süreyi yerelde ekler ve sunucuya gönderilecek farkı döner. */
function takeDelta() {
  const t = Date.now()
  const delta = Math.max(0, t - markAt)
  markAt = t
  const q = question.value
  if (q && !finished.value) q.timeSpentMs += delta
  return delta
}

function handleResponse(v: ExamView) {
  if (v.status === 'FINISHED') apply(v)
}

async function select(i: number) {
  const q = question.value
  if (!q || finished.value) return
  const selectedIndex = q.selectedIndex === i ? null : i
  q.selectedIndex = selectedIndex
  const delta = takeDelta()
  try {
    handleResponse(await api<ExamView>(`/exams/${examId}/answers`, {
      method: 'PUT',
      body: { position: q.position, selectedIndex, timeSpentDeltaMs: delta },
    }))
  } catch (e) {
    toast.add({ title: 'Cevap kaydedilemedi', description: errorMessage(e), color: 'error' })
  }
}

function sendTime(position: number, delta: number, keepalive = false) {
  if (delta <= 0) return Promise.resolve()
  if (keepalive) {
    // Sayfa kapanırken de süre kaybolmasın
    const token = useCookie<string | null>('sinavim_token').value
    fetch(`/api/exams/${examId}/time`, {
      method: 'POST',
      keepalive: true,
      headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
      body: JSON.stringify({ position, timeSpentDeltaMs: delta }),
    }).catch(() => {})
    return Promise.resolve()
  }
  return api<ExamView>(`/exams/${examId}/time`, { method: 'POST', body: { position, timeSpentDeltaMs: delta } })
    .then(handleResponse)
    .catch(() => {})
}

function go(i: number) {
  if (!exam.value || i < 0 || i >= exam.value.questions.length || i === current.value) return
  const q = question.value
  const delta = takeDelta()
  if (q) sendTime(q.position, delta)
  current.value = i
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

function askFinish() {
  confirmOpen.value = true
}

async function doFinish() {
  finishing.value = true
  try {
    const q = question.value
    const delta = takeDelta()
    if (q) await sendTime(q.position, delta)
    apply(await api<ExamView>(`/exams/${examId}/finish`, { method: 'POST' }))
    confirmOpen.value = false
    window.scrollTo({ top: 0 })
  } catch (e) {
    toast.add({ title: 'Sınav bitirilemedi', description: errorMessage(e), color: 'error' })
  } finally {
    finishing.value = false
  }
}

async function onExpired() {
  if (expiring) return
  expiring = true
  const q = question.value
  const delta = takeDelta()
  if (q) await sendTime(q.position, delta)
  // Sunucu süre dolduktan sonra sınavı otomatik bitirir.
  for (let attempt = 0; attempt < 5 && !finished.value; attempt++) {
    try {
      apply(await api<ExamView>(`/exams/${examId}`))
    } catch { /* tekrar dene */ }
    if (!finished.value) await new Promise(r => setTimeout(r, 1500))
  }
  if (finished.value) {
    toast.add({ title: 'Süre doldu!', description: 'Sınavın otomatik olarak bitirildi.', color: 'warning', icon: 'i-lucide-alarm-clock' })
  }
  expiring = false
}

function onKey(e: KeyboardEvent) {
  if (!exam.value || finished.value || confirmOpen.value) return
  if (e.target instanceof HTMLInputElement || e.target instanceof HTMLTextAreaElement) return
  const k = e.key.toUpperCase()
  const letter = OPTION_LETTERS.indexOf(k)
  const digit = Number.parseInt(k, 10)
  if (letter >= 0 && letter < (question.value?.options.length ?? 0)) select(letter)
  else if (digit >= 1 && digit <= (question.value?.options.length ?? 0)) select(digit - 1)
  else if (e.key === 'ArrowRight') go(current.value + 1)
  else if (e.key === 'ArrowLeft') go(current.value - 1)
}

function onPageHide() {
  const q = question.value
  if (q && !finished.value) sendTime(q.position, takeDelta(), true)
}

onMounted(async () => {
  try {
    apply(await api<ExamView>(`/exams/${examId}`))
    const firstEmpty = exam.value!.questions.findIndex(q => q.selectedIndex === null)
    current.value = firstEmpty >= 0 ? firstEmpty : 0
    markAt = Date.now()
  } catch (e) {
    loadError.value = errorMessage(e, 'Sınav yüklenemedi.')
    return
  }
  ticker = setInterval(() => {
    now.value = Date.now()
    if (exam.value && !finished.value && remainingMs.value <= 0) onExpired()
  }, 250)
  window.addEventListener('keydown', onKey)
  window.addEventListener('pagehide', onPageHide)
})

onBeforeUnmount(() => {
  clearInterval(ticker)
  window.removeEventListener('keydown', onKey)
  window.removeEventListener('pagehide', onPageHide)
  onPageHide()
})
</script>
