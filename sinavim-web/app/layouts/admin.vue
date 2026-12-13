<template>
  <div class="min-h-screen bg-slate-50 lg:flex">
    <aside class="lg:w-60 lg:shrink-0 bg-slate-900 text-slate-200 lg:min-h-screen lg:sticky lg:top-0 lg:self-start">
      <div class="h-16 px-5 flex items-center gap-2 border-b border-white/10">
        <img src="/favicon.svg" alt="" class="size-7">
        <span class="font-extrabold text-white">sinav.im</span>
        <span class="ml-1 text-[11px] font-bold uppercase tracking-wider text-indigo-300">Yönetim</span>
      </div>
      <nav class="p-3 flex lg:flex-col gap-1 overflow-x-auto">
        <NuxtLink v-for="item in nav" :key="item.to" :to="item.to"
          class="flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-semibold whitespace-nowrap hover:bg-white/10 transition"
          :class="isActive(item) ? 'bg-white/10 text-white' : 'text-slate-300'">
          <UIcon :name="item.icon" class="size-5" />
          {{ item.label }}
        </NuxtLink>
      </nav>
      <div class="hidden lg:block p-3 mt-auto border-t border-white/10">
        <NuxtLink to="/" class="flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-semibold text-slate-400 hover:text-white hover:bg-white/10">
          <UIcon name="i-lucide-arrow-left" class="size-5" />
          Siteye dön
        </NuxtLink>
      </div>
    </aside>
    <div class="flex-1 min-w-0">
      <header class="h-16 bg-white border-b border-slate-200 px-6 flex items-center justify-between gap-4">
        <p class="font-bold text-slate-700">{{ title }}</p>
        <div class="flex items-center gap-2">
          <UButton to="/" variant="ghost" color="neutral" icon="i-lucide-house" class="lg:hidden" aria-label="Siteye dön" />
          <UDropdownMenu :items="menu">
            <UButton color="neutral" variant="soft" icon="i-lucide-shield-check" :label="user?.username" />
          </UDropdownMenu>
        </div>
      </header>
      <main class="p-4 sm:p-6 max-w-7xl">
        <slot />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
const route = useRoute()
const { user, logout } = useAuth()

const nav = [
  { label: 'Genel bakış', icon: 'i-lucide-layout-dashboard', to: '/admin', exact: true },
  { label: 'Üyeler', icon: 'i-lucide-users', to: '/admin/uyeler' },
  { label: 'Sınavlar', icon: 'i-lucide-clipboard-list', to: '/admin/sinavlar' },
]

function isActive(item: { to: string, exact?: boolean }) {
  return item.exact ? route.path === item.to : route.path.startsWith(item.to)
}

const title = computed(() => nav.find(isActive)?.label ?? 'Yönetim')

const menu = computed(() => [
  [{ label: user.value?.email ?? '', type: 'label' as const }],
  [{ label: 'Siteye dön', icon: 'i-lucide-house', to: '/' }],
  [{ label: 'Çıkış yap', icon: 'i-lucide-log-out', onSelect: () => logout() }],
])
</script>
