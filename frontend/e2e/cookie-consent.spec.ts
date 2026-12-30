import { expect, test } from '@playwright/test'
import type { Page } from '@playwright/test'

import { agreeToStorage } from './fixtures/consent'
import { mockDamApi } from './fixtures/dams'
import { applicationVersion } from './fixtures/storage'

const savedPreferences = {
  'bluegauge.version': applicationVersion,
  'bluegauge.locale': 'en',
  'bluegauge.theme': 'dark',
  'bluegauge.damCodes': JSON.stringify(['ISKA']),
  'bluegauge.historicalPeriod': JSON.stringify({ id: 'lastWeek' }),
}

async function observeStorage(page: Page, blocked = false) {
  await page.addInitScript(
    ({ preferences, blocked }) => {
      const storage = window.localStorage
      if (!storage.getItem('bluegauge.version')) {
        for (const [key, value] of Object.entries(preferences)) storage.setItem(key, value)
      }

      const reads: string[] = []
      const originalGetItem = Storage.prototype.getItem
      Storage.prototype.getItem = function (key) {
        if (this === storage) reads.push(key)
        return originalGetItem.call(this, key)
      }
      Object.defineProperty(window, 'localStorageReads', { value: reads })

      let accessCount = 0
      Object.defineProperty(window, 'localStorageAccessCount', { get: () => accessCount })
      Object.defineProperty(window, 'localStorage', {
        get() {
          accessCount++
          if (blocked) throw new DOMException('Storage unavailable', 'SecurityError')
          return storage
        },
      })
    },
    { preferences: savedPreferences, blocked },
  )
}

function storageAccessCount(page: Page) {
  return page.evaluate(() => Reflect.get(window, 'localStorageAccessCount'))
}

function storageReads(page: Page) {
  return page.evaluate(() => Reflect.get(window, 'localStorageReads'))
}

test.use({ colorScheme: 'light', locale: 'en-US' })

test.beforeEach(async ({ page }) => {
  await mockDamApi(page)
})

test('only reads the consent flag when the visitor declines', async ({ page, context }) => {
  await observeStorage(page)
  await page.goto('/')

  const modal = page.getByRole('dialog', { name: 'Cookie preferences' })
  const decline = modal.getByRole('button', { name: 'Do not agree', exact: true })
  const agree = modal.getByRole('button', { name: 'Agree', exact: true })
  await expect(modal).toBeVisible()
  await expect(modal).toHaveAttribute('lang', 'en')
  await expect(modal).toHaveAccessibleDescription(
    'We use cookies to remember your preferences. Choose ‘Agree’ to save them for your next visit. You can also continue without saving.',
  )
  await expect(modal.getByRole('button')).toHaveCount(2)
  await page.mouse.click(5, 5)
  await page.keyboard.press('Escape')
  await expect(modal).toBeVisible()
  expect(await storageReads(page)).toEqual(['bluegauge.cookieConsent'])

  await decline.focus()
  await page.keyboard.press('Tab')
  await expect(agree).toBeFocused()
  await page.keyboard.press('Shift+Tab')
  await expect(decline).toBeFocused()
  await page.keyboard.press('Enter')
  await expect(modal).toBeHidden()
  await page.keyboard.press('Tab')
  await expect(page.getByRole('link', { name: 'Към началната страница' })).toBeFocused()

  const language = page.getByRole('combobox', { name: 'Език' })
  const theme = page.getByRole('switch')
  await expect(language).toHaveValue('Български')
  await expect(theme).not.toBeChecked()
  await expect(page.getByRole('combobox', { name: 'Язовири', exact: true })).toHaveValue('')
  await expect(page.getByRole('combobox', { name: 'Период', exact: true })).toHaveValue('Вчера')

  await language.click()
  await page.getByRole('option', { name: 'English', exact: true }).click()
  await theme.click()
  await page.getByRole('combobox', { name: 'Dams', exact: true }).click()
  await page.getByRole('option', { name: 'Batak', exact: true }).click()
  await page.getByRole('combobox', { name: 'Period', exact: true }).click()
  await page.getByRole('option', { name: 'Last month', exact: true }).click()
  await expect(theme).toBeChecked()
  await expect(page.locator('.current-dam-card').getByRole('heading')).toHaveText('Batak')
  await expect(page.getByRole('combobox', { name: 'Period', exact: true })).toHaveValue(
    'Last month',
  )
  expect(await storageAccessCount(page)).toBe(1)
  expect(await storageReads(page)).toEqual(['bluegauge.cookieConsent'])
  const retained = await page.evaluate(
    (keys) => {
      return Object.fromEntries(keys.map((key) => [key, localStorage.getItem(key)]))
    },
    [...Object.keys(savedPreferences), 'bluegauge.cookieConsent'],
  )
  expect(retained).toEqual({ ...savedPreferences, 'bluegauge.cookieConsent': null })
  expect(await context.cookies()).toEqual([])

  await page.reload()
  await expect(modal).toBeVisible()
  expect(await storageReads(page)).toEqual(['bluegauge.cookieConsent'])
})

