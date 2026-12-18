import { expect, test } from '@playwright/test'
import type { Page } from '@playwright/test'

import { mockDamApi } from './fixtures/dams'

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
  await page.addInitScript(
    ({ codes, locale, theme, range }) => {
      localStorage.setItem('bluegauge.damCodes', JSON.stringify(codes))
      localStorage.setItem('bluegauge.locale', locale)
      localStorage.setItem('bluegauge.theme', theme)
      localStorage.setItem(
        'bluegauge.historicalPeriod',
        JSON.stringify({
          id: 'customPeriod',
          customPeriod: range,
          customDay: '2026-12-02',
        }),
      )
    },
    { codes, locale, theme, range },
  )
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

test('draws translated axes and tooltips, redraws the theme and shares today’s request', async ({
  page,
}) => {
  const requests = await mockDamApi(page)
  await restoreHistory(page, ['BATAK'])
  await observeCanvas(page)
  await page.goto('/')

  const card = page.locator('.historical-dam-card')
  const legend = card.locator('.history-legend')
  const canvas = card.locator('canvas')
  await expect(canvas).toBeVisible()
  await expect(legend).toHaveText('Batak')
  await expect(canvas).toHaveAttribute('data-drawn-text', /Observation date/)
  await expect(canvas).toHaveAttribute('data-drawn-text', /Filling level/)
  expect(requests).toEqual(
    expect.arrayContaining([
      { dam: 'BATAK', from: today, to: today },
      { dam: 'BATAK', ...range },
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
  await expect(card.getByRole('heading')).toHaveText('Нива на запълване за периода')
  await expect(legend).toHaveText('Батак')
  await hoverLastPoint()
  await expect(canvas).toHaveAttribute('data-drawn-text', /3 декември 2026 г\.\nБатак\n0,00%/)
  expect(requests).toHaveLength(2)

  await page.locator('.language-selector').getByRole('combobox').click()
  await page.getByRole('option', { name: 'English', exact: true }).click()
  await choosePeriod(page, 'Custom day')
  await expect(card.locator('.history-reading dd')).toHaveText('Unavailable')
  await expect(canvas).toHaveCount(0)
  await page.getByRole('switch').click()
  const picker = page.locator('.onyx-date-picker-v2')
  await picker.getByRole('button', { name: 'Toggle selection popover', exact: true }).click()
  await picker.getByRole('button', { name: 'Tuesday, December 15, 2026' }).click()
  await expect(card.locator('.history-reading dd')).toHaveText('64.82%')
  expect(requests).toHaveLength(3)
  await choosePeriod(page, 'Custom period')
  await expect(canvas).toBeVisible()
})

for (const outcome of ['empty', 'failure'] as const) {
  const scenario =
    outcome === 'failure' ? 'the history request fails' : 'selected dams have no history'
  test(`keeps current measurements visible when ${scenario}`, async ({ page }) => {
    await restoreHistory(page, ['BATAK'])
    await mockDamApi(page, (route, query) => {
      if (query.get('from') === range.from) {
        if (outcome === 'failure') return route.fulfill({ status: 503 })
        return route.fulfill({
          json: [
            {
              BATAK: {
                currentLevel: 64.82,
                currentInflow: 4.5,
                currentOutflow: 6.75,
                currentTrend: null,
                historicalLevels: {},
              },
            },
            {
              ISKAR: {
                currentLevel: 78.45,
                currentInflow: 12.35,
                currentOutflow: 8.2,
                currentTrend: 'INCREASING',
                historicalLevels: { '2026-12-01': 78.15 },
              },
            },
          ],
        })
      }
    })
    await page.goto('/')

    await expect(page.locator('.current-dam-card .filling-value')).toHaveText('64.82%')
    const card = page.locator('.historical-dam-card')
    await expect(card.getByRole('status')).toHaveText(
      'No filling measurements available for this period.',
    )
    await expect(card.locator('canvas')).toHaveCount(0)
  })
}

for (const locale of ['en', 'bg'] as const) {
  for (const theme of ['light', 'dark'] as const) {
    test(`fits a four-dam chart in ${locale} and ${theme} mode`, async ({ page }) => {
      await mockDamApi(page)
      await restoreHistory(
        page,
        [
          'SRECHENSKA_BARA',
          'HRISTO_SMIRNENSKI',
          'ALEXANDAR_STAMBOLIYSKI',
          'BOLYAM_BEGLIK_SHIROKA_POLYANA',
        ],
        locale,
        theme,
      )
      await page.goto('/')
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
