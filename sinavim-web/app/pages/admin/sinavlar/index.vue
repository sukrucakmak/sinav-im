<template>
  <div class="space-y-4">
    <div class="flex flex-wrap items-center gap-3">
      <UInput v-model="search" icon="i-lucide-search" placeholder="Kullanıcı adına göre ara" class="w-full sm:w-72" />
      <UTabs v-model="status" :items="statusItems" :content="false" size="sm" class="w-auto" />
      <span class="ml-auto text-sm text-slate-500">{{ data ? `${nf.format(data.total)} sınav` : '' }}</span>
    </div>

    <div class="rounded-2xl bg-white border border-slate-200 overflow-hidden">
      <div class="overflow-x-auto">
        <table class="w-full text-sm">
          <thead class="bg-slate-50 text-left text-slate-500">
            <tr>
              <th class="py-3 px-4 font-semibold">Tarih</th>
              <th class="py-3 px-4 font-semibold">Üye</th>
              <th class="py-3 px-4 font-semibold">Sınıf / konu aralığı</th>
              <th class="py-3 px-4 font-semibold text-right">Soru</th>
              <th class="py-3 px-4 font-semibold">D / Y / B</th>
              <th class="py-3 px-4 font-semibold text-center">Puan</th>
              <th class="py-3 px-4 font-semibold text-right">Süre</th>
            </tr>
          </thead>
          <tbody v-if="pending && !data">
            <tr v-for="i in 6" :key="i"><td colspan="7" class="px-4 py-3"><USkeleton class="h-8" /></td></tr>
          </tbody>
          <tbody v-else-if="!data?.items.length">
            <tr><td colspan="7" class="px-4 py-10 text-center text-slate-500">Sınav bulunamadı.</td></tr>
          </tbody>
          <tbody v-else :class="{ 'opacity-60': pending }">
            <tr v-for="e in data.items" :key="e.id" class="border-t border-slate-100 hover:bg-slate-50 cursor-pointer"
              @click="navigateTo(`/admin/sinavlar/${e.id}`)">
              <td class="py-3 px-4 whitespace-nowrap text-slate-700">{{ formatDateTime(e.startedAt) }}</td>
              <td class="py-3 px-4">
                <NuxtLink :to="`/admin/uyeler/${e.userId}`" class="font-semibold text-indigo-600 hover:underline" @click.stop>{{ e.username }}</NuxtLink>
              </td>
              <td class="py-3 px-4 text-slate-700 min-w-56">
                <span class="block text-xs text-slate-500">{{ e.grade }}. sınıf {{ examSubjectLabel(e) }}</span>
                <TopicRange v-if="e.fromTopicCode && e.toTopicCode" :from="{ code: e.fromTopicCode, title: e.fromTopicTitle ?? '' }" :to="{ code: e.toTopicCode, title: e.toTopicTitle ?? '' }" layout="stacked" />
              </td>
              <td class="py-3 px-4 text-right tabular">{{ e.questionCount }}</td>
              <td class="py-3 px-4 whitespace-nowrap tabular">
                <template v-if="e.finishedAt">
                  <span class="text-emerald-600 font-semibold">{{ e.correct }}</span> /
                  <span class="text-rose-600 font-semibold">{{ e.wrong }}</span> /
                  <span class="text-slate-500">{{ e.empty }}</span>
                </template>
                <UBadge v-else color="warning" variant="subtle" size="sm">Devam ediyor</UBadge>
              </td>
              <td class="py-3 px-4 text-center">
                <span class="inline-block min-w-9 px-1.5 py-0.5 rounded-lg font-bold tabular" :class="scoreTone(e.score)">{{ e.score ?? '—' }}</span>
              </td>
              <td class="py-3 px-4 text-right tabular text-slate-600">{{ formatDuration(e.totalTimeMs) }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <div v-if="data && data.total > size" class="flex justify-center">
      <UPagination v-model:page="page" :total="data.total" :items-per-page="size" />
    </div>
  </div>
</template>

<script setup lang="ts">
import type { AdminExamRow, Page } from '~/utils/types'

definePageMeta({ layout: 'admin', middleware: 'admin' })
useHead({ title: 'Sınavlar — Yönetim' })

const route = useRoute()
const router = useRouter()
const nf = new Intl.NumberFormat('tr-TR')
const size = 25

const statusItems = [
  { label: 'Tümü', value: 'ALL' },
  { label: 'Tamamlanan', value: 'FINISHED' },
  { label: 'Devam eden', value: 'IN_PROGRESS' },
]

const search = ref(String(route.query.q ?? ''))
const q = ref(search.value)
let debounce: ReturnType<typeof setTimeout> | undefined
watch(search, (v) => {
  clearTimeout(debounce)
  debounce = setTimeout(() => { q.value = v.trim() }, 300)
})
const status = ref(String(route.query.status ?? 'ALL'))
const page = ref(Number(route.query.page ?? 1))

watch([q, status], () => { page.value = 1 })
watch([q, status, page], () => {
  router.replace({ query: { q: q.value || undefined, status: status.value !== 'ALL' ? status.value : undefined, page: page.value > 1 ? page.value : undefined } })
})

const { data, pending } = await useAsyncData('admin-exams',
  () => useApi()<Page<AdminExamRow>>('/admin/exams', {
    query: { q: q.value, status: status.value, page: page.value - 1, size },
  }),
  { watch: [q, status, page] })
</script>
