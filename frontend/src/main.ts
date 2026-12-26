import '@fontsource-variable/source-sans-3'
import 'sit-onyx/style.css'
import 'sit-onyx/global.css'

import { createApp, watchEffect } from 'vue'
import { createOnyx } from 'sit-onyx'
import bgBG from 'sit-onyx/locales/bg-BG.json'

import { version as applicationVersion } from '../package.json'
import App from './App.vue'
import { useErrorToast } from './composables/useErrorToast'
import { createPreferences, preferencesKey } from './composables/usePreferences'
import router from './router'

const versionKey = 'bluegauge.version'
try {
  const storage = window.localStorage
  if (storage.getItem(versionKey) !== applicationVersion) {
    storage.clear()
    storage.setItem(versionKey, applicationVersion)
  }
} catch {
}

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
      messages: { 'bg-BG': bgBG },
    },
  }),
)
app.mount('#app')
