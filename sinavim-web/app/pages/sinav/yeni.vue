<template>
  <div class="max-w-3xl mx-auto px-4 py-10">
    <h1 class="text-3xl font-extrabold">Yeni sınav</h1>
    <p class="text-slate-500 mt-1">Sınıfını, dersini ve gördüğün konu aralığını seç, sınavın hazırlansın.</p>

    <div class="mt-8 space-y-8">
      <section>
        <h2 class="font-bold mb-3">1. Sınıf</h2>
        <UAlert v-if="coursesError" color="error" variant="soft" title="Dersler yüklenemedi. Sayfayı yenileyin." />
        <div v-else class="grid grid-cols-2 gap-3">
          <button v-for="g in grades" :key="g.grade" type="button" :disabled="!g.active" :aria-pressed="grade === g.grade"
            class="rounded-2xl border-2 p-4 text-left transition disabled:opacity-60 disabled:cursor-not-allowed"
            :class="grade === g.grade ? 'border-indigo-500 bg-indigo-50' : 'border-slate-200 bg-white hover:border-indigo-300'"
            @click="grade = g.grade">
            <div class="text-2xl font-extrabold">{{ g.grade }}. sınıf</div>
            <div class="text-sm text-slate-500">{{ g.active ? g.subjects : 'Yakında' }}</div>
          </button>
        </div>
      </section>

      <section>
        <h2 class="font-bold mb-3">2. Ders</h2>
        <div class="grid grid-cols-2 sm:grid-cols-3 gap-3">
          <button v-for="c in gradeCourses" :key="c.subject" type="button" :disabled="!c.available"
            :aria-pressed="subject === c.subject"
            class="min-h-11 rounded-2xl border-2 p-4 text-left transition disabled:opacity-60 disabled:cursor-not-allowed"
            :class="subject === c.subject ? 'border-indigo-500 bg-indigo-50' : 'border-slate-200 bg-white enabled:hover:border-indigo-300'"
            @click="subject = c.subject">
            <div class="text-lg font-extrabold leading-tight">{{ c.subjectTitle }}</div>
            <div class="mt-1 text-sm text-slate-500">
              {{ c.available ? `${c.topicCount} konu · ${c.questionCount} soru` : 'Yakında' }}
            </div>
          </button>
        </div>
      </section>

      <section>
        <h2 class="font-bold mb-3">3. Konu aralığı <span v-if="currentCourse" class="font-normal text-slate-500">({{ currentCourse.subjectTitle }})</span></h2>
        <UAlert v-if="courseError" color="error" variant="soft" :title="courseError" />
        <div v-else-if="pending && !course" class="rounded-2xl bg-white border border-slate-200 p-6 text-center text-slate-500">
          Konular yükleniyor…
        </div>
        <TopicRangePicker v-else-if="course" v-model:from="fromId" v-model:to="toId" :themes="course.themes" />
      </section>

      <section>
        <h2 class="font-bold mb-3">4. Soru sayısı</h2>
        <div class="grid grid-cols-2 gap-3">
          <button v-for="c in [10, 20]" :key="c" type="button"
            class="rounded-2xl border-2 p-4 text-left transition"
            :class="count === c ? 'border-indigo-500 bg-indigo-50' : 'border-slate-200 bg-white hover:border-indigo-300'"
            @click="count = c">
            <div class="text-2xl font-extrabold">{{ c }} soru</div>
            <div class="text-sm text-slate-500">{{ c * 1.5 }} dakika</div>
          </button>
        </div>
      </section>

      <UAlert v-if="error" color="error" variant="soft" :title="error" icon="i-lucide-circle-alert" />
      <UButton size="xl" block icon="i-lucide-play" :loading="starting" :disabled="!canStart" @click="start">
        Sınavı başlat
      </UButton>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { CourseSummary, CourseView, ExamView, TopicView } from '~/utils/types'

definePageMeta({ middleware: 'auth' })
useHead({ title: 'Yeni sınav — sinav.im' })

