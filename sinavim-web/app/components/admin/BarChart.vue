<template>
  <figure>
    <figcaption v-if="title" class="flex items-baseline justify-between gap-3 mb-3">
      <span class="font-bold text-slate-800">{{ title }}</span>
      <span v-if="summary" class="text-sm text-slate-500">{{ summary }}</span>
    </figcaption>
    <div class="relative" :style="{ height: `${height}px` }">
      <!-- Izgara: yalnızca üst değer ve taban çizgisi -->
      <div class="absolute inset-x-0 top-0 border-t border-dashed border-slate-200" />
      <span class="absolute -top-2 right-0 bg-white pl-1 text-[11px] text-slate-400 tabular">{{ scaleMax }}</span>
      <div class="absolute inset-x-0 bottom-0 border-t border-slate-300" />

      <div class="absolute inset-0 flex items-end gap-0.5 pr-6" role="list" :aria-label="title">
        <div v-for="(p, i) in points" :key="p.key ?? i" role="listitem"
          class="relative flex-1 h-full flex items-end cursor-default"
          :aria-label="`${p.label}: ${p.value} ${unit}`"
          @mouseenter="hover = i" @mouseleave="hover = null" @focus="hover = i" @blur="hover = null" tabindex="0">
          <div class="w-full max-w-12 mx-auto rounded-t transition-colors"
            :class="[hover === i ? barHover : barColor, p.value === 0 ? 'opacity-0' : '']"
            :style="{ height: `${p.value === 0 ? 0 : Math.max(2, (p.value / scaleMax) * 100)}%` }" />
          <div v-if="hover === i"
            class="pointer-events-none absolute bottom-full mb-2 z-10 whitespace-nowrap rounded-lg bg-slate-900 px-2.5 py-1.5 text-xs text-white shadow-lg"
            :class="i < points.length / 2 ? 'left-0' : 'right-0'">
            <div class="font-semibold">{{ p.label }}</div>
            <div class="tabular">{{ p.value }} {{ unit }}</div>
          </div>
        </div>
      </div>
    </div>
    <div class="flex gap-0.5 pr-6 mt-1.5 h-4 text-[11px] text-slate-400" aria-hidden="true">
      <span v-for="(p, i) in points" :key="p.key ?? i" class="relative flex-1">
        <span v-if="showTick(i)" class="absolute top-0 whitespace-nowrap"
          :class="i === points.length - 1 && points.length > 8 ? 'right-0' : 'left-1/2 -translate-x-1/2'">
          {{ p.tick ?? p.label }}
        </span>
      </span>
    </div>
  </figure>
</template>

<script setup lang="ts">
export interface BarPoint {
  key?: string
  label: string
  tick?: string
  value: number
}

const props = withDefaults(defineProps<{
  points: BarPoint[]
  title?: string
  summary?: string
  unit?: string
  height?: number
  /** Her n'inci çubuğun altına etiket yazılır (0 = hepsi). */
  tickEvery?: number
  barColor?: string
  barHover?: string
  /** Sabit üst sınır (ör. puanlar için 100). Verilmezse veriden hesaplanır. */
  max?: number
}>(), {
  unit: '',
  height: 160,
  tickEvery: 0,
  barColor: 'bg-indigo-400',
  barHover: 'bg-indigo-600',
})

const hover = ref<number | null>(null)

/** Üst sınırı okunaklı bir sayıya yuvarlar (1, 2, 5, 10, 20, 50 ...). */
const scaleMax = computed(() => {
  if (props.max) return props.max
  const max = Math.max(1, ...props.points.map(p => p.value))
  const mag = 10 ** Math.floor(Math.log10(max))
  const step = [1, 2, 5, 10].find(s => s * mag >= max) ?? 10
  return step * mag
})

function showTick(i: number) {
  if (!props.tickEvery) return true
  const last = props.points.length - 1
  return i === last || (last - i) % props.tickEvery === 0
}
</script>
