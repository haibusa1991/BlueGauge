<script lang="ts" setup>
import { OnyxBottomBar, OnyxButton, OnyxModal } from 'sit-onyx'

import type { ConsentChoice } from '@/composables/useCookieConsent'
import type { Locale } from '@/i18n/languages'

import bg from './locales/bg.json'
import en from './locales/en.json'

defineProps<{ open: boolean; locale: Locale }>()
const emit = defineEmits<{ choose: [choice: ConsentChoice] }>()

const messages = { bg, en }
</script>

<template>
  <OnyxModal
    :open="open"
    :label="messages[locale].title"
    :lang="locale"
    non-dismissible
  >
    <template #description>{{ messages[locale].description }}</template>

    <template #footer>
      <OnyxBottomBar>
        <div class="cookie-consent-actions">
          <OnyxButton
            :label="messages[locale].decline"
            color="neutral"
            mode="plain"
            @click="emit('choose', 'declined')"
          />
          <OnyxButton
            :label="messages[locale].agree"
            @click="emit('choose', 'granted')" />
        </div>
      </OnyxBottomBar>
    </template>
  </OnyxModal>
</template>

<style scoped>

.cookie-consent-actions {
  display: flex;
  gap: var(--onyx-density-xs);
}
</style>