const { data: courses, error: coursesError } = await useAsyncData('courses',
  () => useApi()<CourseSummary[]>('/curriculum/courses'))
const grades = computed(() => {
  const list = courses.value ?? []
  return [...new Set(list.map(c => c.grade))].map((g) => {
    const open = list.filter(c => c.grade === g && c.available)
    return { grade: g, active: open.length > 0, subjects: open.map(c => c.subjectTitle).join(', ') }
  })
})
const cookieOpts = { maxAge: 60 * 60 * 24 * 365, sameSite: 'lax' as const }
/** Seçilen sınıf ve ders hatırlanır; bir sonraki sınavda aynılarıyla açılır. */
const gradeCookie = useCookie<number>('sinavim_grade', { default: () => 3, ...cookieOpts })
const subjectCookie = useCookie<string>('sinavim_subject', { default: () => 'MATEMATIK', ...cookieOpts })
const firstActive = () => grades.value.find(g => g.active)?.grade ?? 3
const grade = ref(grades.value.some(g => g.active && g.grade === Number(gradeCookie.value)) ? Number(gradeCookie.value) : firstActive())
const gradeCourses = computed(() => (courses.value ?? []).filter(c => c.grade === grade.value))
/** Hatırlanan ders bu sınıfta yoksa ilk açık ders seçilir */
function pickSubject(preferred?: string) {
  const open = gradeCourses.value.filter(c => c.available)
  return open.find(c => c.subject === preferred)?.subject ?? open[0]?.subject ?? 'MATEMATIK'
}
const subject = ref(pickSubject(subjectCookie.value))
const currentCourse = computed(() => gradeCourses.value.find(c => c.subject === subject.value))
const count = ref(10)
const fromId = ref<number | undefined>()
const toId = ref<number | undefined>()
const starting = ref(false)
const error = ref('')

const { data: course, pending, error: fetchErr } = await useAsyncData(
  () => `course-${grade.value}-${subject.value}`,
  () => useApi()<CourseView>('/curriculum', { query: { grade: grade.value, subject: subject.value } }),
  { watch: [grade, subject] },
)
// Sınıf ya da ders değişince konu kimlikleri değişir: seçimi sıfırla.
watch(grade, (g) => {
  gradeCookie.value = g
  subject.value = pickSubject(subject.value)
})
watch(subject, s => { subjectCookie.value = s })
watch([grade, subject], () => {
  fromId.value = undefined
  toId.value = undefined
})
const courseError = computed(() => (fetchErr.value ? 'Konular yüklenemedi. Sayfayı yenileyin.' : ''))

const allTopics = computed<TopicView[]>(() => course.value?.themes.flatMap(t => t.topics) ?? [])

const fromTopic = computed(() => allTopics.value.find(t => t.id === fromId.value))

const selectedTopics = computed(() => {
  const from = fromTopic.value
  const to = allTopics.value.find(t => t.id === toId.value)
  if (!from || !to) return []
  return allTopics.value.filter(t => t.sortOrder >= from.sortOrder && t.sortOrder <= to.sortOrder)
})
const availableQuestions = computed(() => selectedTopics.value.reduce((s, t) => s + t.questionCount, 0))
const canStart = computed(() => selectedTopics.value.length > 0 && availableQuestions.value >= count.value)

watch([availableQuestions, count], () => {
  error.value = selectedTopics.value.length && availableQuestions.value < count.value
    ? `Seçtiğin konularda ${availableQuestions.value} soru var; aralığı genişlet ya da daha az soru seç.`
    : ''
})

async function start() {
  error.value = ''
  starting.value = true
  try {
    const exam = await useApi()<ExamView>('/exams', {
      method: 'POST',
      body: { fromTopicId: fromId.value, toTopicId: toId.value, questionCount: count.value },
    })
    await navigateTo(`/sinav/${exam.id}`)
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    starting.value = false
  }
}
</script>
