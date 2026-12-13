<template>
  <div v-if="data">
    <div class="flex flex-wrap items-center gap-3">
      <UButton to="/admin/sinavlar" variant="link" color="neutral" icon="i-lucide-arrow-left" class="px-0">Sınavlar</UButton>
      <span class="text-slate-300">/</span>
      <NuxtLink :to="`/admin/uyeler/${data.user.id}`" class="font-semibold text-indigo-600 hover:underline">{{ data.user.username }}</NuxtLink>
      <UBadge v-if="data.exam.status === 'IN_PROGRESS'" color="warning" variant="subtle">
        Devam ediyor · bitiş {{ formatDateTime(data.exam.endsAt) }} · sonuç şu ana kadarki cevaplara göre
      </UBadge>
    </div>
    <ExamResult :exam="data.exam" readonly class="!px-0" />
  </div>
  <div v-else-if="error" class="rounded-2xl bg-rose-50 text-rose-700 p-6">{{ errorMessage(error, 'Sınav bulunamadı.') }}</div>
  <USkeleton v-else class="h-96 rounded-2xl" />
</template>

<script setup lang="ts">
import type { AdminExamDetail } from '~/utils/types'

definePageMeta({ layout: 'admin', middleware: 'admin' })
useHead({ title: 'Sınav detayı — Yönetim' })

const route = useRoute()
const { data, error } = await useAsyncData(`admin-exam-${route.params.id}`,
  () => useApi()<AdminExamDetail>(`/admin/exams/${route.params.id}`))
</script>
