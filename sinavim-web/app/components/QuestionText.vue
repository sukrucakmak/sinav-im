<script setup lang="ts">
// Soru metni: düz metin satırları olduğu gibi, alt alta yazılmış işlemler basamakları hizalı bir tablo olarak gösterilir.
import { splitQuestionText, type OperationBlock } from '~/utils/questionText'

const props = defineProps<{ text: string, size?: 'lg' | 'md' }>()
const segments = computed(() => splitQuestionText(props.text))

type Item =
  | { kind: 'rule', row: number }
  | { kind: 'op', row: number, text: string }
  | { kind: 'cell', row: number, col: number, text: string, missing: boolean, dot: boolean }

/** Her hücreye açık satır/sütun verir: 1. sütun işlem işareti, sonra sağa yaslı rakamlar. */
function layout(block: OperationBlock): Item[] {
  const items: Item[] = []
  let row = 1
  const addRule = () => items.push({ kind: 'rule', row: row++ })
  block.rows.forEach((r, i) => {
    if (r.belowLine && (i === 0 || !block.rows[i - 1]!.belowLine)) addRule()
    if (r.operator) items.push({ kind: 'op', row, text: r.operator })
    r.cells.forEach((c, ci) => items.push({
      kind: 'cell', row, col: block.width - r.cells.length + ci + 2,
      text: c.char === '■' ? '' : c.char, missing: c.char === '■', dot: c.dot,
    }))
    row++
  })
  if (!block.rows.some(r => r.belowLine)) addRule()
  return items
}
</script>

<template>
  <div>
    <template v-for="(seg, si) in segments" :key="si">
      <p v-if="seg.kind === 'text'" class="whitespace-pre-line">{{ seg.text }}</p>
      <div v-else class="my-3 flex justify-center">
        <span class="sr-only">{{ seg.block.spoken }}</span>
        <div aria-hidden="true" class="vop tabular font-extrabold leading-none"
          :class="size === 'md' ? 'text-xl' : 'text-2xl sm:text-3xl'"
          :style="{ gridTemplateColumns: `auto repeat(${seg.block.width}, 1.25ch)` }">
          <template v-for="(it, ii) in layout(seg.block)" :key="ii">
            <div v-if="it.kind === 'rule'" class="vop-rule"
              :style="{ gridRow: it.row, gridColumn: `1 / span ${seg.block.width + 1}` }" />
            <span v-else-if="it.kind === 'op'" class="vop-op" :style="{ gridRow: it.row, gridColumn: 1 }">{{ it.text }}</span>
            <span v-else class="vop-cell" :class="{ 'vop-missing': it.missing, 'vop-dot': it.dot }"
              :style="{ gridRow: it.row, gridColumn: it.col }">{{ it.text }}</span>
          </template>
        </div>
      </div>
    </template>
  </div>
</template>

<style scoped>
.vop {
  display: grid;
  row-gap: 0.35em;
  align-items: center;
  padding: 0.25em 0.5em;
}
.vop-op {
  padding-right: 0.4em;
  text-align: center;
  color: var(--color-indigo-600);
}
.vop-cell {
  position: relative;
  text-align: center;
}
/* Binlik noktası rakamın sağ altına, sütun genişliğini değiştirmeden */
.vop-dot::after {
  content: '.';
  position: absolute;
  right: -0.2ch;
  bottom: 0;
}
/* Eksik rakam: bir rakam genişliğinde kutu */
.vop-missing {
  justify-self: center;
  width: 1ch;
  height: 1em;
  border-radius: 0.15em;
  background: var(--color-slate-700);
}
.vop-rule {
  border-top: 3px solid var(--color-slate-700);
  height: 0;
}
</style>