test('remembers agreement and restores preferences on reload without prompting', async ({
  page,
  context,
}) => {
  await observeStorage(page)
  await page.goto('/')
  const modal = page.getByRole('dialog', { name: 'Cookie preferences' })
  await expect(modal).toBeVisible()
  expect(await storageReads(page)).toEqual(['bluegauge.cookieConsent'])

  await agreeToStorage(page)
  await expect(modal).toBeHidden()
  await expect(page.getByRole('combobox', { name: 'Language' })).toHaveValue('English')
  await expect(page.getByRole('switch')).toBeChecked()
  await expect(page.getByRole('combobox', { name: 'Dams', exact: true })).toHaveValue('Iskar')
  await expect(page.getByRole('combobox', { name: 'Period', exact: true })).toHaveValue('Last week')
  expect(await page.evaluate(() => localStorage.getItem('bluegauge.cookieConsent'))).toBe('granted')
  expect(await context.cookies()).toEqual([])

  await page.getByRole('switch').click()
  await expect(page.getByRole('switch')).not.toBeChecked()
  expect(await page.evaluate(() => localStorage.getItem('bluegauge.theme'))).toBe('light')

  await page.reload()
  await expect(page.getByRole('combobox', { name: 'Language' })).toHaveValue('English')
  await expect(page.getByRole('switch')).not.toBeChecked()
  await expect(page.getByRole('combobox', { name: 'Dams', exact: true })).toHaveValue('Iskar')
  await expect(page.getByRole('combobox', { name: 'Period', exact: true })).toHaveValue('Last week')
  await expect(modal).toBeHidden()
})

test('keeps agreement when an app version change resets preferences', async ({ page }) => {
  await page.addInitScript((preferences) => {
    for (const [key, value] of Object.entries(preferences)) localStorage.setItem(key, value)
    localStorage.setItem('bluegauge.version', '0.9.0')
    localStorage.setItem('bluegauge.cookieConsent', 'granted')
  }, savedPreferences)

  await page.goto('/')
  await expect(page.getByRole('combobox', { name: 'Език' })).toHaveValue('Български')
  await expect(page.getByRole('switch')).not.toBeChecked()
  await expect(page.getByRole('combobox', { name: 'Период', exact: true })).toHaveValue('Вчера')
  await expect(page.getByRole('dialog', { name: 'Cookie preferences' })).toBeHidden()
  expect(
    await page.evaluate(() => [
      localStorage.getItem('bluegauge.version'),
      localStorage.getItem('bluegauge.cookieConsent'),
    ]),
  ).toEqual([applicationVersion, 'granted'])
})

test('opens the dashboard when storage is blocked even after agreement', async ({ page }) => {
  await observeStorage(page, true)
  await page.goto('/')
  await agreeToStorage(page)
  await expect(page.getByRole('combobox', { name: 'Период', exact: true })).toHaveValue('Вчера')
  expect(await storageAccessCount(page)).toBeGreaterThan(0)
  const theme = page.getByRole('switch')
  await theme.click()
  await expect(theme).toBeChecked()
  await expect(page.locator('.onyx-toast-message--danger')).toContainText(
    'Настройките не можаха да бъдат запазени.',
  )
})

test.describe('Bulgarian browser', () => {
  test.use({ locale: 'bg-BG', viewport: { width: 320, height: 568 } })

  test('shows translated actions within the mobile viewport', async ({ page }) => {
    await page.goto('/')
    const modal = page.getByRole('dialog', { name: 'Настройки за бисквитки' })
    const agree = modal.getByRole('button', { name: 'Съгласен съм', exact: true })
    const decline = modal.getByRole('button', { name: 'Не съм съгласен', exact: true })
    await expect(modal).toHaveAttribute('lang', 'bg')
    await expect(modal).toBeInViewport({ ratio: 1 })
    await expect(agree).toBeInViewport({ ratio: 1 })
    await expect(decline).toBeInViewport({ ratio: 1 })
    await agree.click()
    await expect(modal).toBeHidden()
  })
})
