<script lang="ts" setup>
import { OnyxIcon, OnyxNavBar } from 'sit-onyx'

import logo from '@/assets/bluegauge-logo.svg?raw'
import type { Theme } from '@/composables/usePreferences'
import type { Locale } from '@/i18n/languages'

import LanguageSelector from '../language-selector/LanguageSelector.vue'
import ThemeChooser from '../theme-chooser/ThemeChooser.vue'

defineProps<{ locale: Locale; theme: Theme }>()

const emit = defineEmits<{
  changeLocale: [locale: Locale | null | undefined]
  changeTheme: [theme: Theme]
}>()
</script>

<template>
  <OnyxNavBar
    app-name="BlueGauge"
    class="application-top-bar"
    :app-area="{ link: '/' }"
    :mobile="false"
  >
    <template #appArea>
      <span class="brand onyx-text--large">
        <OnyxIcon :icon="logo" size="32px" />
        <span>BlueGauge</span>
      </span>
    </template>

    <template #globalContextArea>
      <div class="onyx-grid preferences">
        <LanguageSelector
          class="onyx-grid-span-2 onyx-grid-xs-span-3"
          :locale="locale"
          @change="emit('changeLocale', $event)"
        />
        <ThemeChooser
          class="onyx-grid-span-2 theme"
          :theme="theme"
          :locale="locale"
          @change="emit('changeTheme', $event)"
        />
      </div>
    </template>
  </OnyxNavBar>
</template>

<style scoped>
.application-top-bar {
  inline-size: 100%;
  height: auto;
  min-height: var(--onyx-nav-bar-height);
}

/* The navbar already establishes the Onyx grid variables on its content container. */
.application-top-bar :deep(.onyx-nav-bar__content) {
  grid-template-columns: repeat(var(--onyx-grid-columns), minmax(0, 1fr));
  grid-template-areas: none;
  gap: var(--onyx-grid-gutter);
  max-inline-size: var(--app-content-max-width);
  min-height: var(--onyx-nav-bar-height);
  margin-inline: auto;
}

.application-top-bar :deep(.onyx-nav-bar__app) {
  grid-area: 1 / 1 / auto / span 2;
  justify-self: start;
  border-right: 0;
  padding: 1rem;
}

.application-top-bar :deep(.onyx-nav-bar__context) {
  display: contents;
}

.brand {
  display: flex;
  align-items: center;
  gap: var(--onyx-spacing-2xs);
  white-space: nowrap;
}

.preferences {
  grid-column: -6 / -1;
  grid-row: 1;
  grid-template-columns: subgrid;
  align-items: center;
}

.theme {
  justify-self: end;
}

@container (width < 577px) {
  .application-top-bar :deep(.onyx-nav-bar__content) {
    height: auto;
    row-gap: var(--onyx-spacing-4xs);
    padding-block-end: 0.5rem;
  }

  .preferences {
    grid-column: 1 / -1;
    grid-row: 2;
  }
}
</style>
