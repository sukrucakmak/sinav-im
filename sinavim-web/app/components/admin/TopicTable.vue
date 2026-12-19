<template>
  <div>
    <div v-if="!topics.length" class="py-8 text-center text-sm text-slate-500">
      Henüz bitirilmiş sınav yok.
    </div>
    <div v-else-if="courses.length > 1" class="mb-3 flex flex-wrap gap-1.5" role="group" aria-label="Derse göre süz">
      <button v-for="c in [{ key: '', label: 'Tümü' }, ...courses]" :key="c.key" type="button" :aria-pressed="course === c.key"
        class="min-h-9 rounded-lg px-3 text-xs font-semibold transition"
        :class="course === c.key ? 'bg-indigo-600 text-white' : 'bg-slate-100 text-slate-600 hover:bg-slate-200'"
        @click="course = c.key">
        {{ c.label }}
      </button>
    </div>
    <div v-if="topics.length" class="overflow-x-auto">
      <table class="w-full text-sm">
        <thead>
          <tr class="text-left text-slate-500 border-b border-slate-200">
            <th class="py-2 pr-3 font-semibold">
              <button class="inline-flex items-center gap-1 hover:text-slate-800" @click="toggle('code')">
                Konu <UIcon :name="icon('code')" class="size-3.5" />
              </button>
            </th>
            <th class="py-2 px-3 font-semibold text-right">Soru</th>
            <th class="py-2 px-3 font-semibold w-1/3">
              <button class="inline-flex items-center gap-1 hover:text-slate-800" @click="toggle('rate')">
                Başarı <UIcon :name="icon('rate')" class="size-3.5" />
              </button>
            </th>
            <th class="py-2 pl-3 font-semibold text-right whitespace-nowrap">Ort. süre</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="t in sorted" :key="t.code" class="border-b border-slate-100 last:border-0">
            <td class="py-2 pr-3">
              <span class="font-semibold text-slate-800">{{ t.code }}</span>
              <span class="block text-xs text-slate-500">{{ t.title }}</span>
              <span v-if="courses.length > 1 && !course" class="block text-[11px] text-slate-400">{{ courseLabel(t) }}</span>
            </td>
            <td class="py-2 px-3 text-right tabular text-slate-600">{{ t.asked }}</td>
            <td class="py-2 px-3">
              <div class="flex items-center gap-2">
                <div class="h-2 flex-1 rounded-full bg-slate-100 overflow-hidden">
                  <div class="h-full rounded-full bg-indigo-500" :style="{ width: `${rate(t)}%` }" />
                </div>
                <span class="w-10 text-right font-semibold tabular text-slate-800">%{{ rate(t) }}</span>
              </div>
              <span class="text-xs text-slate-500">{{ t.correct }} doğru · {{ t.asked - t.correct - t.empty }} yanlış · {{ t.empty }} boş</span>
            </td>
            <td class="py-2 pl-3 text-right tabular text-slate-600">{{ formatDuration(t.avgMs) }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { TopicStat } from '~/utils/types'

const props = withDefaults(defineProps<{ topics: TopicStat[], initialSort?: 'code' | 'rate' }>(), { initialSort: 'rate' })

const sortBy = ref<'code' | 'rate'>(props.initialSort)
const asc = ref(true)

function rate(t: TopicStat) {
  return t.asked ? Math.round((t.correct * 100) / t.asked) : 0
}

const courseKey = (t: TopicStat) => `${t.grade}/${t.subject}`
const courseLabel = (t: TopicStat) => `${t.grade}. sınıf ${t.subjectTitle}`
/** Birden fazla dersin istatistiği varsa derse göre süzülebilir */
const courses = computed(() => {
  const seen = new Map<string, string>()
  for (const t of props.topics) if (!seen.has(courseKey(t))) seen.set(courseKey(t), courseLabel(t))
  return [...seen].map(([key, label]) => ({ key, label }))
})
const course = ref('')
const sorted = computed(() => {
  const list = props.topics.filter(t => !course.value || courseKey(t) === course.value)
  if (sortBy.value === 'rate') list.sort((a, b) => rate(a) - rate(b) || b.asked - a.asked)
  if (!asc.value) list.reverse()
  return list
})

function toggle(key: 'code' | 'rate') {
  if (sortBy.value === key) asc.value = !asc.value
  else { sortBy.value = key; asc.value = true }
}
function icon(key: 'code' | 'rate') {
  if (sortBy.value !== key) return 'i-lucide-chevrons-up-down'
  return asc.value ? 'i-lucide-chevron-up' : 'i-lucide-chevron-down'
}
</script>
