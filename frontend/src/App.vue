<script lang="ts" setup>
import { OnyxAppLayout } from 'sit-onyx'
import { RouterView } from 'vue-router'

import ApplicationTopBar from '@/components/molecules/application-top-bar/ApplicationTopBar.vue'
import { usePreferences } from '@/composables/usePreferences'

const { locale, theme, setLocale, setTheme } = usePreferences()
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
  max-inline-size: 1600px;
  margin-inline: auto;
}
</style>
