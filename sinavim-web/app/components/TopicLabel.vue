<script setup lang="ts">
// Konu: kodu ve adı birlikte, düz metin olarak (ipucuna bağlı değil; dokunmatik ekranda da okunur).
// Uzun adlar kesilmeden alt satıra sarılır.
defineProps<{ code: string, title: string, tone?: 'subtle' | 'outline' }>()
</script>

<template>
  <span class="inline-flex max-w-full items-baseline gap-1.5 rounded-lg px-2 py-1 text-sm leading-snug"
    :class="tone === 'outline' ? 'border border-slate-300 text-slate-700' : 'bg-slate-100 text-slate-700'">
    <span class="shrink-0 font-bold">{{ code }}</span>
    <span aria-hidden="true" class="text-slate-400">·</span>
    <span class="min-w-0 font-medium">{{ title }}</span>
  </span>
</template>
