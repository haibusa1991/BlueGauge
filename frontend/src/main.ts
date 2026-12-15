import '@fontsource-variable/source-sans-3'
import 'sit-onyx/style.css'
import 'sit-onyx/global.css'

import { createApp, watchEffect } from 'vue'
import { createOnyx } from 'sit-onyx'
import bgBG from 'sit-onyx/locales/bg-BG.json'
import deDE from 'sit-onyx/locales/de-DE.json'
import esES from 'sit-onyx/locales/es-ES.json'
import itIT from 'sit-onyx/locales/it-IT.json'

import App from './App.vue'
import { useErrorToast } from './composables/useErrorToast'
import { createPreferences, preferencesKey } from './composables/usePreferences'
import router from './router'

const app = createApp(App)
const preferences = createPreferences((message) => {
  app.runWithContext(useErrorToast).showError(message)
})
const stopDocumentSync = watchEffect(() => {
  document.documentElement.lang = preferences.locale.value
  document.documentElement.classList.toggle('dark', preferences.theme.value === 'dark')
})

app.provide(preferencesKey, preferences)
app.onUnmount(() => {
  stopDocumentSync()
  preferences.dispose()
})

app.use(router)
app.use(
  createOnyx({
    router,
    i18n: {
      locale: preferences.onyxLocale,
      messages: { 'bg-BG': bgBG, 'de-DE': deDE, 'es-ES': esES, 'it-IT': itIT },
    },
  }),
)
app.mount('#app')
