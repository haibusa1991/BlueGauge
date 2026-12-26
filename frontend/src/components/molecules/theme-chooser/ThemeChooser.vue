<script lang="ts" setup>
import { iconMoon, iconSunny } from '@sit-onyx/icons'
import { OnyxIcon, OnyxSwitch } from 'sit-onyx'

import type { Theme } from '@/composables/usePreferences'

defineProps<{ theme: Theme }>()

const emit = defineEmits<{ change: [theme: Theme] }>()
</script>

<template>
  <div class="theme-chooser">
    <OnyxIcon :icon="iconSunny" size="16px" />
    <OnyxSwitch
      class="theme-switch"
      :label="{ label: 'Swith theme', hidden: true }"
      :model-value="theme === 'dark'"
      @update:model-value="emit('change', $event ? 'dark' : 'light')"
    />
    <OnyxIcon :icon="iconMoon" size="16px" />
  </div>
</template>

<style scoped>
.theme-chooser {
  display: flex;
  align-items: center;
  gap: var(--onyx-spacing-4xs);
  color: var(--onyx-color-text-icons-neutral-medium);
}

.theme-switch:not(:has(:deep(.onyx-switch__input:checked))):not(:hover) {
  --onyx-switch-toggle-background-color: var(--onyx-color-base-neutral-400);
}
</style>
