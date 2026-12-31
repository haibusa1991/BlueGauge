import { expect, test } from '@playwright/test'
import type { Page } from '@playwright/test'

import { openDashboard } from './fixtures/consent'
import { damCodes, mockDamApi } from './fixtures/dams'
import { seedVersionedStorage } from './fixtures/storage'

const today = '2026-12-15'
const yesterday = '2026-12-14'
const viewports = [
  { width: 375, height: 667, columns: 1 },
  { width: 639, height: 800, columns: 1 },
  { width: 640, height: 800, columns: 2 },
  { width: 768, height: 1024, columns: 2 },
  { width: 1199, height: 900, columns: 2 },
  { width: 1200, height: 900, columns: 4 },
  { width: 1440, height: 900, columns: 4 },
] as const

test.use({ timezoneId: 'America/Los_Angeles' })
test.beforeEach(async ({ page }) => {
  await page.clock.setFixedTime(new Date('2026-12-14T22:30:00Z'))
})

async function restoreSelection(
  page: Page,
  codes: string[],
  locale: 'bg' | 'en' = 'en',
  theme: 'light' | 'dark' = 'light',
) {
  await seedVersionedStorage(page, {
    'bluegauge.damCodes': JSON.stringify(codes),
    'bluegauge.historicalPeriod': JSON.stringify({ id: 'yesterday', customDay: today }),
    'bluegauge.locale': locale,
    'bluegauge.theme': theme,
  })
}

test('removes a dam from the dashboard selection when its latest card is closed', async ({
  page,
}) => {
  await mockDamApi(page)
  await restoreSelection(page, ['BATA', 'ISKA'])
  await openDashboard(page)

  const cards = page.locator('.current-dam-card')
  const tags = page.locator('.selected-dams').getByRole('listitem')
  await expect(cards.getByRole('heading')).toHaveText(['Batak', 'Iskar'])

  await cards.getByRole('button', { name: 'Remove Batak from selection' }).click()
  await expect(cards.getByRole('heading')).toHaveText(['Iskar'])
  await expect(tags).toHaveText(['Iskar'])

  await page.reload()
  await expect(cards.getByRole('heading')).toHaveText(['Iskar'])

  await cards.getByRole('button', { name: 'Remove Iskar from selection' }).click()
  await expect(cards).toHaveCount(0)
  await expect(tags).toHaveCount(0)

  await page.getByRole('combobox', { name: 'Dams', exact: true }).press('ArrowDown')
  const batakOption = page.getByRole('option', { name: 'Batak', exact: true })
  await expect(batakOption).toHaveAttribute('aria-checked', 'false')
  await batakOption.click()
  await expect(cards.getByRole('heading')).toHaveText(['Batak'])
  await expect(tags).toHaveText(['Batak'])
})

