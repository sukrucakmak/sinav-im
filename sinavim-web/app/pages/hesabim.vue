<template>
  <div class="max-w-2xl mx-auto px-4 py-8 sm:py-12 space-y-6">
    <h1 class="text-2xl font-extrabold">Hesabım</h1>

    <UCard>
      <template #header>
        <h2 class="font-bold">Hesap bilgileri</h2>
      </template>
      <dl class="grid grid-cols-1 sm:grid-cols-[10rem_1fr] gap-x-4 gap-y-1 sm:gap-y-3 text-sm">
        <dt class="text-slate-500">Kullanıcı adı</dt>
        <dd class="font-semibold mb-3 sm:mb-0 break-all">{{ user?.username }}</dd>
        <dt class="text-slate-500">E-posta</dt>
        <dd class="mb-3 sm:mb-0">
          <span class="font-semibold break-all">{{ user?.email }}</span>
          <UBadge v-if="user?.emailVerified" color="success" variant="subtle" icon="i-lucide-badge-check" class="ml-2 align-middle">Doğrulandı</UBadge>
          <UBadge v-else color="warning" variant="subtle" icon="i-lucide-mail-warning" class="ml-2 align-middle">Doğrulanmadı</UBadge>
        </dd>
      </dl>
    </UCard>

    <UCard>
      <template #header>
        <h2 class="font-bold">E-posta bildirimleri</h2>
      </template>
      <label class="flex items-start gap-4 cursor-pointer min-h-11">
        <span class="flex-1">
          <span class="block font-semibold">Sınav sonuçlarını e-postayla gönder</span>
          <span class="block text-sm text-slate-500 mt-1">
            Bitirdiğin her sınavın puanı, doğru, yanlış ve boş sayıları e-posta adresine gelir.
            <template v-if="!user?.emailVerified">Mailler, adresini doğruladıktan sonra gönderilir.</template>
          </span>
        </span>
        <USwitch
          :model-value="user?.resultEmails ?? true"
          :loading="saving"
          :disabled="saving"
          size="lg"
          class="mt-1"
          aria-label="Sınav sonuçlarını e-postayla gönder"
          @update:model-value="save"
        />
      </label>
    </UCard>
  </div>
</template>

<script setup lang="ts">
import type { User } from '~/utils/types'

definePageMeta({ middleware: 'auth' })
useHead({ title: 'Hesabım — sinav.im' })

const { user } = useAuth()
const toast = useToast()
const saving = ref(false)

async function save(value: boolean) {
  saving.value = true
  try {
    user.value = await useApi()<User>('/auth/me/preferences', { method: 'PUT', body: { resultEmails: value } })
    toast.add({ title: value ? 'Sınav sonucu mailleri açıldı' : 'Sınav sonucu mailleri kapatıldı', color: 'success', icon: 'i-lucide-check' })
  } catch (e) {
    toast.add({ title: errorMessage(e), color: 'error', icon: 'i-lucide-circle-alert' })
  } finally {
    saving.value = false
  }
}
</script>
