<script lang="ts" setup>
import { iconMoon, iconSunny } from '@sit-onyx/icons'
import { OnyxIcon, OnyxSwitch } from 'sit-onyx'

import type { Theme } from '@/composables/usePreferences'
import type { Locale } from '@/i18n/languages'

import bg from './locales/bg.json'
import de from './locales/de.json'
import en from './locales/en.json'
import es from './locales/es.json'
import it from './locales/it.json'

defineProps<{ locale: Locale; theme: Theme }>()

const emit = defineEmits<{ change: [theme: Theme] }>()

const messages = { bg, de, en, es, it }
</script>

<template>
  <div class="theme-chooser">
    <OnyxIcon :icon="iconSunny" size="16px" />
    <OnyxSwitch
      class="theme-switch"
      :label="{ label: messages[locale].themeChooser.darkModeLabel, hidden: true }"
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