test('preserves the chart, existing readings and scroll position when adding or removing a dam', async ({
  page,
}) => {
  await page.setViewportSize({ width: 1250, height: 1050 })
  await seedVersionedStorage(page, {
    'bluegauge.damCodes': JSON.stringify(['BATA', 'ISKA']),
    'bluegauge.historicalPeriod': JSON.stringify({ id: 'lastWeek' }),
    'bluegauge.locale': 'en',
  })
  const requests = await mockDamApi(page)
  const addedReadings = Promise.withResolvers<void>()
  await page.route('**/api/v1/dams/{latest,historical}-data?*', async (route) => {
    const codes = new URL(route.request().url()).searchParams.get('dam')?.split(',')
    if (codes?.includes('HRSM')) await addedReadings.promise
    await route.fallback()
  })
  await openDashboard(page)

  const cards = page.locator('.current-dam-card')
  const filling = cards.locator('.filling-value')
  const history = page.locator('.historical-dam-card')
  const canvas = history.locator('canvas')
  const legend = history.locator('.history-legend li')
  const scrollY = () => page.evaluate(() => window.scrollY)
  await expect(filling).toHaveText(['64.82%', '78.45%'])
  await expect(legend).toHaveText(['Batak', 'Iskar'])
  const originalCanvas = await canvas.elementHandle()
  const isOriginalCanvas = () =>
    canvas.evaluate((element, original) => element === original, originalCanvas)

  await page.evaluate(() => document.fonts.ready.then(() => window.scrollTo(0, 150)))
  const selector = page.getByRole('combobox', { name: 'Dams', exact: true })
  await selector.click()
  const option = page.getByRole('option', { name: 'Hristo Smirnenski', exact: true })
  await option.scrollIntoViewIfNeeded()
  const scrollBeforeAdd = await scrollY()
  expect(scrollBeforeAdd).toBeGreaterThan(0)
  try {
    await option.click()
    await expect(cards.last()).toHaveAttribute('aria-busy', 'true')
    await expect(history).toHaveAttribute('aria-busy', 'true')
    await expect(filling).toHaveText(['64.82%', '78.45%'])
    await expect(legend).toHaveText(['Batak', 'Iskar'])
    expect(await isOriginalCanvas()).toBe(true)
    expect(await scrollY()).toBe(scrollBeforeAdd)
  } finally {
    addedReadings.resolve()
  }

  await expect(filling).toHaveText(['64.82%', '78.45%', '72.31%'])
  await expect(legend).toHaveText(['Batak', 'Iskar', 'Hristo Smirnenski'])
  expect(requests.slice(2)).toHaveLength(2)
  expect(requests.slice(2)).toEqual(
    expect.arrayContaining([
      { endpoint: 'latest', query: { dam: 'HRSM' } },
      { endpoint: 'historical', query: { dam: 'HRSM', from: '2026-12-08', to: today } },
    ]),
  )

  await selector.press('Escape')
  const remove = cards.getByRole('button', { name: 'Remove Iskar from selection' })
  await remove.evaluate((button) => {
    window.scrollTo(0, window.scrollY + button.getBoundingClientRect().top - 30)
  })
  const scrollBeforeRemove = await scrollY()
  expect(scrollBeforeRemove).toBeGreaterThan(0)
  await remove.click()

  await expect(filling).toHaveText(['64.82%', '72.31%'])
  await expect(legend).toHaveText(['Batak', 'Hristo Smirnenski'])
  expect(await isOriginalCanvas()).toBe(true)
  expect(await scrollY()).toBe(scrollBeforeRemove)
  expect(requests).toHaveLength(4)
})

test('keeps the latest cards independent of the historical period, including today', async ({
  page,
}) => {
  const requests = await mockDamApi(page, {
    historical(route, query) {
      if (query.get('from') === yesterday) {
        return route.fulfill({ json: { BATA: {}, ISKA: { [yesterday]: 10 } } })
      }
      if (query.get('from') === today) {
        return route.fulfill({ json: { BATA: { [today]: 63.82 }, ISKA: { [today]: 77.45 } } })
      }
    },
  })
  await restoreSelection(page, ['BATA', 'ISKA'])
  await openDashboard(page)

  const cards = page.locator('.current-dam-card')
  const headings = cards.getByRole('heading')
  const filling = cards.locator('.filling-value')
  const period = page.getByRole('combobox', { name: 'Period', exact: true })

  await expect(headings).toHaveText(['Batak', 'Iskar'])
  await expect(filling).toHaveText(['64.82%', '78.45%'])
  await expect(cards.first().locator('.trend')).toHaveText('Unavailable')
  await expect(cards.first().locator('.trend svg')).toHaveCount(0)
  await expect(cards.last().locator('.trend')).toHaveText('Increasing')
  const trendIcon = cards.last().locator('.trend [aria-hidden="true"]')
  await expect(trendIcon).toHaveCSS('width', '24px')
  await expect(trendIcon).toHaveCSS('height', '24px')
  await expect(period).toHaveValue('Yesterday')
  await expect(page.locator('.history-reading dd')).toHaveText(['Unavailable', '10.00%'])
  expect(requests).toHaveLength(2)
  expect(requests).toEqual(
    expect.arrayContaining([
      { endpoint: 'latest', query: { dam: 'BATA,ISKA' } },
      { endpoint: 'historical', query: { dam: 'BATA,ISKA', from: yesterday, to: yesterday } },
    ]),
  )
  await expect(filling).toHaveText(['64.82%', '78.45%'])

  await period.click()
  await page.getByRole('option', { name: 'Custom period', exact: true }).click()
  await expect(page.locator('.onyx-date-picker-v2')).toBeVisible()
  await expect(filling).toHaveText(['64.82%', '78.45%'])

  await period.click()
  await page.getByRole('option', { name: 'Custom day', exact: true }).click()
  await expect(page.locator('.history-reading dd')).toHaveText(['63.82%', '77.45%'])
  await expect(filling).toHaveText(['64.82%', '78.45%'])
  expect(requests).toHaveLength(3)
  expect(requests.at(-1)).toEqual({
    endpoint: 'historical',
    query: { dam: 'BATA,ISKA', from: today, to: today },
  })

  const accent = await cards.last().evaluate((card) => getComputedStyle(card).borderTopColor)
  await page.getByRole('switch').click()
  await expect
    .poll(() => cards.last().evaluate((card) => getComputedStyle(card).borderTopColor))
    .not.toBe(accent)

  await page.locator('.language-selector').getByRole('combobox').click()
  await page.getByRole('option', { name: 'Български', exact: true }).click()
  await expect(
    page.getByRole('heading', { name: 'Последни измервания', exact: true }),
  ).toBeVisible()
  await expect(headings).toHaveText(['Батак', 'Искър'])
  await expect(filling).toHaveText(['64,82%', '78,45%'])
  await expect(cards.last().locator('.trend')).toHaveText('Повишение')
  expect(requests).toHaveLength(3)
})

