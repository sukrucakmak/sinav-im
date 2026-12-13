<template>
  <div class="rounded-2xl bg-white border border-slate-200 p-4">
    <div class="flex items-center gap-2 text-sm font-semibold text-slate-500">
      <UIcon :name="icon" class="size-4" />
      {{ label }}
    </div>
    <div class="mt-2 text-3xl font-extrabold text-slate-900 tabular">{{ value }}</div>
    <div v-if="hint" class="mt-1 text-xs text-slate-500">{{ hint }}</div>
  </div>
</template>

<script setup lang="ts">
defineProps<{ label: string, value: string | number, icon: string, hint?: string }>()
</script>
