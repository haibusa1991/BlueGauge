import { inject } from 'vue'
import type { InjectionKey } from 'vue'

export const preferenceStorageKeys = {
  locale: 'bluegauge.locale',
  theme: 'bluegauge.theme',
  damCodes: 'bluegauge.damCodes',
  period: 'bluegauge.historicalPeriod',
}

const versionKey = 'bluegauge.version'
export const consentStorageKey = 'hasUserAcceptedCookies'

export type PreferenceStorage = Pick<Storage, 'getItem' | 'setItem'>

export function createCookieConsent(applicationVersion: string) {
  const storage: PreferenceStorage = {
    getItem(key) {
      return window.localStorage.getItem(key)
    },
    setItem(key, value) {
      const localStorage = window.localStorage
      const acceptingCookies = key === consentStorageKey && value === 'true'
      if (!acceptingCookies && localStorage.getItem(consentStorageKey) !== 'true') return

      localStorage.setItem(key, value)
      if (acceptingCookies) resetPreferencesOnVersionChange(localStorage)
    },
  }

  function resetPreferencesOnVersionChange(localStorage: Storage) {
    if (localStorage.getItem(versionKey) === applicationVersion) return

    for (const key of Object.values(preferenceStorageKeys)) localStorage.removeItem(key)
    localStorage.setItem(versionKey, applicationVersion)
  }

  try {
    const localStorage = window.localStorage
    if (localStorage.getItem(consentStorageKey) === 'true') {
      resetPreferencesOnVersionChange(localStorage)
    }
  } catch {
    // Storage errors should not prevent the dashboard from opening.
  }

  return { storage }
}

export const cookieConsentKey: InjectionKey<ReturnType<typeof createCookieConsent>> = Symbol(
  'BlueGauge cookie consent',
)

export function useCookieConsent() {
  return inject(cookieConsentKey)!
}
