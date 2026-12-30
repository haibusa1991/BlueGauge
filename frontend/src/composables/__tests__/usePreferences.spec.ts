import { mount } from '@vue/test-utils'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { defineComponent, h } from 'vue'

import { createPreferences, preferencesKey, usePreferences } from '../usePreferences'

const localeKey = 'bluegauge.locale'
const themeKey = 'bluegauge.theme'

function stubSystemTheme(matches: boolean) {
  const scheme = Object.assign(new EventTarget(), { matches })
  vi.stubGlobal(
    'matchMedia',
    vi.fn(() => scheme),
  )

  return (isDark: boolean) => {
    scheme.dispatchEvent(Object.assign(new Event('change'), { matches: isDark }))
  }
}

function setup() {
  const showError = vi.fn<(message: string) => void>()
  const preferences = createPreferences(localStorage, showError)
  preferences.restore()
  cleanups.push(preferences.dispose)
  return { preferences, showError }
}

const cleanups: (() => void)[] = []

beforeEach(() => {
  localStorage.clear()
  stubSystemTheme(false)
})

afterEach(() => {
  cleanups.splice(0).forEach((dispose) => dispose())
  vi.restoreAllMocks()
  vi.unstubAllGlobals()
})

describe('application preferences', () => {
  it.each([false, true])('defaults to Bulgarian and follows the OS (dark=%s)', (dark) => {
    const changeSystemTheme = stubSystemTheme(dark)
    const { preferences } = setup()

    expect(preferences.locale.value).toBe('bg')
    expect(preferences.onyxLocale.value).toBe('bg-BG')
    expect(preferences.theme.value).toBe(dark ? 'dark' : 'light')
    expect(localStorage.length).toBe(0)

    changeSystemTheme(!dark)
    expect(preferences.theme.value).toBe(dark ? 'light' : 'dark')
    expect(localStorage.length).toBe(0)
  })

  it('keeps a valid locale when the stored theme is invalid', () => {
    localStorage.setItem(localeKey, 'en')
    localStorage.setItem(themeKey, 'sepia')

    const { preferences } = setup()

    expect(preferences.locale.value).toBe('en')
    expect(preferences.theme.value).toBe('light')
  })

  it('keeps a valid saved theme when the locale is invalid', () => {
    localStorage.setItem(localeKey, 'de')
    localStorage.setItem(themeKey, 'dark')

    const { preferences } = setup()

    expect(preferences.locale.value).toBe('bg')
    expect(preferences.theme.value).toBe('dark')
  })

  it('persists each explicit change and ignores an empty selection', () => {
    const changeSystemTheme = stubSystemTheme(true)
    const { preferences } = setup()

    preferences.setLocale('en')
    preferences.setLocale(null)
    preferences.setLocale(undefined)
    expect(preferences.locale.value).toBe('en')
    expect(preferences.onyxLocale.value).toBe('en-US')
    expect(localStorage.getItem(localeKey)).toBe('en')
    expect(localStorage.getItem(themeKey)).toBeNull()

    preferences.setTheme('light')
    changeSystemTheme(false)
    changeSystemTheme(true)
    expect(preferences.theme.value).toBe('light')
    expect(localStorage.getItem(themeKey)).toBe('light')
    expect(localStorage.getItem(localeKey)).toBe('en')
  })

  it('stops reacting to OS changes after disposal', () => {
    const changeSystemTheme = stubSystemTheme(false)
    const { preferences } = setup()

    preferences.dispose()
    changeSystemTheme(true)

    expect(preferences.theme.value).toBe('light')
  })

  it('falls back on blocked reads and reports blocked writes in the active locale', () => {
    vi.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw new DOMException('Storage unavailable', 'SecurityError')
    })
    vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new DOMException('Storage unavailable', 'QuotaExceededError')
    })
    const { preferences, showError } = setup()

    expect(preferences.locale.value).toBe('bg')
    expect(preferences.theme.value).toBe('light')
    expect(showError).not.toHaveBeenCalled()

    preferences.setLocale('en')
    preferences.setTheme('dark')

    expect(preferences.locale.value).toBe('en')
    expect(preferences.theme.value).toBe('dark')
    expect(showError.mock.calls).toEqual([
      ['Your preferences could not be saved.'],
      ['Your preferences could not be saved.'],
    ])
  })

  it('updates independent consumers from the same injected instance', async () => {
    const { preferences } = setup()
    const Consumer = defineComponent({
      setup() {
        const { locale, theme } = usePreferences()
        return () => h('span', `${locale.value}/${theme.value}`)
      },
    })
    const view = mount(
      defineComponent(() => () => h('div', [h(Consumer), h(Consumer)])),
      {
        global: { provide: { [preferencesKey as symbol]: preferences } },
      },
    )
    try {
      expect(view.findAll('span').map((node) => node.text())).toEqual(['bg/light', 'bg/light'])
      preferences.setLocale('en')
      preferences.setTheme('dark')
      await view.vm.$nextTick()
      expect(view.findAll('span').map((node) => node.text())).toEqual(['en/dark', 'en/dark'])
    } finally {
      view.unmount()
    }
  })
})
