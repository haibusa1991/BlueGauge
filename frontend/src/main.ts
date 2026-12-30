import '@fontsource-variable/source-sans-3'
import 'sit-onyx/style.css'
import 'sit-onyx/global.css'

import { createApp, watch, watchEffect } from 'vue'
import { createOnyx } from 'sit-onyx'
import bgBG from 'sit-onyx/locales/bg-BG.json'

import { version as applicationVersion } from '../package.json'
import App from './App.vue'
import { cookieConsentKey, createCookieConsent } from './composables/useCookieConsent'
import { useErrorToast } from './composables/useErrorToast'
import { createPreferences, preferencesKey } from './composables/usePreferences'
import router from './router'

const app = createApp(App)
const consent = createCookieConsent(applicationVersion)
const preferences = createPreferences(consent.storage, (message) => {
  app.runWithContext(useErrorToast).showError(message)
})
const stopPreferenceRestore = watch(
  consent.decision,
  (decision) => {
    if (decision === 'granted') preferences.restore()
  },
  { immediate: true, flush: 'sync' },
)
const stopDocumentSync = watchEffect(() => {
  document.documentElement.lang = preferences.locale.value
  document.documentElement.classList.toggle('dark', preferences.theme.value === 'dark')
})

app.provide(cookieConsentKey, consent)
app.provide(preferencesKey, preferences)
app.onUnmount(() => {
  stopPreferenceRestore()
  stopDocumentSync()
  preferences.dispose()
})

app.use(router)
app.use(
  createOnyx({
    router,
    i18n: {
      locale: preferences.onyxLocale,
      messages: { 'bg-BG': bgBG },
    },
  }),
)
app.mount('#app')
