import { devices, expect, test } from '@playwright/test'
import type { Page } from '@playwright/test'
import { iconFullscreen, iconFullscreenExit } from '@sit-onyx/icons'

import { openDashboard } from './fixtures/consent'
import { mockDamApi } from './fixtures/dams'
import { seedVersionedStorage } from './fixtures/storage'

const range = { from: '2026-12-01', to: '2026-12-03' }
const today = '2026-12-15'
const viewports = [
  { width: 375, height: 667 },
  { width: 768, height: 1024 },
  { width: 1440, height: 900 },
]

test.use({ timezoneId: 'America/Los_Angeles' })
test.beforeEach(async ({ page }) => {
  await page.clock.setFixedTime(new Date('2026-12-14T22:30:00Z'))
})

async function restoreHistory(
  page: Page,
  codes: string[],
  locale: 'bg' | 'en' = 'en',
  theme: 'light' | 'dark' = 'light',
) {
  await seedVersionedStorage(page, {
    'bluegauge.damCodes': JSON.stringify(codes),
    'bluegauge.locale': locale,
    'bluegauge.theme': theme,
    'bluegauge.historicalPeriod': JSON.stringify({
      id: 'customPeriod',
      customPeriod: range,
      customDay: '2026-12-02',
    }),
  })
}

async function choosePeriod(page: Page, name: string) {
  await page.getByRole('combobox', { name: 'Period', exact: true }).click()
  await page.getByRole('option', { name, exact: true }).click()
}

async function observeCanvas(page: Page) {
  await page.addInitScript(() => {
    const canvasContext = CanvasRenderingContext2D.prototype
    const { arc, clearRect, fillText } = canvasContext
    canvasContext.clearRect = function (...args) {
      if (this.canvas.closest('.history-chart')) this.canvas.dataset.drawnText = ''
      clearRect.apply(this, args)
    }
    canvasContext.arc = function (...args) {
      const [x, y, radius] = args
      if (radius === 2 && this.canvas.closest('.history-chart')) {
        this.canvas.dataset.lastPoint = JSON.stringify({ x, y })
        this.canvas.dataset.pointColour = String(this.fillStyle)
      }
      arc.apply(this, args)
    }
    canvasContext.fillText = function (...args) {
      if (this.canvas.closest('.history-chart')) {
        this.canvas.dataset.drawnText = (this.canvas.dataset.drawnText ?? '') + '\n' + args[0]
      }
      fillText.apply(this, args)
    }
  })
}

test('draws translated axes and tooltips, redraws the theme and fetches today’s history', async ({
  page,
}) => {
  const requests = await mockDamApi(page)
  await restoreHistory(page, ['BATA'])
  await observeCanvas(page)
  await openDashboard(page)

  const card = page.locator('.historical-dam-card')
  const legend = card.locator('.history-legend')
  const canvas = card.locator('canvas')
  await expect(canvas).toBeVisible()
  await expect(legend).toHaveText('Batak')
  await expect(canvas).toHaveAttribute('data-drawn-text', /Observation date/)
  await expect(canvas).toHaveAttribute('data-drawn-text', /Filling level/)
  expect(requests).toEqual(
    expect.arrayContaining([
      { endpoint: 'latest', query: { dam: 'BATA' } },
      { endpoint: 'historical', query: { dam: 'BATA', ...range } },
    ]),
  )
  const swatch = legend.locator('.history-colour')
  const initialColour = await swatch.evaluate(
    (element) => getComputedStyle(element).backgroundColor,
  )
  const initialPointColour = await canvas.getAttribute('data-point-colour')
  expect(initialPointColour).toBeTruthy()
  await page.getByRole('switch').click()
  await expect
    .poll(() => swatch.evaluate((element) => getComputedStyle(element).backgroundColor))
    .not.toBe(initialColour)
  await expect.poll(() => canvas.getAttribute('data-point-colour')).not.toBe(initialPointColour)

  async function hoverLastPoint() {
    const point = await canvas.getAttribute('data-last-point')
    if (!point) throw new Error('The chart has no painted point to hover')
    await canvas.hover({ position: JSON.parse(point) })
  }
  await hoverLastPoint()
  await expect(canvas).toHaveAttribute('data-drawn-text', /3 December 2026\nBatak\n0\.00%/)

  await page.locator('.language-selector').getByRole('combobox').click()
  await page.getByRole('option', { name: 'Български', exact: true }).click()
  await expect(card.getByRole('heading')).toHaveText('Нива за периода')
  await expect(legend).toHaveText('Батак')
  await hoverLastPoint()
  await expect(canvas).toHaveAttribute('data-drawn-text', /3 декември 2026 г\.\nБатак\n0,00%/)
  expect(requests).toHaveLength(2)

  await page.locator('.language-selector').getByRole('combobox').click()
  await page.getByRole('option', { name: 'English', exact: true }).click()
  await choosePeriod(page, 'Custom day')
  await expect(card.locator('.history-reading dd')).toHaveText('Unavailable')
  await expect(canvas).toHaveCount(0)
  await expect(card.getByRole('button', { name: 'Fullscreen', exact: true })).toHaveCount(0)
  await page.getByRole('switch').click()
  const picker = page.locator('.onyx-date-picker-v2')
  await picker.getByRole('button', { name: 'Toggle selection popover', exact: true }).click()
  await picker.getByRole('button', { name: 'Tuesday, December 15, 2026' }).click()
  await expect(card.locator('.history-reading dd')).toHaveText('64.82%')
  expect(requests).toHaveLength(4)
  expect(requests.at(-1)).toEqual({
    endpoint: 'historical',
    query: { dam: 'BATA', from: today, to: today },
  })
  await choosePeriod(page, 'Custom period')
  await expect(canvas).toBeVisible()
})

