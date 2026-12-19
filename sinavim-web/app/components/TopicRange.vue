<script setup lang="ts">
// Konu aralığı: başlangıç ve bitiş konularının kodu ve adı. Tek konuysa yalnızca o konu.
// inline: "MAT.4.1.1 Ad → MAT.4.1.6 Ad" (sığmazsa bitiş alt satıra geçer)
// stacked: üstte kodlar, altında küçük yazıyla adlar (yönetim tabloları)
interface TopicLike { code: string, title: string }
const props = defineProps<{ from: TopicLike, to: TopicLike, layout?: 'inline' | 'stacked' }>()
const single = computed(() => props.from.code === props.to.code)
</script>

<template>
  <span v-if="layout === 'stacked'" class="block">
    <span class="block font-semibold text-slate-800 whitespace-nowrap">
      {{ from.code }}<template v-if="!single"> → {{ to.code }}</template>
    </span>
    <span class="block text-xs text-slate-500 leading-snug">
      {{ from.title }}<template v-if="!single"> → {{ to.title }}</template>
    </span>
  </span>
  <span v-else class="inline-flex flex-wrap items-baseline gap-x-1.5 gap-y-0.5">
    <span><b class="font-bold">{{ from.code }}</b> {{ from.title }}</span>
    <template v-if="!single">
      <span aria-hidden="true" class="text-slate-400">→</span><span class="sr-only">ile</span>
      <span><b class="font-bold">{{ to.code }}</b> {{ to.title }}</span>
    </template>
  </span>
</template>
