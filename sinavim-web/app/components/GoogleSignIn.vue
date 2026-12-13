<template>
  <div v-if="clientId">
    <div class="flex items-center gap-3 text-sm text-slate-400 mb-4">
      <div class="h-px flex-1 bg-slate-200" />
      veya
      <div class="h-px flex-1 bg-slate-200" />
    </div>
    <div class="flex justify-center min-h-11">
      <div ref="buttonEl" />
    </div>
    <UAlert v-if="error" class="mt-3" color="error" variant="soft" :title="error" icon="i-lucide-circle-alert" />
  </div>
</template>

<script setup lang="ts">
import type { AuthResponse } from '~/utils/types'

const props = defineProps<{ next: string }>()

interface GoogleId {
  initialize: (o: { client_id: string, callback: (r: { credential: string }) => void, ux_mode?: string }) => void
  renderButton: (el: HTMLElement, o: Record<string, unknown>) => void
}
declare global {
  interface Window { google?: { accounts: { id: GoogleId } } }
}

const { data: config } = await useAsyncData('auth-config', () =>
  useApi()<{ googleEnabled: boolean, googleClientId: string | null }>('/auth/config'),
)
const clientId = computed(() => (config.value?.googleEnabled ? config.value.googleClientId : null))
const buttonEl = ref<HTMLElement | null>(null)
const error = ref('')
const { setSession } = useAuth()

async function onCredential(resp: { credential: string }) {
  error.value = ''
  try {
    const res = await useApi()<AuthResponse>('/auth/google', { method: 'POST', body: { credential: resp.credential } })
    setSession(res)
    await navigateTo(props.next)
  } catch (e) {
    error.value = errorMessage(e, 'Google ile giriş yapılamadı.')
  }
}

function render() {
  if (!clientId.value || !buttonEl.value || !window.google) return
  window.google.accounts.id.initialize({ client_id: clientId.value, callback: onCredential })
  window.google.accounts.id.renderButton(buttonEl.value, {
    theme: 'outline',
    size: 'large',
    shape: 'pill',
    text: 'continue_with',
    locale: 'tr',
    width: 300,
  })
}

onMounted(() => {
  if (!clientId.value) return
  if (window.google) return render()
  const s = document.createElement('script')
  s.src = 'https://accounts.google.com/gsi/client'
  s.async = true
  s.onload = render
  document.head.appendChild(s)
})
</script>