for (const outcome of ['empty', 'failure'] as const) {
  const scenario =
    outcome === 'failure' ? 'the history request fails' : 'selected dams have no history'
  test(`keeps current measurements visible when ${scenario}`, async ({ page }) => {
    await restoreHistory(page, ['BATA'])
    await mockDamApi(page, {
      historical(route) {
        if (outcome === 'failure') return route.fulfill({ status: 503 })
        return route.fulfill({ json: { BATA: {} } })
      },
    })
    await openDashboard(page)

    await expect(page.locator('.current-dam-card .filling-value')).toHaveText('64.82%')
    const card = page.locator('.historical-dam-card')
    await expect(card.getByRole('status')).toHaveText(
      'No filling measurements available for this period.',
    )
    await expect(card.locator('canvas')).toHaveCount(0)
    await expect(card.getByRole('button', { name: 'Fullscreen', exact: true })).toHaveCount(0)
  })
}

test('switches fullscreen icons and restores the chart size on either exit path', async ({
  page,
}) => {
  await mockDamApi(page)
  await restoreHistory(page, ['BATA'])
  await openDashboard(page)

  const card = page.locator('.historical-dam-card')
  const canvas = card.locator('canvas')
  const period = card.locator('.history-period')
  const enter = card.getByRole('button', { name: 'Fullscreen', exact: true })
  const exit = card.getByRole('button', { name: 'Exit fullscreen', exact: true })
  const fullscreenCard = page.locator('.historical-dam-card:fullscreen')
  const canvasHeight = () => canvas.evaluate((element) => element.clientHeight)
  const [enterIcon, exitIcon] = await page.evaluate(
    (icons) =>
      icons.map((icon) => {
        const element = document.createElement('span')
        element.innerHTML = icon
        return element.innerHTML
      }),
    [iconFullscreen, iconFullscreenExit],
  )

  await expect(canvas).toBeVisible()
  await expect(enter).toHaveText('')
  await expect(enter.locator('.onyx-icon')).toHaveJSProperty('innerHTML', enterIcon)
  const headingBounds = (await card.getByRole('heading').boundingBox())!
  const buttonBounds = (await enter.boundingBox())!
  const periodBounds = (await period.boundingBox())!
  const headingCenter = headingBounds.y + headingBounds.height / 2
  const buttonCenter = buttonBounds.y + buttonBounds.height / 2
  expect(buttonBounds.x).toBeGreaterThanOrEqual(headingBounds.x + headingBounds.width)
  expect(Math.abs(buttonCenter - headingCenter)).toBeLessThan(1)
  expect(periodBounds.y).toBeGreaterThanOrEqual(buttonBounds.y + buttonBounds.height)

  const inlineHeight = await canvasHeight()
  const inlinePeriod = await period.innerText()

  await enter.click()
  await expect(fullscreenCard).toBeVisible()
  await expect(exit).toHaveText('')
  await expect(exit.locator('.onyx-icon')).toHaveJSProperty('innerHTML', exitIcon)
  await expect(period).toHaveText(inlinePeriod)
  await expect(card.locator('.history-legend')).toHaveText('Batak')
  await expect.poll(canvasHeight).toBeGreaterThan(inlineHeight)

  await exit.click()
  await expect(fullscreenCard).toHaveCount(0)
  await expect(enter.locator('.onyx-icon')).toHaveJSProperty('innerHTML', enterIcon)
  await expect.poll(canvasHeight).toBe(inlineHeight)

  await enter.click()
  await expect(fullscreenCard).toBeVisible()
  await page.evaluate(() => document.exitFullscreen())
  await expect(enter.locator('.onyx-icon')).toHaveJSProperty('innerHTML', enterIcon)
  await expect.poll(canvasHeight).toBe(inlineHeight)
})

