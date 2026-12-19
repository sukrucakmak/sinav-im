<template>
  <div>
    <!-- Yönerge ve kısayollar -->
    <div class="flex flex-wrap items-center justify-between gap-3">
      <p class="flex items-center gap-2 font-semibold text-indigo-700" aria-live="polite">
        <UIcon :name="phase === 'done' ? 'i-lucide-circle-check' : 'i-lucide-pointer'" class="size-5 shrink-0" />
        <span>{{ instruction }}</span>
      </p>
      <div class="flex gap-2">
        <UButton variant="soft" size="md" class="min-h-11" icon="i-lucide-list-checks" :disabled="!allTopics.length" @click="selectAll">
          Tümünü seç
        </UButton>
        <UButton variant="ghost" color="neutral" size="md" class="min-h-11" icon="i-lucide-eraser" :disabled="phase === 'start'" @click="clear">
          Temizle
        </UButton>
      </div>
    </div>

    <!-- Temalara göre konu listesi -->
    <div class="mt-4 space-y-4">
      <section v-for="th in themes" :key="th.order" class="rounded-2xl bg-white border border-slate-200 overflow-hidden">
        <button type="button"
          class="w-full min-h-11 flex items-center justify-between gap-3 px-4 py-2.5 bg-slate-50 text-left hover:bg-indigo-50 focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-indigo-500"
          :aria-label="`${th.order}. Tema: ${th.title}. Temanın tüm konularını seç`" @click="selectTheme(th)">
          <span class="font-extrabold text-slate-800">{{ th.order }}. Tema: {{ th.title }}</span>
          <span class="shrink-0 text-xs font-semibold text-indigo-600">Temanın tamamı</span>
        </button>
        <ul class="divide-y divide-slate-100">
          <li v-for="t in th.topics" :key="t.id">
            <button type="button"
              class="w-full min-h-11 flex items-start gap-3 px-4 py-3 text-left transition-colors focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-indigo-500"
              :class="rowClass(t)" :aria-pressed="stateOf(t) !== 'none'" @click="pick(t)">
              <span class="mt-0.5 size-5 shrink-0 rounded-full border-2 grid place-items-center"
                :class="stateOf(t) === 'none' ? 'border-slate-300' : 'border-indigo-600 bg-indigo-600 text-white'" aria-hidden="true">
                <UIcon v-if="stateOf(t) !== 'none'" name="i-lucide-check" class="size-3.5" />
              </span>
              <span class="flex-1 min-w-0">
                <span class="block">
                  <b class="tabular">{{ t.code }}</b>
                  <span class="text-slate-400"> · </span>
                  <span>{{ t.title }}</span>
                </span>
                <span v-if="endLabel(t)" class="mt-1 flex flex-wrap items-center gap-2 text-xs">
                  <span class="rounded-full bg-indigo-600 text-white px-2 py-0.5 font-bold">{{ endLabel(t) }}</span>
                </span>
              </span>
              <span class="sr-only">{{ srState(t) }}</span>
            </button>
          </li>
        </ul>
      </section>
    </div>

    <!-- Özet: liste kaydırılırken ekranın altında kalır -->
    <div class="sticky bottom-0 z-10 -mx-4 mt-4 px-4 pb-3 pt-2 bg-gradient-to-t from-slate-50 via-slate-50/95 to-slate-50/0">
      <div class="rounded-2xl border shadow-lg p-4 text-sm"
        :class="phase === 'done' ? 'bg-white border-indigo-200' : 'bg-white border-slate-200'" aria-live="polite">
        <template v-if="phase === 'done' && fromTopic && toTopic">
          <p class="font-bold text-slate-800">
            Seçilen: <span class="tabular">{{ selected.length }}</span> konu
          </p>
          <p class="mt-1 text-slate-600">
            <template v-if="fromTopic.id === toTopic.id">
              Yalnızca <b>{{ fromTopic.code }}</b> {{ fromTopic.title }}
            </template>
            <template v-else>
              <b>{{ fromTopic.code }}</b> {{ fromTopic.title }}
              <span class="text-slate-400" aria-hidden="true"> → </span><span class="sr-only"> ile </span>
              <b>{{ toTopic.code }}</b> {{ toTopic.title }}
              <span class="text-slate-500">arasındaki tüm konular</span>
            </template>
          </p>
        </template>
        <template v-else-if="phase === 'end' && fromTopic">
          <p class="font-bold text-slate-800">Başlangıç: <b>{{ fromTopic.code }}</b> {{ fromTopic.title }}</p>
          <p class="mt-1 text-slate-500">Şimdi bitiş konusuna dokun. Yalnızca bu konuyu istiyorsan ona tekrar dokun.</p>
        </template>
        <p v-else class="text-slate-500">Henüz konu seçmedin.</p>
        <p v-if="warning" class="mt-2 flex items-start gap-1.5 font-semibold text-red-700">
          <UIcon name="i-lucide-circle-alert" class="size-4 mt-0.5 shrink-0" aria-hidden="true" />
          <span>{{ warning }}</span>
        </p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { ThemeView, TopicView } from '~/utils/types'

