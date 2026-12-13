<template>
  <div class="max-w-3xl mx-auto px-4 py-10">
    <h1 class="text-3xl font-extrabold">Yeni sınav</h1>
    <p class="text-slate-500 mt-1">Sınıfını ve gördüğün konu aralığını seç, sınavın hazırlansın.</p>

    <div class="mt-8 space-y-8">
      <section>
        <h2 class="font-bold mb-3">1. Sınıf</h2>
        <div class="grid grid-cols-2 gap-3">
          <button v-for="g in grades" :key="g.grade" type="button" :disabled="!g.active"
            class="rounded-2xl border-2 p-4 text-left transition disabled:opacity-60 disabled:cursor-not-allowed"
            :class="grade === g.grade ? 'border-indigo-500 bg-indigo-50' : 'border-slate-200 bg-white hover:border-indigo-300'"
            @click="grade = g.grade">
            <div class="text-2xl font-extrabold">{{ g.grade }}. sınıf</div>
            <div class="text-sm text-slate-500">{{ g.active ? 'Matematik' : 'Yakında' }}</div>
          </button>
        </div>
      </section>

      <section>
        <h2 class="font-bold mb-3">2. Konu aralığı <span class="font-normal text-slate-500">(Matematik)</span></h2>
        <UAlert v-if="courseError" color="error" variant="soft" :title="courseError" />
        <div v-else class="grid sm:grid-cols-2 gap-4">
          <UFormField label="Hangi konudan">
            <USelect v-model="fromId" :items="topicItems" placeholder="Başlangıç konusu" class="w-full" size="lg"
              :loading="pending" :ui="{ content: 'max-h-96' }" />
          </UFormField>
          <UFormField label="Hangi konuya kadar">
            <USelect v-model="toId" :items="toItems" placeholder="Bitiş konusu" class="w-full" size="lg"
              :loading="pending" :ui="{ content: 'max-h-96' }" />
          </UFormField>
        </div>
        <div v-if="selectedTopics.length" class="mt-4 rounded-xl bg-white border border-slate-200 p-4">
          <p class="text-sm font-semibold text-slate-600">
            Seçilen aralık: {{ selectedTopics.length }} konu · {{ availableQuestions }} soru
          </p>
          <ul class="mt-2 flex flex-wrap gap-1.5">
            <li v-for="t in selectedTopics" :key="t.id">
              <UBadge color="neutral" variant="subtle" :title="t.title">{{ t.code }}</UBadge>
            </li>
          </ul>
        </div>
      </section>

      <section>
        <h2 class="font-bold mb-3">3. Soru sayısı</h2>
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
import type { CourseView, ExamView, TopicView } from '~/utils/types'

definePageMeta({ middleware: 'auth' })
useHead({ title: 'Yeni sınav — sinav.im' })

const grades = [
  { grade: 3, active: true },
  { grade: 4, active: true },
]
/** Seçilen sınıf hatırlanır; bir sonraki sınavda aynı sınıfla açılır. */
const gradeCookie = useCookie<number>('sinavim_grade', { default: () => 3, maxAge: 60 * 60 * 24 * 365, sameSite: 'lax' })
const grade = ref(grades.some(g => g.active && g.grade === Number(gradeCookie.value)) ? Number(gradeCookie.value) : 3)
const count = ref(10)
const fromId = ref<number | undefined>()
const toId = ref<number | undefined>()
const starting = ref(false)
const error = ref('')

const { data: course, pending, error: fetchErr } = await useAsyncData(
  () => `course-${grade.value}`,
  () => useApi()<CourseView>('/curriculum', { query: { grade: grade.value, subject: 'MATEMATIK' } }),
  { watch: [grade] },
)
// Sınıf değişince konu kimlikleri değişir: seçimi sıfırla.
watch(grade, (g) => {
  gradeCookie.value = g
  fromId.value = undefined
  toId.value = undefined
})
const courseError = computed(() => (fetchErr.value ? 'Konular yüklenemedi. Sayfayı yenileyin.' : ''))

const allTopics = computed<TopicView[]>(() => course.value?.themes.flatMap(t => t.topics) ?? [])

function itemsFor(minOrder = 0) {
  return (course.value?.themes ?? []).map(th => [
    { type: 'label' as const, label: `${th.order}. Tema: ${th.title}` },
    ...th.topics
      .filter(t => t.sortOrder >= minOrder)
      .map(t => ({ label: `${t.code} · ${t.title}`, value: t.id })),
  ]).filter(group => group.length > 1)
}
const topicItems = computed(() => itemsFor())
const fromTopic = computed(() => allTopics.value.find(t => t.id === fromId.value))
const toItems = computed(() => itemsFor(fromTopic.value?.sortOrder ?? 0))

watch(fromId, () => {
  const to = allTopics.value.find(t => t.id === toId.value)
  if (fromTopic.value && (!to || to.sortOrder < fromTopic.value.sortOrder)) {
    toId.value = fromTopic.value.id
  }
})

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
    ? `Bu aralıkta ${availableQuestions.value} soru var; aralığı genişlet ya da 10 soru seç.`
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
