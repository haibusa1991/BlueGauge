<script lang="ts" setup>
import { OnyxAppLayout } from 'sit-onyx'
import { RouterView } from 'vue-router'

import ApplicationFooter from '@/components/molecules/application-footer/ApplicationFooter.vue'
import ApplicationTopBar from '@/components/molecules/application-top-bar/ApplicationTopBar.vue'
import BackToTopButton from '@/components/molecules/back-to-top-button/BackToTopButton.vue'
import CookieConsentModal from '@/components/molecules/cookie-consent-modal/CookieConsentModal.vue'
import { useCookieConsent } from '@/composables/useCookieConsent'
import { usePreferences } from '@/composables/usePreferences'

const { locale, theme, setLocale, setTheme } = usePreferences()
const { decision, choose } = useCookieConsent()
const consentLocale = navigator.language.toLowerCase().split('-')[0] === 'bg' ? 'bg' : 'en'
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
  <CookieConsentModal
    :open="decision === 'pending'"
    :locale="consentLocale"
    @choose="choose"
  />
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
