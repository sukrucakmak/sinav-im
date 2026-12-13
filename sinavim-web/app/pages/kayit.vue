<template>
  <div class="max-w-md mx-auto px-4 py-12">
    <UCard>
      <template #header>
        <h1 class="text-2xl font-extrabold">Üye ol</h1>
        <p class="text-slate-500 text-sm mt-1">Zaten üye misin? <NuxtLink to="/giris" class="text-indigo-600 font-semibold">Giriş yap</NuxtLink></p>
      </template>

      <form class="space-y-4" @submit.prevent="submit">
        <UFormField label="Kullanıcı adı" required help="3-30 karakter; harf, rakam, nokta ve alt çizgi">
          <UInput v-model="form.username" autocomplete="username" class="w-full" size="lg" autofocus />
        </UFormField>
        <UFormField label="E-posta" required>
          <UInput v-model="form.email" type="email" autocomplete="email" class="w-full" size="lg" />
        </UFormField>
        <UFormField label="Şifre" required help="En az 6 karakter">
          <UInput v-model="form.password" type="password" autocomplete="new-password" class="w-full" size="lg" />
        </UFormField>
        <UFormField label="Şifre (tekrar)" required>
          <UInput v-model="password2" type="password" autocomplete="new-password" class="w-full" size="lg" />
        </UFormField>
        <UAlert v-if="error" color="error" variant="soft" :title="error" icon="i-lucide-circle-alert" />
        <UButton type="submit" block size="lg" :loading="loading">Üye ol</UButton>
      </form>

      <GoogleSignIn class="mt-6" next="/sinav/yeni" />
    </UCard>
  </div>
</template>

<script setup lang="ts">
import type { AuthResponse } from '~/utils/types'

definePageMeta({ middleware: 'guest' })
useHead({ title: 'Üye ol — sinav.im' })

const form = reactive({ username: '', email: '', password: '' })
const password2 = ref('')
const loading = ref(false)
const error = ref('')
const { setSession } = useAuth()

async function submit() {
  error.value = ''
  if (form.password !== password2.value) {
    error.value = 'Şifreler birbiriyle aynı değil.'
    return
  }
  loading.value = true
  try {
    const res = await useApi()<AuthResponse>('/auth/register', { method: 'POST', body: form })
    setSession(res)
    await navigateTo('/sinav/yeni')
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    loading.value = false
  }
}
</script>
