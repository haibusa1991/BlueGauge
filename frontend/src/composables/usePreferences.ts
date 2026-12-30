import { computed, inject, readonly, ref } from 'vue'
import type { InjectionKey } from 'vue'

import { isLocale, languages } from '@/i18n/languages'
import type { Locale } from '@/i18n/languages'

import bg from '@/i18n/bg.json'
import en from '@/i18n/en.json'

import { preferenceStorageKeys } from './useCookieConsent'
import type { PreferenceStorage } from './useCookieConsent'

const { locale: localeKey, theme: themeKey } = preferenceStorageKeys
const messages = { bg, en }

export type Theme = 'light' | 'dark'

export function createPreferences(
  storage: PreferenceStorage,
  showError: (message: string) => void,
) {
  const locale = ref<Locale>('bg')
  const themeOverride = ref<Theme | null>(null)

  const systemScheme = window.matchMedia?.('(prefers-color-scheme: dark)')
  const systemIsDark = ref(systemScheme?.matches ?? false)
  const theme = computed<Theme>(
    () => themeOverride.value ?? (systemIsDark.value ? 'dark' : 'light'),
  )

  function updateSystemTheme(event: MediaQueryListEvent) {
    systemIsDark.value = event.matches
  }

  systemScheme?.addEventListener('change', updateSystemTheme)

  function readPreference(key: string) {
    try {
      return storage.getItem(key)
    } catch {
      return null
    }
  }

  function restore() {
    const savedLocale = readPreference(localeKey)
    if (isLocale(savedLocale)) locale.value = savedLocale

    const savedTheme = readPreference(themeKey)
    if (savedTheme === 'light' || savedTheme === 'dark') themeOverride.value = savedTheme
  }

  function persistPreference(key: string, value: string) {
    try {
      storage.setItem(key, value)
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
    restore,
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
