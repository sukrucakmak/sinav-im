<template>
  <div v-if="data" class="space-y-6">
    <UButton to="/admin/uyeler" variant="link" color="neutral" icon="i-lucide-arrow-left" class="px-0">Üyeler</UButton>

    <section class="rounded-2xl bg-white border border-slate-200 p-5 flex flex-wrap items-center gap-5">
      <UAvatar :alt="u.displayName || u.username" size="3xl" />
      <div class="min-w-0 flex-1">
        <h1 class="text-2xl font-extrabold text-slate-900">{{ u.username }}</h1>
        <p class="text-slate-500">{{ u.email }}<template v-if="u.displayName && u.displayName !== u.username"> · {{ u.displayName }}</template></p>
        <div class="mt-2"><AdminUserBadges :user="u" /></div>
      </div>
      <dl class="grid grid-cols-2 gap-x-8 gap-y-1 text-sm">
        <dt class="text-slate-500">Üyelik</dt>
        <dd class="font-semibold text-slate-800">{{ formatDateTime(u.createdAt) }}</dd>
        <dt class="text-slate-500">Son giriş</dt>
        <dd class="font-semibold text-slate-800" :title="u.lastLoginAt ? formatDateTime(u.lastLoginAt) : ''">{{ formatRelative(u.lastLoginAt) }}</dd>
        <dt class="text-slate-500">Son sınav</dt>
        <dd class="font-semibold text-slate-800" :title="u.lastExamAt ? formatDateTime(u.lastExamAt) : ''">{{ formatRelative(u.lastExamAt) }}</dd>
      </dl>
    </section>

    <section class="grid grid-cols-2 xl:grid-cols-4 gap-4">
      <AdminStatTile label="Sınav" icon="i-lucide-clipboard-list" :value="u.examCount"
        :hint="u.examCount === u.finishedCount ? 'Hepsi tamamlandı' : `${u.examCount - u.finishedCount} devam ediyor`" />
      <AdminStatTile label="Ortalama puan" icon="i-lucide-target" :value="u.avgScore ?? '—'" :hint="u.bestScore !== null ? `En iyi: ${u.bestScore}` : undefined" />
      <AdminStatTile label="Doğru / Yanlış / Boş" icon="i-lucide-list-checks" :value="`${totals.correct} / ${totals.wrong} / ${totals.empty}`"
        :hint="`${totals.correct + totals.wrong + totals.empty} soru`" />
      <AdminStatTile label="Toplam süre" icon="i-lucide-timer" :value="u.totalTimeMs ? formatDuration(u.totalTimeMs) : '—'"
        :hint="perQuestion ? `Soru başına ${formatDuration(perQuestion)}` : undefined" />
    </section>

    <section class="grid lg:grid-cols-5 gap-4">
      <div class="lg:col-span-2 rounded-2xl bg-white border border-slate-200 p-5">
        <AdminBarChart v-if="trend.length" title="Puan gelişimi" :summary="`Son ${trend.length} sınav`" unit="puan" :points="trend" :max="100"
          :height="180" :tick-every="trend.length > 10 ? 5 : 0" />
        <p v-else class="py-10 text-center text-sm text-slate-500">Tamamlanmış sınav yok.</p>
      </div>
      <div class="lg:col-span-3 rounded-2xl bg-white border border-slate-200 p-5">
        <h2 class="font-bold text-slate-800 mb-2">Konulara göre başarı</h2>
        <div class="max-h-80 overflow-y-auto pr-2"><AdminTopicTable :topics="data.topics" /></div>
      </div>
    </section>

    <section class="rounded-2xl bg-white border border-slate-200 overflow-hidden">
      <h2 class="font-bold text-slate-800 px-5 pt-5 pb-3">Sınavlar</h2>
      <p v-if="!data.exams.length" class="px-5 pb-8 text-sm text-slate-500">Bu üye henüz sınava girmedi.</p>
      <div v-else class="overflow-x-auto">
        <table class="w-full text-sm">
          <thead class="bg-slate-50 text-left text-slate-500">
            <tr>
              <th class="py-2.5 px-5 font-semibold">Tarih</th>
              <th class="py-2.5 px-4 font-semibold">Konu aralığı</th>
              <th class="py-2.5 px-4 font-semibold text-right">Soru</th>
              <th class="py-2.5 px-4 font-semibold">D / Y / B</th>
              <th class="py-2.5 px-4 font-semibold text-center">Puan</th>
              <th class="py-2.5 px-5" />
            </tr>
          </thead>
          <tbody>
            <tr v-for="e in data.exams" :key="e.id" class="border-t border-slate-100 hover:bg-slate-50 cursor-pointer"
              @click="navigateTo(`/admin/sinavlar/${e.id}`)">
              <td class="py-2.5 px-5 whitespace-nowrap text-slate-700">{{ formatDateTime(e.startedAt) }}</td>
              <td class="py-2.5 px-4 text-slate-700 min-w-56">
                <span class="block text-xs text-slate-500">{{ e.grade }}. sınıf {{ examSubjectLabel(e) }}</span>
                <TopicRange v-if="e.fromTopic && e.toTopic" :from="e.fromTopic" :to="e.toTopic" layout="stacked" />
                <span v-else class="block text-xs text-slate-500">{{ e.parts.map(p => `${p.subjectTitle} ${p.questionCount}`).join(' · ') }}</span>
              </td>
              <td class="py-2.5 px-4 text-right tabular">{{ e.questionCount }}</td>
              <td class="py-2.5 px-4 whitespace-nowrap tabular">
                <template v-if="e.result">
                  <span class="text-emerald-600 font-semibold">{{ e.result.correct }}</span> /
                  <span class="text-rose-600 font-semibold">{{ e.result.wrong }}</span> /
                  <span class="text-slate-500">{{ e.result.empty }}</span>
                </template>
                <UBadge v-else color="warning" variant="subtle" size="sm">Devam ediyor</UBadge>
              </td>
              <td class="py-2.5 px-4 text-center">
                <span class="inline-block min-w-9 px-1.5 py-0.5 rounded-lg font-bold tabular" :class="scoreTone(e.result?.score)">{{ e.result?.score ?? '—' }}</span>
              </td>
              <td class="py-2.5 px-5 text-right"><UIcon name="i-lucide-chevron-right" class="size-4 text-slate-400" /></td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
  <div v-else-if="error" class="rounded-2xl bg-rose-50 text-rose-700 p-6">{{ errorMessage(error, 'Üye bulunamadı.') }}</div>
  <div v-else class="space-y-4">
    <USkeleton class="h-28 rounded-2xl" />
    <USkeleton class="h-64 rounded-2xl" />
  </div>
