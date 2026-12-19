<template>
  <!-- Okuma metni: soru ve şıkların üstünde ayrı kutu; uzun metin kutunun içinde kaydırılır -->
  <section class="rounded-2xl border border-amber-200 bg-amber-50/70" :aria-label="label">
    <p class="flex items-center gap-1.5 px-4 pt-3 text-xs font-bold uppercase tracking-wide text-amber-800">
      <UIcon name="i-lucide-book-open" class="size-4" aria-hidden="true" />
      {{ label }}
    </p>
    <div
      class="passage-body px-4 pb-4 pt-2 overflow-y-auto overscroll-contain whitespace-pre-line text-slate-800 focus-visible:outline-2 focus-visible:outline-amber-500 rounded-b-2xl"
      :class="size === 'md' ? 'text-base leading-relaxed max-h-80' : 'text-base sm:text-lg leading-relaxed max-h-[45vh] sm:max-h-96'"
      tabindex="0">
      <p v-if="parts.title" class="font-bold text-slate-900 mb-1">{{ parts.title }}</p>{{ parts.body }}
    </div>
  </section>
</template>

<script setup lang="ts">
const props = withDefaults(defineProps<{ text: string, size?: 'lg' | 'md', label?: string }>(), { size: 'lg', label: 'Okuma metni' })

// İlk satır kısa ve ardından boş satır geliyorsa başlıktır
const parts = computed(() => {
  const m = props.text.match(/^([^\n]{1,80})\n\s*\n([\s\S]*)$/)
  return m ? { title: m[1].trim(), body: m[2] } : { title: '', body: props.text }
})
</script>
