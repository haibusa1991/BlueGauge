<script lang="ts" setup>
import { OnyxSelect } from 'sit-onyx'

import { languages } from '@/i18n/languages'
import type { Locale } from '@/i18n/languages'

import bg from './locales/bg.json'
import de from './locales/de.json'
import en from './locales/en.json'
import es from './locales/es.json'
import it from './locales/it.json'

defineProps<{ locale: Locale }>()

const emit = defineEmits<{ change: [locale: Locale | null | undefined] }>()

const messages = { bg, de, en, es, it }
const options = [...languages]
</script>

<template>
  <OnyxSelect
    class="language-selector onyx-density-compact"
    :model-value="locale"
    :options="options"
    :label="{ label: messages[locale].languageSelector.label, hidden: true }"
    :list-label="messages[locale].languageSelector.listLabel"
    alignment="right"
    hide-clear-icon
    @update:model-value="emit('change', $event)"
  />
</template>

<style scoped>
.language-selector {
  width: 100%;
  --onyx-form-element-v2-outline-color: var(--onyx-color-component-focus-primary);
}
</style>
