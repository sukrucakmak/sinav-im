<template>
  <div class="max-w-md mx-auto px-4 py-12">
    <UCard>
      <template #header>
        <h1 class="text-2xl font-extrabold">Giriş yap</h1>
        <p class="text-slate-500 text-sm mt-1">Hesabın yok mu? <NuxtLink to="/kayit" class="text-indigo-600 font-semibold">Üye ol</NuxtLink></p>
      </template>

      <form class="space-y-4" @submit.prevent="submit">
        <UFormField label="Kullanıcı adı veya e-posta" required>
          <UInput v-model="form.login" autocomplete="username" class="w-full" size="lg" autofocus />
        </UFormField>
        <UFormField label="Şifre" required>
          <UInput v-model="form.password" type="password" autocomplete="current-password" class="w-full" size="lg" />
        </UFormField>
        <UAlert v-if="error" color="error" variant="soft" :title="error" icon="i-lucide-circle-alert" />
        <UButton type="submit" block size="lg" :loading="loading">Giriş yap</UButton>
      </form>

      <GoogleSignIn class="mt-6" :next="next" />
    </UCard>
  </div>
</template>

<script setup lang="ts">
import type { AuthResponse } from '~/utils/types'

definePageMeta({ middleware: 'guest' })
useHead({ title: 'Giriş yap — sinav.im' })

const route = useRoute()
const next = computed(() => (typeof route.query.next === 'string' && route.query.next.startsWith('/') ? route.query.next : '/sinav/yeni'))
const form = reactive({ login: '', password: '' })
const loading = ref(false)
const error = ref('')
const { setSession } = useAuth()

async function submit() {
  error.value = ''
  loading.value = true
  try {
    const res = await useApi()<AuthResponse>('/auth/login', { method: 'POST', body: form })
    setSession(res)
    await navigateTo(next.value)
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    loading.value = false
  }
}
</script>