for (const response of ['omitted', 'failed'] as const) {
  const scenario = response === 'omitted' ? 'measurements are missing' : 'the request fails'
  test(`keeps selected cards visible when ${scenario}`, async ({ page }) => {
    await mockDamApi(page, {
      latest(route) {
        if (response === 'failed') return route.fulfill({ status: 503 })
        return route.fulfill({
          json: {
            ISKA: {
              currentLevel: 78.45,
              currentInflow: null,
              currentOutflow: 0,
              currentTrend: null,
              currentVolume: 7845,
              deadVolume: 0,
              totalVolume: 10000,
            },
          },
        })
      },
      historical: (route) => route.fulfill({ json: { ISKA: {}, BATA: { [yesterday]: 64 } } }),
    })
    await restoreSelection(page, ['ISKA', 'BATA'])
    await openDashboard(page)

    const cards = page.locator('.current-dam-card')
    await expect(cards.getByRole('heading')).toHaveText(['Iskar', 'Batak'])
    await expect(cards.locator('.filling-value')).toHaveText([
      response === 'omitted' ? '78.45%' : 'Unavailable',
      'Unavailable',
    ])
    await expect(page.locator('.history-reading dd')).toHaveText(['Unavailable', '64.00%'])
    await expect(cards.last().locator('.trend svg')).toHaveCount(0)
    if (response === 'omitted') {
      await expect(cards.first().getByText('0.00 m³/s', { exact: true })).toBeVisible()
      await expect(
        cards.first().locator('dl > div').filter({ hasText: 'Average daily inflow' }).locator('dd'),
      ).toHaveText('Unavailable')
    }
    await expect(page.getByRole('combobox', { name: 'Dams', exact: true })).toBeEnabled()
  })
}

test('shows all three reported volumes in millions of cubic metres in either language', async ({
  page,
}) => {
  await mockDamApi(page, {
    latest: (route) =>
      route.fulfill({
        json: {
          ISKA: {
            currentLevel: 78.45,
            currentInflow: 12350,
            currentOutflow: 8200,
            currentTrend: 'UP',
            totalVolume: 655_300_000,
            currentVolume: 514_032_105,
            deadVolume: 87_200_010,
          },
        },
      }),
  })
  await restoreSelection(page, ['ISKA'])
  await openDashboard(page)

  const volumes = page.locator('.current-dam-card .volume-values dd')
  await expect(volumes).toHaveText(['655.3 mil. m³', '514.032105 mil. m³', '87.20001 mil. m³'])

  await page.locator('.language-selector').getByRole('combobox').click()
  await page.getByRole('option', { name: 'Български', exact: true }).click()
  await expect(volumes).toHaveText(['655,3 млн. м³', '514,032105 млн. м³', '87,20001 млн. м³'])
})

