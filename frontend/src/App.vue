<script lang="ts" setup>
import { OnyxAppLayout } from 'sit-onyx'
import { provide } from 'vue'
import { RouterView } from 'vue-router'

import ApplicationFooter from '@/components/molecules/application-footer/ApplicationFooter.vue'
import ApplicationTopBar from '@/components/molecules/application-top-bar/ApplicationTopBar.vue'
import BackToTopButton from '@/components/molecules/back-to-top-button/BackToTopButton.vue'
import { createDamSelection, damSelectionKey } from '@/composables/useDamSelection'
import { useErrorToast } from '@/composables/useErrorToast'
import { createPeriodSelection, periodSelectionKey } from '@/composables/usePeriodSelection'
import { usePreferences } from '@/composables/usePreferences'
import { messages } from '@/i18n/messages'

const { locale, theme, setLocale, setTheme } = usePreferences()
const { showError } = useErrorToast()
const periodSelection = createPeriodSelection()
const damSelection = createDamSelection(periodSelection, () => {
  showError(messages[locale.value].dams.catalogueError)
})

provide(damSelectionKey, damSelection)
provide(periodSelectionKey, periodSelection)
</script>

<template>
  <OnyxAppLayout class="app-layout onyx-grid-center">
    <template #navBar>
      <ApplicationTopBar
        :locale="locale"
        :theme="theme"
        @change-locale="setLocale"
        @change-theme="setTheme"
      />
    </template>

    <RouterView />
    <ApplicationFooter :locale="locale" />
  </OnyxAppLayout>
  <BackToTopButton />
</template>

<style scoped>
.app-layout {
  --app-content-max-width: 1600px;
  inline-size: 100%;
  block-size: auto;
  min-block-size: 100dvh;
}

.app-layout :deep(.onyx-app__page) {
  display: grid;
  grid-template-rows: 1fr auto;
  overflow: visible;
}

.app-layout :deep(.onyx-page) {
  block-size: auto;
  max-inline-size: var(--app-content-max-width);
  margin-inline: auto;
}

/* Keep persistent errors clear of the footer link. */
.app-layout :deep(.onyx-toast) {
  bottom: var(--onyx-nav-bar-height);
  max-height: calc(100% - var(--onyx-nav-bar-height) - var(--onyx-spacing-xl));
}
</style>
