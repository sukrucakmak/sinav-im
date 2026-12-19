<template>
  <div v-if="show" class="bg-amber-50 border-b border-amber-200" role="status">
    <div class="max-w-5xl mx-auto px-4 py-3 flex flex-col sm:flex-row sm:items-center gap-3 text-sm text-amber-900">
      <UIcon name="i-lucide-mail-warning" class="size-5 shrink-0 hidden sm:block" />
      <p class="flex-1 min-w-0">
        <strong>E-posta adresini doğrula.</strong>&#32;<span class="break-all">{{ user?.email }}</span> adresine bir doğrulama bağlantısı gönderdik.
        Doğruladığında sınav sonuçların da bu adrese gelir.
      </p>
      <UButton
        color="neutral"
        variant="outline"
        icon="i-lucide-send"
        class="min-h-11 justify-center shrink-0"
        :loading="loading"
        :disabled="sent"
        @click="resend"
      >
        {{ sent ? 'Bağlantı gönderildi' : 'Bağlantıyı tekrar gönder' }}
      </UButton>
    </div>
  </div>
</template>

<script setup lang="ts">
const { user, loggedIn } = useAuth()
const toast = useToast()

// Doğrulama sayfasında da görünür: bağlantı geçersizse yeni bağlantı buradan istenir;
// doğrulama başarılı olunca kullanıcı bilgisi yenilenir ve bant kaybolur.
const show = computed(() => loggedIn.value && !!user.value && !user.value.emailVerified)
const loading = ref(false)
const sent = ref(false)

async function resend() {
  loading.value = true
  try {
    await useApi()('/auth/resend-verification', { method: 'POST' })
    sent.value = true
    toast.add({ title: 'Doğrulama bağlantısı gönderildi', description: `${user.value?.email} adresini kontrol et. Gelen kutunda yoksa spam klasörüne de bak.`, color: 'success', icon: 'i-lucide-mail-check' })
    // Bir dakikalık sıklık sınırı dolunca düğme yeniden açılır.
    setTimeout(() => { sent.value = false }, 60_000)
  } catch (e) {
    toast.add({ title: errorMessage(e), color: 'error', icon: 'i-lucide-circle-alert' })
  } finally {
    loading.value = false
  }
}
</script>
