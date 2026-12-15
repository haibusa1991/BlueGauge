<script lang="ts" setup>
import { OnyxAppLayout } from 'sit-onyx'
import { provide } from 'vue'
import { RouterView } from 'vue-router'

import ApplicationTopBar from '@/components/molecules/application-top-bar/ApplicationTopBar.vue'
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
  </OnyxAppLayout>
</template>

<style scoped>
.app-layout {
  inline-size: 100%;
}

.app-layout :deep(.onyx-app__page) {
  inline-size: 100%;
  max-inline-size: 1600px;
  margin-inline: auto;
}
</style>
