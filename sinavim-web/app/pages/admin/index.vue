<template>
  <div v-if="data" class="space-y-6">
    <section class="grid grid-cols-2 xl:grid-cols-4 gap-4">
      <AdminStatTile label="Toplam üye" icon="i-lucide-users" :value="fmt(t.users)"
        :hint="`Son 7 gün +${t.usersLast7d} · son 30 gün +${t.usersLast30d}`" />
      <AdminStatTile label="Aktif üye (7 gün)" icon="i-lucide-activity" :value="fmt(t.activeUsersLast7d)"
        :hint="`Son 7 günde en az bir sınava giren · ${t.googleUsers} üye Google ile bağlı`" />
      <AdminStatTile label="Toplam sınav" icon="i-lucide-clipboard-list" :value="fmt(t.exams)"
        :hint="`${fmt(t.finishedExams)} tamamlandı · son 7 gün ${t.examsLast7d}`" />
      <AdminStatTile label="Ortalama puan" icon="i-lucide-target" :value="t.avgScore ?? '—'"
        :hint="`${fmt(t.answeredQuestions)} soru cevaplandı · soru başına ${formatDuration(t.avgMsPerQuestion)}`" />
    </section>

    <section class="grid lg:grid-cols-2 gap-4">
      <div class="rounded-2xl bg-white border border-slate-200 p-5">
        <AdminBarChart title="Yeni üyeler" :summary="`Son 30 gün: ${sum('signups')}`" unit="üye"
          :points="dailyPoints('signups')" :tick-every="7" />
      </div>
      <div class="rounded-2xl bg-white border border-slate-200 p-5">
        <AdminBarChart title="Başlatılan sınavlar" :summary="`Son 30 gün: ${sum('exams')}`" unit="sınav"
          :points="dailyPoints('exams')" :tick-every="7" />
      </div>
    </section>

    <section class="grid lg:grid-cols-3 gap-4">
      <div class="rounded-2xl bg-white border border-slate-200 p-5">
        <AdminBarChart title="Puan dağılımı" :summary="`${fmt(t.finishedExams)} sınav`" unit="sınav"
          :points="data.scores.map(s => ({ key: s.label, label: `${s.label} puan`, tick: s.label, value: s.count }))"
          :height="180" />
      </div>
      <div class="lg:col-span-2 rounded-2xl bg-white border border-slate-200 p-5">
        <div class="flex items-baseline justify-between mb-2">
          <h2 class="font-bold text-slate-800">Konulara göre başarı</h2>
          <span class="text-sm text-slate-500">En zorlanılan konular üstte</span>
        </div>
        <div class="max-h-96 overflow-y-auto pr-2">
          <AdminTopicTable :topics="data.topics" />
        </div>
      </div>
    </section>

    <section class="grid lg:grid-cols-2 gap-4">
      <div class="rounded-2xl bg-white border border-slate-200 p-5">
        <div class="flex items-center justify-between mb-2">
          <h2 class="font-bold text-slate-800">Son katılan üyeler</h2>
          <UButton to="/admin/uyeler" variant="link" size="sm" trailing-icon="i-lucide-arrow-right">Tümü</UButton>
        </div>
        <ul class="divide-y divide-slate-100">
          <li v-for="u in data.recentUsers" :key="u.id">
            <NuxtLink :to="`/admin/uyeler/${u.id}`" class="flex items-center gap-3 py-2.5 hover:bg-slate-50 -mx-2 px-2 rounded-lg">
              <UAvatar :alt="u.displayName || u.username" size="sm" />
              <div class="min-w-0 flex-1">
                <p class="font-semibold text-slate-800 truncate">{{ u.username }}</p>
                <p class="text-xs text-slate-500 truncate">{{ u.email }}</p>
              </div>
              <span class="text-xs text-slate-500 whitespace-nowrap" :title="formatDateTime(u.createdAt)">{{ formatRelative(u.createdAt) }}</span>
            </NuxtLink>
          </li>
        </ul>
      </div>
      <div class="rounded-2xl bg-white border border-slate-200 p-5">
        <div class="flex items-center justify-between mb-2">
          <h2 class="font-bold text-slate-800">En çok sınava girenler</h2>
          <UButton to="/admin/uyeler?sort=examCount" variant="link" size="sm" trailing-icon="i-lucide-arrow-right">Tümü</UButton>
        </div>
        <p v-if="!data.topUsers.length" class="py-6 text-center text-sm text-slate-500">Henüz sınav yok.</p>
        <ul class="divide-y divide-slate-100">
          <li v-for="u in data.topUsers" :key="u.id">
            <NuxtLink :to="`/admin/uyeler/${u.id}`" class="flex items-center gap-3 py-2.5 hover:bg-slate-50 -mx-2 px-2 rounded-lg">
              <UAvatar :alt="u.displayName || u.username" size="sm" />
              <div class="min-w-0 flex-1">
                <p class="font-semibold text-slate-800 truncate">{{ u.username }}</p>
                <p class="text-xs text-slate-500">{{ u.examCount }} sınav · {{ u.finishedCount }} tamamlandı</p>
              </div>
              <span class="size-9 rounded-xl grid place-items-center text-sm font-extrabold" :class="scoreTone(u.avgScore)"
                title="Ortalama puan">{{ u.avgScore ?? '—' }}</span>
            </NuxtLink>
          </li>
        </ul>
      </div>
    </section>
  </div>
  <div v-else-if="error" class="rounded-2xl bg-rose-50 text-rose-700 p-6">{{ errorMessage(error) }}</div>
  <div v-else class="grid grid-cols-2 xl:grid-cols-4 gap-4">
    <USkeleton v-for="i in 8" :key="i" class="h-28 rounded-2xl" />
  </div>
</template>

<script setup lang="ts">
import type { AdminOverview, DailyPoint } from '~/utils/types'

definePageMeta({ layout: 'admin', middleware: 'admin' })
useHead({ title: 'Yönetim — sinav.im' })

const { data, error } = await useAsyncData('admin-overview', () => useApi()<AdminOverview>('/admin/overview'))
const t = computed(() => data.value!.totals)

const nf = new Intl.NumberFormat('tr-TR')
const fmt = (n: number) => nf.format(n)

function dailyPoints(key: 'signups' | 'exams') {
  return (data.value?.daily ?? []).map((d: DailyPoint) => {
    const date = new Date(`${d.date}T12:00:00Z`)
    return {
      key: d.date,
      label: date.toLocaleDateString('tr-TR', { day: 'numeric', month: 'long', weekday: 'short', timeZone: TIME_ZONE }),
      tick: date.toLocaleDateString('tr-TR', { day: 'numeric', month: 'short', timeZone: TIME_ZONE }),
      value: d[key],
    }
  })
}
function sum(key: 'signups' | 'exams') {
  return (data.value?.daily ?? []).reduce((s, d) => s + d[key], 0)
}
</script>
