<template>
  <div class="max-w-md mx-auto px-4 py-12">
    <UCard>
      <div class="text-center py-4">
        <template v-if="state === 'ask'">
          <UIcon name="i-lucide-mail-minus" class="size-12 text-indigo-500" />
          <h1 class="text-xl font-extrabold mt-4">Sınav sonucu maillerini kapat</h1>
          <p class="text-slate-600 mt-2">Bitirdiğin sınavların sonuçları artık e-postayla gönderilmeyecek. Sonuçlarını sitede görmeye devam edebilirsin.</p>
          <UButton size="lg" class="mt-6 min-h-11" block :loading="loading" @click="confirm">Mailleri kapat</UButton>
        </template>

        <template v-else-if="state === 'ok'">
          <UIcon name="i-lucide-badge-check" class="size-12 text-emerald-500" />
          <h1 class="text-xl font-extrabold mt-4">Sınav sonucu mailleri kapatıldı</h1>
          <p class="text-slate-600 mt-2">Fikrini değiştirirsen Hesabım sayfasından yeniden açabilirsin.</p>
          <UButton to="/hesabim" size="lg" variant="soft" class="mt-6 min-h-11" block>Hesabım</UButton>
        </template>

        <template v-else>
          <UIcon name="i-lucide-circle-alert" class="size-12 text-red-500" />
          <h1 class="text-xl font-extrabold mt-4">Bağlantı kullanılamıyor</h1>
          <p class="text-slate-600 mt-2">{{ error }}</p>
          <UButton to="/hesabim" size="lg" variant="soft" class="mt-6 min-h-11" block>Hesabım</UButton>
        </template>
      </div>
    </UCard>
  </div>
</template>

<script setup lang="ts">
import type { User } from '~/utils/types'

useHead({ title: 'Sınav sonucu mailleri — sinav.im' })

const route = useRoute()
const { user, loggedIn } = useAuth()
const u = Number(route.query.u)
const s = typeof route.query.s === 'string' ? route.query.s : ''
// İşlem kullanıcı onayıyla yapılır: mail tarayıcıları bağlantıyı önceden açsa da tercih değişmez.
const state = ref<'ask' | 'ok' | 'error'>(Number.isInteger(u) && u > 0 && s ? 'ask' : 'error')
const error = ref(state.value === 'error' ? 'Bağlantı eksik ya da hatalı. Maildeki bağlantıyı tam olarak açtığından emin ol.' : '')
const loading = ref(false)

async function confirm() {
  loading.value = true
  try {
    await useApi()('/auth/unsubscribe', { method: 'POST', body: { u, s } })
    state.value = 'ok'
    if (loggedIn.value) user.value = await useApi()<User>('/auth/me')
  } catch (e) {
    state.value = 'error'
    error.value = errorMessage(e)
  } finally {
    loading.value = false
  }
}
</script>
