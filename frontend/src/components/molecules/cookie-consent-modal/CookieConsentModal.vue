<script lang="ts" setup>
import { OnyxBottomBar, OnyxButton, OnyxModal } from 'sit-onyx'
import { ref } from 'vue'

import { consentStorageKey, useCookieConsent } from '@/composables/useCookieConsent'

import bg from './locales/bg.json'
import en from './locales/en.json'

const { storage } = useCookieConsent()
const isOpen = ref(true)
const locale = navigator.language.toLowerCase().split('-')[0] === 'bg' ? 'bg' : 'en'

const messages = { bg, en }

try {
  isOpen.value = storage.getItem(consentStorageKey) !== 'true'
} catch {
  // An unreadable consent record leaves the modal open.
}

function agree() {
  try {
    storage.setItem(consentStorageKey, 'true')
  } catch {
    // The modal can still close if browser storage is unavailable.
  }

  isOpen.value = false
}
</script>

<template>
  <OnyxModal
    :open="isOpen"
    :label="messages[locale].title"
    :lang="locale"
    class="cookie-consent-modal"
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
            @click="isOpen = false"
          />
          <OnyxButton :label="messages[locale].agree" @click="agree" />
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