test('keeps the chart inline when fullscreen is unavailable', async ({ page }) => {
  await mockDamApi(page)
  await restoreHistory(page, ['BATA'])
  await page.addInitScript(() => {
    Object.defineProperty(document, 'fullscreenEnabled', { value: false })
  })
  await openDashboard(page)

  const card = page.locator('.historical-dam-card')
  await expect(card.locator('canvas')).toBeVisible()
  await expect(card.getByRole('button', { name: 'Fullscreen', exact: true })).toHaveCount(0)
})

test.describe('mobile fullscreen orientation', () => {
  const { viewport, isMobile, hasTouch } = devices['Pixel 7']
  test.use({ viewport, isMobile, hasTouch })

  for (const outcome of ['allowed', 'denied'] as const) {
    test(`keeps the fullscreen chart usable when the landscape request is ${outcome}`, async ({
      page,
    }) => {
      await mockDamApi(page)
      await restoreHistory(page, ['BATA'], 'bg', 'dark')
      await page.addInitScript((lockOutcome) => {
        Object.defineProperty(screen.orientation, 'lock', {
          value: async (orientation: OrientationLockType) => {
            document.fullscreenElement?.setAttribute('data-requested-orientation', orientation)
            if (lockOutcome === 'denied') throw new DOMException('Orientation lock denied')
          },
        })
      }, outcome)
      const pageErrors: Error[] = []
      page.on('pageerror', (error) => pageErrors.push(error))
      await openDashboard(page)

      const card = page.locator('.historical-dam-card')
      const enter = card.getByRole('button', { name: 'На цял екран', exact: true })
      const exit = card.getByRole('button', { name: 'Изход от цял екран', exact: true })

      await enter.tap()
      await expect(page.locator('.historical-dam-card:fullscreen')).toBeVisible()
      await expect(card).toHaveAttribute('data-requested-orientation', 'landscape')
      await expect(card.locator('canvas')).toBeVisible()
      await exit.tap()
      await expect(enter).toBeVisible()
      expect(pageErrors).toEqual([])
    })
  }
})

for (const locale of ['en', 'bg'] as const) {
  for (const theme of ['light', 'dark'] as const) {
    test(`fits a four-dam chart in ${locale} and ${theme} mode`, async ({ page }) => {
      await mockDamApi(page)
      await restoreHistory(page, ['SRBA', 'HRSM', 'ALST', 'GBSP'], locale, theme)
      await openDashboard(page)
      const card = page.locator('.historical-dam-card')
      const canvas = card.locator('canvas')
      const legend = card.locator('.history-legend li')
      await expect(legend).toHaveCount(4)
      await expect(canvas).toBeVisible()

      for (const viewport of viewports) {
        await page.setViewportSize(viewport)
        await expect
          .poll(() =>
            canvas.evaluate((element) =>
              Math.abs(element.clientWidth - (element.parentElement?.clientWidth ?? 0)),
            ),
          )
          .toBeLessThanOrEqual(1)
        expect(
          await card.evaluate((element) => ({
            documentFits: document.documentElement.scrollWidth <= innerWidth,
            cardFits: element.scrollWidth <= element.clientWidth + 1,
          })),
        ).toEqual({ documentFits: true, cardFits: true })
        if (viewport.width === 375) {
          expect(
            await legend.evaluateAll(
              (items) => new Set(items.map((item) => item.getBoundingClientRect().top)).size,
            ),
          ).toBeGreaterThan(1)
        }
      }
    })
  }
}
