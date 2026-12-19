<template>
  <div class="max-w-3xl mx-auto px-4 py-8">
    <section class="rounded-3xl bg-white border border-slate-200 p-6 sm:p-8 shadow-sm text-center">
      <p class="text-slate-500 font-semibold">{{ exam.grade }}. sınıf Matematik · {{ exam.questionCount }} soru</p>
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
      <p class="mt-3 text-sm text-slate-600">
        <span class="text-slate-500">Konu aralığı:</span> <TopicRange :from="exam.fromTopic" :to="exam.toTopic" class="justify-center" />
      </p>
      <p class="mt-1 text-xs text-slate-400">{{ formatDateTime(exam.startedAt) }}</p>
      <div v-if="!readonly" class="mt-6 flex flex-wrap justify-center gap-3">
        <UButton icon="i-lucide-rotate-ccw" :loading="retrying" @click="retry">Aynı konulardan yeni sınav</UButton>
        <UButton to="/sinav/yeni" variant="outline" icon="i-lucide-list-checks">Farklı konu seç</UButton>
      </div>
    </section>

    <h2 class="mt-10 mb-4 text-xl font-extrabold">Soruların çözümleri</h2>
    <ol class="space-y-4">
      <li v-for="q in exam.questions" :key="q.position" class="rounded-3xl bg-white border-2 p-5" :class="borderOf(q)">
        <div class="flex flex-wrap items-center gap-2 mb-3">
          <span class="font-extrabold">Soru {{ q.position }}</span>
          <UBadge :color="badgeColor(q)" variant="subtle">{{ statusText(q) }}</UBadge>
          <TopicLabel :code="q.topicCode" :title="q.topicTitle" tone="outline" />
          <span class="ml-auto text-sm text-slate-500 tabular" title="Bu soruya harcanan süre">
            <UIcon name="i-lucide-hourglass" class="align-middle" /> {{ formatDuration(q.timeSpentMs) }}
          </span>
        </div>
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
      body: { fromTopicId: props.exam.fromTopic.id, toTopicId: props.exam.toTopic.id, questionCount: props.exam.questionCount },
    })
    await navigateTo(`/sinav/${exam.id}`)
  } catch (e) {
    useToast().add({ title: 'Sınav oluşturulamadı', description: errorMessage(e), color: 'error' })
  } finally {
    retrying.value = false
  }
}
</script>
