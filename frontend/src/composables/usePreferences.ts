import { computed, inject, readonly, ref } from 'vue'
import type { InjectionKey } from 'vue'

import { isLocale, languages } from '@/i18n/languages'
import type { Locale } from '@/i18n/languages'

import bg from '@/i18n/bg.json'
import de from '@/i18n/de.json'
import en from '@/i18n/en.json'
import es from '@/i18n/es.json'
import it from '@/i18n/it.json'

const localeKey = 'bluegauge.locale'
const themeKey = 'bluegauge.theme'
const messages = { bg, de, en, es, it }

export type Theme = 'light' | 'dark'

function readPreference(key: string) {
  try {
    return window.localStorage.getItem(key)
  } catch {
    return null
  }
}

export function createPreferences(showError: (message: string) => void) {
  const savedLocale = readPreference(localeKey)
  const savedTheme = readPreference(themeKey)
  const locale = ref<Locale>(isLocale(savedLocale) ? savedLocale : 'bg')
  const themeOverride = ref<Theme | null>(
    savedTheme === 'light' || savedTheme === 'dark' ? savedTheme : null,
  )

  const systemScheme = window.matchMedia?.('(prefers-color-scheme: dark)')
  const systemIsDark = ref(systemScheme?.matches ?? false)
  const theme = computed<Theme>(
    () => themeOverride.value ?? (systemIsDark.value ? 'dark' : 'light'),
  )

  function updateSystemTheme(event: MediaQueryListEvent) {
    systemIsDark.value = event.matches
  }

  systemScheme?.addEventListener('change', updateSystemTheme)

  function persistPreference(key: string, value: string) {
    try {
      window.localStorage.setItem(key, value)
    } catch {
      showError(messages[locale.value].preferences.saveError)
    }
  }

  function setLocale(value: Locale | null | undefined) {
    if (!isLocale(value)) return

    locale.value = value
    persistPreference(localeKey, value)
  }

  function setTheme(value: Theme) {
    themeOverride.value = value
    persistPreference(themeKey, value)
  }

  return {
    locale: readonly(locale),
    theme,
    onyxLocale: computed(
      () => languages.find((language) => language.value === locale.value)?.onyxLocale ?? 'bg-BG',
    ),
    setLocale,
    setTheme,
    dispose: () => systemScheme?.removeEventListener('change', updateSystemTheme),
  }
}

export const preferencesKey: InjectionKey<ReturnType<typeof createPreferences>> =
  Symbol('BlueGauge preferences')

export function usePreferences() {
  const preferences = inject(preferencesKey)

  if (!preferences) {
    throw new Error('BlueGauge preferences have not been provided.')
  }

  return preferences
}
