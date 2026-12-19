<template>
  <div class="max-w-md mx-auto px-4 py-12">
    <UCard>
      <div class="text-center py-4">
        <template v-if="state === 'loading'">
          <UIcon name="i-lucide-loader-circle" class="size-12 text-indigo-500 animate-spin" />
          <h1 class="text-xl font-extrabold mt-4">E-posta adresin doğrulanıyor…</h1>
        </template>

        <template v-else-if="state === 'ok'">
          <UIcon name="i-lucide-badge-check" class="size-12 text-emerald-500" />
          <h1 class="text-xl font-extrabold mt-4">E-posta adresin doğrulandı</h1>
          <p class="text-slate-600 mt-2">
            <span class="break-all font-semibold">{{ email }}</span> artık doğrulanmış.
            Sınav sonuçların bu adrese gelecek.
          </p>
          <UButton :to="loggedIn ? '/sinav/yeni' : '/giris'" size="lg" class="mt-6 min-h-11" block>
            {{ loggedIn ? 'Yeni sınava başla' : 'Giriş yap' }}
          </UButton>
        </template>

        <template v-else>
          <UIcon name="i-lucide-mail-x" class="size-12 text-red-500" />
          <h1 class="text-xl font-extrabold mt-4">Bağlantı kullanılamıyor</h1>
          <p class="text-slate-600 mt-2">{{ error }}</p>
          <p v-if="loggedIn && !user?.emailVerified" class="text-slate-600 mt-2">Sayfanın üstündeki düğmeyle yeni bir bağlantı isteyebilirsin.</p>
          <UButton :to="loggedIn ? '/sinav/yeni' : '/giris'" size="lg" variant="soft" class="mt-6 min-h-11" block>
            {{ loggedIn ? 'Ana sayfaya dön' : 'Giriş yap' }}
          </UButton>
        </template>
      </div>
    </UCard>
  </div>
</template>

<script setup lang="ts">
import type { User } from '~/utils/types'

useHead({ title: 'E-posta doğrulama — sinav.im' })

const route = useRoute()
const { user, loggedIn } = useAuth()
const state = ref<'loading' | 'ok' | 'error'>('loading')
const email = ref('')
const error = ref('')

// Bağlantı tek kullanımlık: yalnızca tarayıcıda, bir kez gönderilir
// (mail tarayıcılarının bağlantıyı önceden açması token'ı harcamasın diye istek POST).
onMounted(async () => {
  const token = typeof route.query.token === 'string' ? route.query.token : ''
  if (!token) {
    state.value = 'error'
    error.value = 'Bağlantı eksik. Maildeki bağlantıyı tam olarak açtığından emin ol.'
    return
  }
  try {
    const res = await useApi()<{ email: string }>('/auth/verify-email', { method: 'POST', body: { token } })
    email.value = res.email
    state.value = 'ok'
    if (loggedIn.value) user.value = await useApi()<User>('/auth/me')
  } catch (e) {
    state.value = 'error'
    error.value = errorMessage(e)
  }
})
</script>
