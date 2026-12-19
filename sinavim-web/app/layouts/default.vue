<template>
  <div class="min-h-screen flex flex-col">
    <header class="bg-white border-b border-slate-200">
      <div class="max-w-5xl mx-auto px-4 h-16 flex items-center justify-between gap-4">
        <NuxtLink to="/" class="flex items-center gap-2 font-extrabold text-xl text-indigo-600">
          <img src="/favicon.svg" alt="" class="size-8">
          sinav.im
        </NuxtLink>
        <nav class="flex items-center gap-2">
          <template v-if="loggedIn">
            <UButton to="/sinav/yeni" variant="ghost" icon="i-lucide-play" class="hidden sm:inline-flex">
              Yeni sınav
            </UButton>
            <UButton to="/sinavlarim" variant="ghost" icon="i-lucide-history">
              <span class="hidden sm:inline">Sınavlarım</span>
            </UButton>
            <UButton v-if="user?.role === 'ADMIN'" to="/admin" variant="ghost" color="neutral" icon="i-lucide-shield-check">
              <span class="hidden md:inline">Yönetim</span>
            </UButton>
            <UDropdownMenu :items="menu">
              <UButton color="neutral" variant="soft" icon="i-lucide-user-round" :label="user?.displayName || user?.username" />
            </UDropdownMenu>
          </template>
          <template v-else>
            <UButton to="/giris" variant="ghost">Giriş yap</UButton>
            <UButton to="/kayit">Üye ol</UButton>
          </template>
        </nav>
      </div>
    </header>
    <EmailVerifyBanner />
    <main class="flex-1">
      <slot />
    </main>
    <footer class="text-center text-sm text-slate-500 py-6">
      © {{ new Date().getFullYear() }} sinav.im · Sorular MEB Türkiye Yüzyılı Maarif Modeli öğretim programına göre hazırlanmıştır.
    </footer>
  </div>
</template>

<script setup lang="ts">
const { user, loggedIn, logout } = useAuth()

const menu = computed(() => [
  [{ label: user.value?.email ?? '', type: 'label' as const }],
  [
    { label: 'Yeni sınav', icon: 'i-lucide-play', to: '/sinav/yeni' },
    { label: 'Sınavlarım', icon: 'i-lucide-history', to: '/sinavlarim' },
    { label: 'Hesabım', icon: 'i-lucide-user-cog', to: '/hesabim' },
    ...(user.value?.role === 'ADMIN' ? [{ label: 'Yönetim paneli', icon: 'i-lucide-shield-check', to: '/admin' }] : []),
  ],
  [{ label: 'Çıkış yap', icon: 'i-lucide-log-out', onSelect: () => logout() }],
])
</script>
