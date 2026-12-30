import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { consentStorageKey, createCookieConsent, preferenceStorageKeys } from '../useCookieConsent'

const applicationVersion = '1.0.0'
const versionKey = 'bluegauge.version'
const { locale, theme, damCodes, period } = preferenceStorageKeys

beforeEach(() => localStorage.clear())
afterEach(() => vi.restoreAllMocks())

describe('cookie consent storage', () => {
  it.each([null, 'false'])('reads preferences when consent is %s and blocks writes', (consent) => {
    localStorage.setItem(versionKey, '0.9.0')
    localStorage.setItem(theme, 'dark')
    if (consent !== null) localStorage.setItem(consentStorageKey, consent)

    const setItem = vi.spyOn(Storage.prototype, 'setItem')
    const removeItem = vi.spyOn(Storage.prototype, 'removeItem')
    const { storage } = createCookieConsent(applicationVersion)

    expect(storage.getItem(theme)).toBe('dark')
    storage.setItem(theme, 'light')

    expect(setItem).not.toHaveBeenCalled()
    expect(removeItem).not.toHaveBeenCalled()
    expect(storage.getItem(versionKey)).toBe('0.9.0')
    expect(storage.getItem(consentStorageKey)).toBe(consent)
  })

  it('enables writes when the user agrees and keeps preferences for the current version', () => {
    localStorage.setItem(versionKey, applicationVersion)
    localStorage.setItem(theme, 'dark')
    const { storage } = createCookieConsent(applicationVersion)

    storage.setItem(consentStorageKey, 'true')

    expect(localStorage.getItem(consentStorageKey)).toBe('true')
    expect(storage.getItem(theme)).toBe('dark')
    storage.setItem(theme, 'light')
    expect(localStorage.getItem(theme)).toBe('light')
  })

  it.each([false, true])(
    'resets outdated preferences and keeps consent and unrelated data (already accepted: %s)',
    (alreadyAccepted) => {
      localStorage.setItem(versionKey, '0.9.0')
      localStorage.setItem(locale, 'en')
      localStorage.setItem(theme, 'dark')
      localStorage.setItem(damCodes, '["ISKA"]')
      localStorage.setItem(period, '{"id":"lastWeek"}')
      localStorage.setItem('another-app.preference', 'keep')
      if (alreadyAccepted) localStorage.setItem(consentStorageKey, 'true')

      const { storage } = createCookieConsent(applicationVersion)
      if (!alreadyAccepted) storage.setItem(consentStorageKey, 'true')

      expect(storage.getItem(locale)).toBeNull()
      expect(storage.getItem(theme)).toBeNull()
      expect(storage.getItem(damCodes)).toBeNull()
      expect(storage.getItem(period)).toBeNull()
      expect(storage.getItem(versionKey)).toBe(applicationVersion)
      expect(storage.getItem(consentStorageKey)).toBe('true')
      expect(storage.getItem('another-app.preference')).toBe('keep')
    },
  )
})