test('wraps volumes and truncates the name as the dam card gets narrower', async ({ page }) => {
  await page.setViewportSize({ width: 1024, height: 768 })
  await mockDamApi(page)
  await restoreSelection(page, ['GBSP'])
  await openDashboard(page)

  const grid = page.locator('.current-dam-grid')
  const labels = grid.locator('.volume-values dt')
  await expect(labels).toHaveText(['Total volume', 'Current volume', 'Dead volume'])

  for (const { width, volumesPerRow } of [
    { width: '25rem', volumesPerRow: [3] },
    { width: '16rem', volumesPerRow: [2, 1] },
    { width: '10.5rem', volumesPerRow: [1, 1, 1] },
  ]) {
    await grid.evaluate((element, cardWidth) => {
      element.style.gridTemplateColumns = cardWidth
    }, width)

    const layout = await labels.evaluateAll((elements) => {
      const positions = elements.map((element) => element.getBoundingClientRect().top)
      const rowTops = [...new Set(positions)]
      return rowTops.map((top) => positions.filter((position) => position === top).length)
    })

    expect(layout, `card width ${width}`).toEqual(volumesPerRow)
  }

  const damName = 'Golyam Beglik–Shiroka Polyana'
  const heading = grid.getByRole('heading', { name: damName })
  const location = grid.getByRole('link', { name: 'Show on map' })
  await expect(heading).toHaveCSS('text-overflow', 'ellipsis')
  await expect(heading).toHaveAttribute('title', damName)
  await expect(location).toBeVisible()
  expect(await heading.evaluate((element) => element.scrollWidth > element.clientWidth)).toBe(true)

  const headingBounds = (await heading.boundingBox())!
  const locationBounds = (await location.boundingBox())!
  const headingCenter = headingBounds.y + headingBounds.height / 2
  const locationCenter = locationBounds.y + locationBounds.height / 2
  expect(locationBounds.x).toBeGreaterThanOrEqual(headingBounds.x + headingBounds.width)
  expect(Math.abs(locationCenter - headingCenter)).toBeLessThan(1)
})

for (const locale of ['bg', 'en'] as const) {
  for (const theme of ['light', 'dark'] as const) {
    test(`lays out four cards with matching dam colours in ${locale} and ${theme} mode`, async ({
      page,
    }) => {
      await mockDamApi(page)
      await restoreSelection(page, damCodes.slice(-4), locale, theme)
      await openDashboard(page)
      await page.evaluate(() => document.fonts.ready.then(() => undefined))

      const grid = page.locator('.current-dam-grid')
      const cards = grid.locator('.current-dam-card')
      await expect(cards.locator('.filling-value')).toHaveCount(4)
      const zeroFlow = locale === 'bg' ? '0,00 м³/с' : '0.00 m³/s'
      await expect(cards.last().getByText(zeroFlow, { exact: true })).toHaveCount(2)
      await expect(cards.last().locator('.trend')).toHaveText(
        locale === 'bg' ? 'Без промяна' : 'No change',
      )

      for (const { width, height, columns } of viewports) {
        await page.setViewportSize({ width, height })
        const layout = await grid.evaluate((element) => {
          const cards = [...element.querySelectorAll('.current-dam-card')]
          const dots = [...document.querySelectorAll('.selected-dams circle')]
          const bounds = cards.map((card) => card.getBoundingClientRect())
          const heading = element.querySelector('.current-dam-heading')!.getBoundingClientRect()
          const gridBounds = element.getBoundingClientRect()

          return {
            columns: bounds.filter((card) => card.top === bounds[0]!.top).length,
            headingAboveCards:
              heading.width === gridBounds.width && heading.bottom <= bounds[0]!.top,
            matchesColours: cards.every((card, index) => {
              const dot = dots[index]
              return dot && getComputedStyle(card).borderTopColor === getComputedStyle(dot).fill
            }),
            closeButtonsAtTopRight: cards.every((card) => {
              const heading = card.querySelector('.card-heading')!
              const button = heading.querySelector('button')!
              const headingBounds = heading.getBoundingClientRect()
              const buttonBounds = button.getBoundingClientRect()
              return (
                Math.abs(buttonBounds.top - headingBounds.top) < 1 &&
                Math.abs(buttonBounds.right - headingBounds.right) < 1
              )
            }),
            primaryMetricLarger: cards.every((card) => {
              const filling = card.querySelector('.filling-value')!
              const fillingSize = parseFloat(getComputedStyle(filling).fontSize)
              return [...card.querySelectorAll('dd:not(.filling-value)')].every(
                (value) => fillingSize > parseFloat(getComputedStyle(value).fontSize),
              )
            }),
            overflow:
              document.documentElement.scrollWidth > innerWidth ||
              cards.some((card) => card.scrollWidth > card.clientWidth),
            overlap: bounds.some((a, index) =>
              bounds
                .slice(index + 1)
                .some(
                  (b) =>
                    a.left < b.right && b.left < a.right && a.top < b.bottom && b.top < a.bottom,
                ),
            ),
          }
        })

        expect(layout, `${width} × ${height}`).toEqual({
          columns,
          headingAboveCards: true,
          matchesColours: true,
          closeButtonsAtTopRight: true,
          primaryMetricLarger: true,
          overflow: false,
          overlap: false,
        })
      }
    })
  }
}
