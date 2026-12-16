import { expect, test } from '@playwright/test'
import type { Page } from '@playwright/test'

import { damCodes, mockDamApi } from './fixtures/dams'

const today = '2026-12-15'
const yesterday = '2026-12-14'
const viewports = [
  { width: 375, height: 667, columns: 1 },
  { width: 768, height: 1024, columns: 2 },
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
  await page.addInitScript(
    ({ codes, locale, theme }) => {
      localStorage.setItem('bluegauge.damCodes', JSON.stringify(codes))
      localStorage.setItem('bluegauge.historicalPeriod', '{"id":"today"}')
      localStorage.setItem('bluegauge.locale', locale)
      localStorage.setItem('bluegauge.theme', theme)
    },
    { codes, locale, theme },
  )
}

test('restores today’s cards and keeps their data when the historical period changes', async ({
  page,
}) => {
  const requests = await mockDamApi(page, (route, query) => {
    if (query.get('from') === yesterday) {
      return route.fulfill({
        json: [
          {
            ISKAR: {
              currentLevel: 10,
              currentInflow: 0,
              currentOutflow: 0,
              currentTrend: 'DECREASING',
              historicalLevels: { [yesterday]: 10 },
            },
          },
        ],
      })
    }
  })
  await restoreSelection(page, ['BATAK', 'ISKAR'])
  await page.goto('/')

  const cards = page.locator('.current-dam-card')
  const headings = cards.getByRole('heading')
  const filling = cards.locator('.filling-value')
  const period = page.getByRole('combobox', { name: 'Period', exact: true })

  await expect(headings).toHaveText(['Batak', 'Iskar'])
  await expect(filling).toHaveText(['64.82%', '78.45%'])
  await expect(cards.first().getByText('15 December 2026', { exact: true })).toBeVisible()
  await expect(cards.first().locator('.trend')).toHaveText('Unavailable')
  await expect(cards.first().locator('.trend svg')).toHaveCount(0)
  await expect(cards.last().locator('.trend')).toHaveText('Increasing')
  await expect(cards.last().locator('.trend [aria-hidden="true"]')).toHaveCount(1)
  expect(requests).toEqual([{ dam: 'BATAK,ISKAR', from: today, to: today }])

  const historyResponse = page.waitForResponse((response) => {
    const url = new URL(response.url())
    return url.pathname === '/api/v1/dams/data' && url.searchParams.get('from') === yesterday
  })
  await period.click()
  await page.getByRole('option', { name: 'Yesterday', exact: true }).click()
  await (await historyResponse).finished()
  await expect
    .poll(() => requests)
    .toEqual([
      { dam: 'BATAK,ISKAR', from: today, to: today },
      { dam: 'BATAK,ISKAR', from: yesterday, to: yesterday },
    ])
  await expect(filling).toHaveText(['64.82%', '78.45%'])

  await period.click()
  await page.getByRole('option', { name: 'Custom period', exact: true }).click()
  await expect(page.locator('.onyx-date-picker-v2')).toBeVisible()
  await expect(filling).toHaveText(['64.82%', '78.45%'])

  await period.click()
  await page.getByRole('option', { name: 'Today', exact: true }).click()
  await expect(filling).toHaveText(['64.82%', '78.45%'])
  expect(requests).toHaveLength(2)

  const accent = await cards.last().evaluate((card) => getComputedStyle(card).borderTopColor)
  await page.getByRole('switch', { name: 'Dark mode' }).click()
  await expect
    .poll(() => cards.last().evaluate((card) => getComputedStyle(card).borderTopColor))
    .not.toBe(accent)

  await page.locator('.language-selector').getByRole('combobox').click()
  await page.getByRole('option', { name: 'Български', exact: true }).click()
  await expect(page.getByRole('heading', { name: 'Нива днес', exact: true })).toBeVisible()
  await expect(headings).toHaveText(['Батак', 'Искър'])
  await expect(filling).toHaveText(['64,82%', '78,45%'])
  await expect(cards.first().getByText('15 декември 2026 г.', { exact: true })).toBeVisible()
  await expect(cards.last().locator('.trend')).toHaveText('Повишение')
  expect(requests).toHaveLength(2)
})

for (const response of ['omitted', 'failed'] as const) {
  const scenario = response === 'omitted' ? 'measurements are missing' : 'the request fails'
  test(`keeps selected cards visible when ${scenario}`, async ({ page }) => {
    await mockDamApi(page, (route) =>
      response === 'omitted'
        ? route.fulfill({
            json: [
              {
                ISKAR: {
                  currentLevel: 78.45,
                  currentOutflow: 0,
                  currentTrend: null,
                  historicalLevels: { [today]: 78.45 },
                },
              },
            ],
          })
        : route.fulfill({ status: 503 }),
    )
    await restoreSelection(page, ['ISKAR', 'BATAK'])
    await page.goto('/')

    const cards = page.locator('.current-dam-card')
    await expect(cards.getByRole('heading')).toHaveText(['Iskar', 'Batak'])
    await expect(cards.locator('.filling-value')).toHaveText([
      response === 'omitted' ? '78.45%' : 'Unavailable',
      'Unavailable',
    ])
    await expect(cards.last().getByText('15 December 2026', { exact: true })).toBeVisible()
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

for (const locale of ['bg', 'en'] as const) {
  for (const theme of ['light', 'dark'] as const) {
    test(`lays out four cards with matching dam colours in ${locale} and ${theme} mode`, async ({
      page,
    }) => {
      await mockDamApi(page)
      await restoreSelection(page, damCodes.slice(-4), locale, theme)
      await page.goto('/')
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
            columns: getComputedStyle(element).gridTemplateColumns.split(' ').length,
            headingAboveCards:
              heading.width === gridBounds.width && heading.bottom <= bounds[0]!.top,
            matchesColours: cards.every((card, index) => {
              const dot = dots[index]
              return dot && getComputedStyle(card).borderTopColor === getComputedStyle(dot).fill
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
          primaryMetricLarger: true,
          overflow: false,
          overlap: false,
        })
      }
    })
  }
}
