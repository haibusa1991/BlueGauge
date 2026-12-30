import { expect, test } from '@playwright/test'

import bg from '../src/components/molecules/cookie-consent-modal/locales/bg.json' with { type: 'json' }
import en from '../src/components/molecules/cookie-consent-modal/locales/en.json' with { type: 'json' }
import { agreeToStorage, consentStorageKey } from './fixtures/consent'
import { mockDamApi } from './fixtures/dams'
import { applicationVersion, seedVersionedStorage } from './fixtures/storage'

const savedPreferences = {
  'bluegauge.locale': 'en',
  'bluegauge.theme': 'dark',
  'bluegauge.damCodes': JSON.stringify(['ISKA']),
  'bluegauge.historicalPeriod': JSON.stringify({ id: 'lastWeek' }),
}

test.use({ colorScheme: 'light', locale: 'en-US' })

test.beforeEach(async ({ page }) => {
  await mockDamApi(page)
})

test('restores saved preferences and keeps changes in memory when the visitor declines', async ({
  page,
}) => {
  await seedVersionedStorage(page, savedPreferences)
  await page.goto('/')

  const modal = page.getByRole('dialog', { name: en.title })
  const decline = modal.getByRole('button', { name: en.decline, exact: true })
  const agree = modal.getByRole('button', { name: en.agree, exact: true })
  await expect(modal).toBeVisible()
  await expect(modal).toHaveAttribute('lang', 'en')
  await expect(modal).toHaveAccessibleDescription(en.description)
  await expect(modal.getByRole('button')).toHaveCount(2)
  await page.mouse.click(5, 5)
  await page.keyboard.press('Escape')
  await expect(modal).toBeVisible()

  await decline.focus()
  await page.keyboard.press('Tab')
  await expect(agree).toBeFocused()
  await page.keyboard.press('Shift+Tab')
  await expect(decline).toBeFocused()
  await page.keyboard.press('Enter')
  await expect(modal).toBeHidden()

  const language = page.locator('.language-selector').getByRole('combobox')
  const theme = page.getByRole('switch')
  const dams = page.getByRole('combobox', { name: 'Dams', exact: true })
  const period = page.getByRole('combobox', { name: 'Period', exact: true })
  await expect(language).toHaveValue('English')
  await expect(theme).toBeChecked()
  await expect(dams).toHaveValue('Iskar')
  await expect(period).toHaveValue('Last week')

  await theme.click()
  await expect(theme).not.toBeChecked()
  await dams.click()
  await page.getByRole('option', { name: 'Batak', exact: true }).click()
  await expect(page.locator('.current-dam-card').getByRole('heading')).toHaveText([
    'Iskar',
    'Batak',
  ])
  await dams.press('Escape')
  await period.click()
  await page.getByRole('option', { name: 'Last month', exact: true }).click()
  await expect(period).toHaveValue('Last month')
  await language.click()
  await page.getByRole('option', { name: 'Български', exact: true }).click()
  await expect(language).toHaveValue('Български')

  const expectedStorage = {
    ...savedPreferences,
    'bluegauge.version': applicationVersion,
    [consentStorageKey]: null,
  }
  const retained = await page.evaluate((keys) => {
    return Object.fromEntries(keys.map((key) => [key, localStorage.getItem(key)]))
  }, Object.keys(expectedStorage))
  expect(retained).toEqual(expectedStorage)

  await page.reload()
  await expect(modal).toBeVisible()
})

test('remembers agreement and restores preferences on reload without prompting', async ({
  page,
  context,
}) => {
  await seedVersionedStorage(page, { ...savedPreferences, [consentStorageKey]: 'false' })
  await page.goto('/')
  const modal = page.getByRole('dialog', { name: en.title })
  await expect(modal).toBeVisible()

  await agreeToStorage(page)
  await expect(modal).toBeHidden()
  await expect(page.getByRole('combobox', { name: 'Language' })).toHaveValue('English')
  await expect(page.getByRole('switch')).toBeChecked()
  await expect(page.getByRole('combobox', { name: 'Dams', exact: true })).toHaveValue('Iskar')
  await expect(page.getByRole('combobox', { name: 'Period', exact: true })).toHaveValue('Last week')
  expect(await page.evaluate((key) => localStorage.getItem(key), consentStorageKey)).toBe('true')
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
  await page.addInitScript(
    (values) => {
      for (const [key, value] of Object.entries(values)) localStorage.setItem(key, value)
    },
    { ...savedPreferences, 'bluegauge.version': '0.9.0', [consentStorageKey]: 'true' },
  )

  await page.goto('/')
  await expect(page.getByRole('combobox', { name: 'Език' })).toHaveValue('Български')
  await expect(page.getByRole('switch')).not.toBeChecked()
  await expect(page.getByRole('combobox', { name: 'Период', exact: true })).toHaveValue('Вчера')
  await expect(page.getByRole('dialog', { name: en.title })).toBeHidden()
  expect(
    await page.evaluate(
      (key) => [localStorage.getItem('bluegauge.version'), localStorage.getItem(key)],
      consentStorageKey,
    ),
  ).toEqual([applicationVersion, 'true'])
})

test('opens the dashboard when storage is blocked even after agreement', async ({ page }) => {
  await page.addInitScript(() => {
    Object.defineProperty(window, 'localStorage', {
      get() {
        throw new DOMException('Storage unavailable', 'SecurityError')
      },
    })
  })
  await page.goto('/')
  await agreeToStorage(page)
  await expect(page.getByRole('combobox', { name: 'Период', exact: true })).toHaveValue('Вчера')
  const theme = page.getByRole('switch')
  await theme.click()
  await expect(theme).toBeChecked()
  await expect(page.locator('.onyx-toast-message--danger')).toContainText(
    'Настройките не можаха да бъдат запазени.',
  )
})

test.describe('Bulgarian browser', () => {
  test.use({ locale: 'bg-BG', viewport: { width: 320, height: 568 } })

  test('supports both translated choices on a narrow screen', async ({ page }) => {
    await page.goto('/')
    const modal = page.getByRole('dialog', { name: bg.title })
    const agree = modal.getByRole('button', { name: bg.agree, exact: true })
    const decline = modal.getByRole('button', { name: bg.decline, exact: true })
    await expect(modal).toHaveAttribute('lang', 'bg')
    await expect(modal).toBeInViewport({ ratio: 1 })
    await decline.click()
    await expect(modal).toBeHidden()

    await page.reload()
    await agree.scrollIntoViewIfNeeded()
    await expect(agree).toBeInViewport({ ratio: 0.99 })
    await agree.click()
    await expect(modal).toBeHidden()
  })
})
