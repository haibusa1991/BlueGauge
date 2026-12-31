import { expect, test } from '@playwright/test'

import { openDashboard } from './fixtures/consent'
import { damCodes, mockDamApi } from './fixtures/dams'
import { seedVersionedStorage } from './fixtures/storage'

const updateRoute = '**/api/v1/dams/last-update'
const credit = 'Данните са предоставени от НИМХ'

test.use({ timezoneId: 'America/Los_Angeles' })
test.beforeEach(async ({ page }) => {
  await mockDamApi(page)
})

test('fetches once and translates the calendar date and GitHub link without reloading', async ({
  page,
}) => {
  const release = Promise.withResolvers<void>()
  const requests: string[] = []
  await page.route(updateRoute, async (route) => {
    requests.push(route.request().method())
    await release.promise
    await route.fallback()
  })

  const footer = page.getByRole('contentinfo')
  const link = footer.getByRole('link')
  try {
    await openDashboard(page)
    await expect.poll(() => requests).toEqual(['GET'])
    await expect(footer).toHaveText(credit)
    await expect(link).toHaveAccessibleName('BlueGauge в GitHub')
    await expect(link).toHaveAttribute('href', 'https://github.com/haibusa1991/BlueGauge')
    await expect(link.locator('svg')).toBeVisible()
  } finally {
    release.resolve()
  }

  await expect(footer.locator('time')).toHaveAttribute('datetime', '2026-12-03')
  await expect(footer).toContainText('Последни данни: 3 декември 2026 г.')

  await page.locator('.language-selector').getByRole('combobox').click()
  await page.getByRole('option', { name: 'English', exact: true }).click()
  await expect(footer.getByText('Data provided by NIMH', { exact: true })).toBeVisible()
  await expect(footer).toContainText('Last data update: 3 December 2026')
  await expect(link).toHaveAccessibleName('BlueGauge on GitHub')
  await page.getByRole('switch').click()
  await expect(page.getByRole('switch')).toBeChecked()
  expect(requests).toEqual(['GET'])
})

for (const status of [201, 204, 404, 500]) {
  test(`silently omits the update label and date on HTTP ${status}`, async ({ page }) => {
    await page.route(updateRoute, (route) =>
      route.fulfill(status === 204 ? { status } : { status, json: '2026-12-03' }),
    )
    const updateResponse = page.waitForResponse(updateRoute)
    await openDashboard(page)
    const response = await updateResponse
    await response.finished()

    const footer = page.getByRole('contentinfo')
    await expect(footer).toHaveText(credit)
    await expect(footer.getByRole('link')).toBeVisible()
    await expect(page.locator('.onyx-toast-message')).toHaveCount(0)
  })
}

test('matches the header background and divider when switching themes', async ({ page }) => {
  await openDashboard(page)
  const footer = page.getByRole('contentinfo')
  const header = page.locator('.application-top-bar')
  for (const theme of ['light', 'dark']) {
    if (theme === 'dark') await page.getByRole('switch').click()
    await expect(page.locator('html')).toHaveCSS('color-scheme', theme)
    const colours = await header.evaluate((bar) => ({
      background: getComputedStyle(bar).backgroundColor,
      divider: getComputedStyle(bar, '::after').backgroundColor,
    }))
    await expect(footer).toHaveCSS('background-color', colours.background)
    await expect(footer).toHaveCSS('border-top-color', colours.divider)
    await expect(footer).toHaveCSS('border-top-width', '1px')
  }
})

for (const width of [375, 1440, 3440]) {
  test(`aligns the footer with the header at the bottom of a short page at ${width}px`, async ({
    page,
  }) => {
    await page.setViewportSize({ width, height: 900 })
    await openDashboard(page)
    const footer = page.getByRole('contentinfo')
    await expect(footer.locator('time')).toBeVisible()
    await page.evaluate(() => document.fonts.ready.then(() => undefined))

    const bar = (await footer.boundingBox())!
    expect(bar.width).toBe(width)
    expect(bar.y + bar.height).toBe(900)
    const row = footer.locator('.footer-content')
    const header = page.locator('.application-top-bar .onyx-nav-bar__content')
    const rowWidth = Math.min(width, 1600)
    expect(await row.boundingBox()).toMatchObject({ width: rowWidth, x: (width - rowWidth) / 2 })
    for (const side of ['padding-left', 'padding-right']) {
      const padding = await header.evaluate(
        (el, side) => getComputedStyle(el).getPropertyValue(side),
        side,
      )
      await expect(row).toHaveCSS(side, padding)
    }

    const left = (await footer.getByText(credit, { exact: true }).boundingBox())!
    const logo = (await footer.getByRole('link').boundingBox())!
    const right = (await footer.locator('.last-update').boundingBox())!
    expect(logo.x + logo.width / 2).toBeCloseTo(width / 2)
    expect(left.x + left.width).toBeLessThanOrEqual(logo.x)
    expect(logo.x + logo.width).toBeLessThanOrEqual(right.x)
    expect(left.y + left.height / 2).toBeCloseTo(logo.y + logo.height / 2)
    expect(right.y + right.height / 2).toBeCloseTo(logo.y + logo.height / 2)
    expect(await footer.evaluate((el) => el.scrollWidth)).toBe(width)
  })
}

test('scrolls the header away and reveals the footer after the historical chart', async ({
  page,
}) => {
  await page.setViewportSize({ width: 375, height: 667 })
  await page.clock.setFixedTime(new Date('2026-12-05T12:00:00Z'))
  await seedVersionedStorage(page, {
    'bluegauge.damCodes': JSON.stringify(damCodes.slice(0, 4)),
    'bluegauge.historicalPeriod': JSON.stringify({ id: 'lastWeek' }),
  })
  await openDashboard(page)
  const card = page.locator('.historical-dam-card')
  await expect(card.locator('canvas')).toBeVisible()
  const header = page.locator('.application-top-bar')
  const footer = page.getByRole('contentinfo')
  await expect(header).toBeInViewport({ ratio: 1 })
  await expect(footer).not.toBeInViewport()
  await footer.scrollIntoViewIfNeeded()
  await expect(footer).toBeInViewport({ ratio: 1 })
  await expect(header).not.toBeInViewport()
  const chart = (await card.boundingBox())!
  const bar = (await footer.boundingBox())!
  expect(chart.y + chart.height).toBeLessThanOrEqual(bar.y)

  await page.evaluate(() => window.scrollTo(0, 0))
  await expect(header).toBeInViewport({ ratio: 1 })
})

test('keeps the repository link keyboard accessible during a catalogue error', async ({ page }) => {
  await page.route('**/api/v1/dams', (route) => route.fulfill({ status: 503 }))
  await openDashboard(page)
  await expect(page.locator('.onyx-toast-message')).toBeVisible()
  const footer = page.getByRole('contentinfo')
  await expect(footer.locator('time')).toBeVisible()
  const link = footer.getByRole('link')
  await link.focus()
  await page.keyboard.press('Shift+Tab')
  await page.keyboard.press('Tab')
  await expect(link).toBeFocused()
  await expect(link).not.toHaveCSS('outline-width', '0px')
  await link.click({ trial: true })
})
