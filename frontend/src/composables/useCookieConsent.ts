import { inject, readonly, ref } from 'vue'
import type { InjectionKey } from 'vue'

export const preferenceStorageKeys = {
  locale: 'bluegauge.locale',
  theme: 'bluegauge.theme',
  damCodes: 'bluegauge.damCodes',
  period: 'bluegauge.historicalPeriod',
}

const versionKey = 'bluegauge.version'
const consentKey = 'bluegauge.cookieConsent'

export type ConsentChoice = 'granted' | 'declined'
export type PreferenceStorage = Pick<Storage, 'getItem' | 'setItem'>

export function createCookieConsent(applicationVersion: string) {
  const decision = ref<ConsentChoice | 'pending'>('pending')
  let getStorage: (() => Storage) | undefined

  const storage: PreferenceStorage = {
    getItem(key) {
      return getStorage?.().getItem(key) ?? null
    },
    setItem(key, value) {
      getStorage?.().setItem(key, value)
    },
  }

  function enableStorage() {
    getStorage = () => window.localStorage

    try {
      const localStorage = getStorage()
      if (localStorage.getItem(versionKey) === applicationVersion) return

      for (const key of Object.values(preferenceStorageKeys)) localStorage.removeItem(key)
      localStorage.setItem(versionKey, applicationVersion)
    } catch {
      // Storage errors should not prevent the dashboard from opening.
    }
  }

  function choose(choice: ConsentChoice) {
    if (choice === 'granted') {
      enableStorage()
      try {
        storage.setItem(consentKey, choice)
      } catch {
        // The dashboard still opens when browser storage is unavailable.
      }
    } else {
      getStorage = undefined
    }

    decision.value = choice
  }

  try {
    if (window.localStorage.getItem(consentKey) === 'granted') {
      enableStorage()
      decision.value = 'granted'
    }
  } catch {
    // An unreadable consent record leaves the modal open.
  }

  return { decision: readonly(decision), storage, choose }
}

export const cookieConsentKey: InjectionKey<ReturnType<typeof createCookieConsent>> = Symbol(
  'BlueGauge cookie consent',
)

export function useCookieConsent() {
  return inject(cookieConsentKey)!
}
