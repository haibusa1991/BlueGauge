<script lang="ts" setup>
import { OnyxIcon } from 'sit-onyx'

import githubMark from '@/assets/github-mark.svg?raw'
import { useLastUpdate } from '@/composables/useLastUpdate'
import type { Locale } from '@/i18n/languages'

import bg from './locales/bg.json'
import en from './locales/en.json'

const props = defineProps<{ locale: Locale }>()

const messages = { bg, en }
const lastUpdate = useLastUpdate(() => props.locale)
</script>

<template>
  <footer class="application-footer onyx-text">
    <div class="footer-content onyx-grid-container">
      <span>{{ messages[locale].applicationFooter.credit }}</span>
      <a
        class="repository-link"
        href="https://github.com/haibusa1991/BlueGauge"
        :aria-label="messages[locale].applicationFooter.repositoryLabel"
      >
        <OnyxIcon :icon="githubMark" aria-hidden="true" />
      </a>
      <span v-if="lastUpdate" class="last-update">
        {{ messages[locale].applicationFooter.lastUpdate }}
        <time :datetime="lastUpdate.date">{{ lastUpdate.label }}</time>
      </span>
    </div>
  </footer>
</template>

<style scoped>
.application-footer {
  background-color: var(--onyx-color-base-background-blank);
  border-block-start: var(--onyx-1px-in-rem) solid var(--onyx-color-component-border-neutral);
  color: var(--onyx-color-text-icons-neutral-intense);
}

.footer-content {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto minmax(0, 1fr);
  align-items: center;
  gap: var(--onyx-spacing-2xs);
  max-inline-size: var(--app-content-max-width);
  min-block-size: var(--onyx-nav-bar-height);
  padding: var(--onyx-spacing-2xs) var(--onyx-grid-margin);
  overflow-wrap: anywhere;
}

.repository-link {
  display: flex;
  padding: var(--onyx-spacing-2xs);
  color: inherit;
}

.repository-link:focus-visible {
  outline: 2px solid currentColor;
}

.last-update {
  text-align: end;
}

.last-update time {
  display: inline-block;
  text-wrap: balance;
}
</style>