/** warning: seçim özetinde gösterilen uyarı (ör. konular istenen soru sayısına yetmiyor) */
const props = defineProps<{ themes: ThemeView[], warning?: string }>()
/** Seçilen aralığın uçları; bitiş seçilene kadar `to` boş kalır. */
const from = defineModel<number | undefined>('from')
const to = defineModel<number | undefined>('to')

const allTopics = computed<TopicView[]>(() => props.themes.flatMap(t => t.topics))
const byId = (id?: number) => allTopics.value.find(t => t.id === id)
const fromTopic = computed(() => byId(from.value))
const toTopic = computed(() => byId(to.value))

/** start: hiçbir şey seçili değil · end: başlangıç seçildi, bitiş bekleniyor · done: aralık tamam */
const phase = computed<'start' | 'end' | 'done'>(() =>
  !fromTopic.value ? 'start' : !toTopic.value ? 'end' : 'done')
const instruction = computed(() => ({
  start: 'Gördüğün ilk konuya dokun.',
  end: 'Şimdi gördüğün son konuya dokun.',
  done: 'Konu aralığı seçildi. Değiştirmek için yeni bir konuya dokun.',
})[phase.value])

const selected = computed(() => {
  const a = fromTopic.value
  const b = toTopic.value
  if (!a || !b) return []
  return allTopics.value.filter(t => t.sortOrder >= a.sortOrder && t.sortOrder <= b.sortOrder)
})

function pick(t: TopicView) {
  if (phase.value !== 'end') {
    from.value = t.id
    to.value = undefined
    return
  }
  const a = fromTopic.value!
  // Ters sırada seçilirse uçlar yer değiştirir
  if (t.sortOrder < a.sortOrder) {
    from.value = t.id
    to.value = a.id
  } else {
    to.value = t.id
  }
}
function selectTheme(th: ThemeView) {
  const first = th.topics[0]
  const last = th.topics[th.topics.length - 1]
  if (!first || !last) return
  from.value = first.id
  to.value = last.id
}
function selectAll() {
  const list = allTopics.value
  if (!list.length) return
  from.value = list[0]!.id
  to.value = list[list.length - 1]!.id
}
function clear() {
  from.value = undefined
  to.value = undefined
}

type RowState = 'none' | 'start' | 'end' | 'single' | 'inside' | 'anchor'
function stateOf(t: TopicView): RowState {
  if (phase.value === 'end') return t.id === from.value ? 'anchor' : 'none'
  if (phase.value !== 'done') return 'none'
  if (from.value === to.value && t.id === from.value) return 'single'
  if (t.id === from.value) return 'start'
  if (t.id === to.value) return 'end'
  return selected.value.some(s => s.id === t.id) ? 'inside' : 'none'
}
function rowClass(t: TopicView) {
  switch (stateOf(t)) {
    case 'start': case 'end': case 'single': case 'anchor':
      return 'bg-indigo-100 text-indigo-950 hover:bg-indigo-200'
    case 'inside':
      return 'bg-indigo-50 text-indigo-950 hover:bg-indigo-100'
    default:
      return 'hover:bg-slate-50'
  }
}
function endLabel(t: TopicView) {
  return ({ start: 'Buradan başla', end: 'Buraya kadar', single: 'Yalnızca bu konu', anchor: 'Buradan başla', inside: '', none: '' })[stateOf(t)]
}
function srState(t: TopicView) {
  return ({ start: ', seçili: başlangıç', end: ', seçili: bitiş', single: ', seçili: yalnızca bu konu', anchor: ', başlangıç olarak seçildi', inside: ', aralıkta', none: '' })[stateOf(t)]
}
</script>
