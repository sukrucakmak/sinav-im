<template>
  <div class="max-w-3xl mx-auto px-4 py-10">
    <div class="flex items-center justify-between gap-4">
      <h1 class="text-3xl font-extrabold">Sınavlarım</h1>
      <UButton to="/sinav/yeni" icon="i-lucide-plus">Yeni sınav</UButton>
    </div>

    <div v-if="pending" class="mt-8 space-y-3">
      <USkeleton v-for="i in 3" :key="i" class="h-24 rounded-2xl" />
    </div>
    <div v-else-if="!exams?.length" class="mt-10 text-center text-slate-500">
      <UIcon name="i-lucide-clipboard-list" class="size-12 text-slate-300" />
      <p class="mt-2">Henüz bir sınava girmedin.</p>
    </div>
    <ul v-else class="mt-8 space-y-3">
      <li v-for="e in exams" :key="e.id">
        <NuxtLink :to="`/sinav/${e.id}`"
          class="flex items-center gap-4 rounded-2xl bg-white border border-slate-200 p-4 hover:border-indigo-300 transition">
          <div class="size-16 shrink-0 rounded-2xl grid place-items-center font-extrabold text-xl"
            :class="scoreClass(e)">
            {{ e.result ? e.result.score : '…' }}
          </div>
          <div class="min-w-0 flex-1">
            <p class="font-bold">
              {{ e.grade }}. sınıf {{ examSubjectLabel(e) }} · {{ e.questionCount }} soru
              <UBadge v-if="e.status === 'IN_PROGRESS'" color="warning" variant="subtle" class="ml-1">Devam ediyor</UBadge>
            </p>
            <p class="text-sm text-slate-600 mt-0.5">
              <TopicRange v-if="e.fromTopic && e.toTopic" :from="e.fromTopic" :to="e.toTopic" />
              <span v-else>{{ e.parts.map(p => `${p.subjectTitle} ${p.questionCount}`).join(' · ') }}</span>
            </p>
            <p class="text-xs text-slate-500 mt-0.5">{{ formatDateTime(e.startedAt) }}</p>
            <p v-if="e.result" class="text-sm mt-0.5">
              <span class="text-emerald-600 font-semibold">{{ e.result.correct }} doğru</span> ·
              <span class="text-rose-600 font-semibold">{{ e.result.wrong }} yanlış</span> ·
              <span class="text-slate-500">{{ e.result.empty }} boş</span>
            </p>
          </div>
          <UIcon name="i-lucide-chevron-right" class="size-5 text-slate-400" />
        </NuxtLink>
      </li>
    </ul>
  </div>
</template>

<script setup lang="ts">
import type { ExamSummary } from '~/utils/types'

definePageMeta({ middleware: 'auth' })
useHead({ title: 'Sınavlarım — sinav.im' })

const { data: exams, pending } = await useAsyncData('my-exams', () => useApi()<ExamSummary[]>('/exams'))

function scoreClass(e: ExamSummary) {
  if (!e.result) return 'bg-amber-100 text-amber-700'
  if (e.result.score >= 85) return 'bg-emerald-100 text-emerald-700'
  if (e.result.score >= 50) return 'bg-indigo-100 text-indigo-700'
  return 'bg-rose-100 text-rose-700'
}
</script>
