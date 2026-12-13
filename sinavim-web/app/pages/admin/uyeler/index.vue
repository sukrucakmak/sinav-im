<template>
  <div class="space-y-4">
    <div class="flex flex-wrap items-center gap-3">
      <UInput v-model="search" icon="i-lucide-search" placeholder="Kullanıcı adı, e-posta veya ad ara" class="w-full sm:w-80" />
      <USelect v-model="sort" :items="sortItems" class="w-48" aria-label="Sıralama" />
      <UButton color="neutral" variant="outline" :icon="dir === 'desc' ? 'i-lucide-arrow-down-wide-narrow' : 'i-lucide-arrow-up-narrow-wide'"
        :aria-label="dir === 'desc' ? 'Azalan' : 'Artan'" @click="dir = dir === 'desc' ? 'asc' : 'desc'" />
      <span class="ml-auto text-sm text-slate-500">{{ data ? `${nf.format(data.total)} üye` : '' }}</span>
    </div>

    <div class="rounded-2xl bg-white border border-slate-200 overflow-hidden">
      <div class="overflow-x-auto">
        <table class="w-full text-sm">
          <thead class="bg-slate-50 text-left text-slate-500">
            <tr>
              <th class="py-3 px-4 font-semibold">Üye</th>
              <th class="py-3 px-4 font-semibold whitespace-nowrap">Üyelik</th>
              <th class="py-3 px-4 font-semibold whitespace-nowrap">Son giriş</th>
              <th class="py-3 px-4 font-semibold text-right">Sınav</th>
              <th class="py-3 px-4 font-semibold text-center whitespace-nowrap">Ort. / En iyi</th>
              <th class="py-3 px-4 font-semibold whitespace-nowrap">Son sınav</th>
              <th class="py-3 px-4 font-semibold text-right whitespace-nowrap">Toplam süre</th>
            </tr>
          </thead>
          <tbody v-if="pending && !data">
            <tr v-for="i in 6" :key="i"><td colspan="7" class="px-4 py-3"><USkeleton class="h-8" /></td></tr>
          </tbody>
          <tbody v-else-if="!data?.items.length">
            <tr><td colspan="7" class="px-4 py-10 text-center text-slate-500">Aramaya uyan üye yok.</td></tr>
          </tbody>
          <tbody v-else :class="{ 'opacity-60': pending }">
            <tr v-for="u in data.items" :key="u.id" class="border-t border-slate-100 hover:bg-slate-50 cursor-pointer"
              @click="navigateTo(`/admin/uyeler/${u.id}`)">
              <td class="py-3 px-4">
                <NuxtLink :to="`/admin/uyeler/${u.id}`" class="flex items-center gap-3" @click.stop>
                  <UAvatar :alt="u.displayName || u.username" size="sm" />
                  <div class="min-w-0">
                    <p class="font-semibold text-slate-800 flex items-center gap-2">
                      {{ u.username }}
                      <UIcon v-if="u.role === 'ADMIN'" name="i-lucide-shield-check" class="size-4 text-indigo-500" title="Yönetici" />
                    </p>
                    <p class="text-xs text-slate-500 truncate max-w-56">{{ u.email }}</p>
                  </div>
                </NuxtLink>
              </td>
              <td class="py-3 px-4 whitespace-nowrap text-slate-600" :title="formatDateTime(u.createdAt)">{{ formatDate(u.createdAt) }}</td>
              <td class="py-3 px-4 whitespace-nowrap text-slate-600" :title="u.lastLoginAt ? formatDateTime(u.lastLoginAt) : ''">{{ formatRelative(u.lastLoginAt) }}</td>
              <td class="py-3 px-4 text-right tabular">
                <span class="font-semibold text-slate-800">{{ u.examCount }}</span>
                <span v-if="u.examCount !== u.finishedCount" class="block text-xs text-amber-600 whitespace-nowrap">{{ u.examCount - u.finishedCount }} devam ediyor</span>
              </td>
              <td class="py-3 px-4">
                <div class="flex items-center justify-center gap-1.5">
                  <span class="min-w-9 px-1.5 py-0.5 rounded-lg text-center font-bold tabular" :class="scoreTone(u.avgScore)" title="Ortalama puan">{{ u.avgScore ?? '—' }}</span>
                  <span class="text-slate-400 tabular" title="En iyi puan">{{ u.bestScore ?? '' }}</span>
                </div>
              </td>
              <td class="py-3 px-4 whitespace-nowrap text-slate-600" :title="u.lastExamAt ? formatDateTime(u.lastExamAt) : ''">{{ formatRelative(u.lastExamAt) }}</td>
              <td class="py-3 px-4 text-right tabular text-slate-600">{{ u.totalTimeMs ? formatDuration(u.totalTimeMs) : '—' }}</td>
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
import type { AdminUserRow, Page } from '~/utils/types'

definePageMeta({ layout: 'admin', middleware: 'admin' })
useHead({ title: 'Üyeler — Yönetim' })

const route = useRoute()
const router = useRouter()
const nf = new Intl.NumberFormat('tr-TR')
const size = 20

const sortItems = [
  { label: 'Üyelik tarihi', value: 'createdAt' },
  { label: 'Son giriş', value: 'lastLoginAt' },
  { label: 'Sınav sayısı', value: 'examCount' },
  { label: 'Ortalama puan', value: 'avgScore' },
  { label: 'Son sınav', value: 'lastExamAt' },
  { label: 'Kullanıcı adı', value: 'username' },
]

const search = ref(String(route.query.q ?? ''))
const q = ref(search.value)
let debounce: ReturnType<typeof setTimeout> | undefined
watch(search, (v) => {
  clearTimeout(debounce)
  debounce = setTimeout(() => { q.value = v.trim() }, 300)
})
const sort = ref(String(route.query.sort ?? 'createdAt'))
const dir = ref(String(route.query.dir ?? (sort.value === 'username' ? 'asc' : 'desc')))
const page = ref(Number(route.query.page ?? 1))

watch([q, sort, dir], () => { page.value = 1 })
watch([q, sort, dir, page], () => {
  router.replace({ query: { q: q.value || undefined, sort: sort.value, dir: dir.value, page: page.value > 1 ? page.value : undefined } })
})

const { data, pending } = await useAsyncData('admin-users',
  () => useApi()<Page<AdminUserRow>>('/admin/users', {
    query: { q: q.value, sort: sort.value, dir: dir.value, page: page.value - 1, size },
  }),
  { watch: [q, sort, dir, page] })
</script>