</template>

<script setup lang="ts">
import type { AdminUserDetail } from '~/utils/types'

definePageMeta({ layout: 'admin', middleware: 'admin' })

const route = useRoute()
const { data, error } = await useAsyncData(`admin-user-${route.params.id}`,
  () => useApi()<AdminUserDetail>(`/admin/users/${route.params.id}`))
useHead({ title: () => `${data.value?.user.username ?? 'Üye'} — Yönetim` })

const u = computed(() => data.value!.user)
const totals = computed(() => (data.value?.exams ?? []).reduce((acc, e) => {
  if (e.result) {
    acc.correct += e.result.correct
    acc.wrong += e.result.wrong
    acc.empty += e.result.empty
  }
  return acc
}, { correct: 0, wrong: 0, empty: 0 }))
const perQuestion = computed(() => {
  const n = totals.value.correct + totals.value.wrong + totals.value.empty
  return n ? u.value.totalTimeMs / n : 0
})
/** Eskiden yeniye, en fazla son 20 tamamlanmış sınav. */
const trend = computed(() => (data.value?.exams ?? [])
  .filter(e => e.result)
  .slice(0, 20)
  .reverse()
  .map((e, i) => ({
    key: String(e.id),
    label: `${formatDateTime(e.startedAt)} · ${e.questionCount} soru`,
    tick: String(i + 1),
    value: e.result!.score,
  })))
</script>
