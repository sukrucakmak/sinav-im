<template>
  <span class="inline-flex flex-wrap gap-1">
    <UBadge v-if="user.role === 'ADMIN'" color="primary" variant="subtle" size="sm" icon="i-lucide-shield-check">Yönetici</UBadge>
    <UBadge v-if="user.hasGoogle" color="neutral" variant="outline" size="sm">Google</UBadge>
    <UBadge v-if="user.hasPassword" color="neutral" variant="outline" size="sm" icon="i-lucide-key-round">Şifre</UBadge>
  </span>
</template>

<script setup lang="ts">
import type { AdminUserRow } from '~/utils/types'

defineProps<{ user: Pick<AdminUserRow, 'role' | 'hasGoogle' | 'hasPassword'> }>()
</script>
