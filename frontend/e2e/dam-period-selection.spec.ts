import { expect, test } from '@playwright/test'
import type { Locator, Page } from '@playwright/test'

import { openDashboard } from './fixtures/consent'
import { damCodes, mockDamApi } from './fixtures/dams'
import { seedVersionedStorage } from './fixtures/storage'

test.use({ timezoneId: 'America/Los_Angeles' })

const today = '2026-12-15'
const yesterday = '2026-12-14'
const languageLabels = [
  ['bg', 'Язовири', 'Период'],
  ['en', 'Dams', 'Period'],
] as const

test.beforeEach(async ({ page }) => {
  await page.clock.setFixedTime(new Date('2026-12-14T22:30:00Z'))
})

async function chooseOption(page: Page, select: Locator, name: string) {
  await select.click()
  await page.getByRole('option', { name, exact: true }).click()
}

test('starts empty, enforces four dams and shows Onyx validation when cleared', async ({
  page,
}) => {
  const requests = await mockDamApi(page)
  await seedVersionedStorage(page, { 'bluegauge.locale': 'en' })
  await page.setViewportSize({ width: 768, height: 900 })
  await openDashboard(page)
  const select = page.getByRole('combobox', { name: 'Dams', exact: true })
  const period = page.getByRole('combobox', { name: 'Period', exact: true })
  const tags = page.locator('.selected-dams').getByRole('listitem')
  const cards = page.locator('.current-dam-card')
  const error = page.locator('.dam-selector .onyx-form-element-v2__message--danger')

  async function expectAlignedSelectors() {
    await expect
      .poll(async () => {
        const [damBox, periodBox] = await Promise.all([select.boundingBox(), period.boundingBox()])
        if (!damBox || !periodBox) return Infinity

        return Math.abs(damBox.y + damBox.height - (periodBox.y + periodBox.height))
      })
      .toBeLessThan(1)
  }

  await expect(select).toHaveAttribute('placeholder', 'Choose dams to check')
  await expect(select).toHaveValue('')
  await expect(period).toHaveValue('Yesterday')
  await expectAlignedSelectors()
  await expect(error).toBeHidden()
  await expect(page.getByRole('heading', { name: 'Latest readings' })).toHaveCount(0)
  await expect(cards).toHaveCount(0)
  expect(requests).toHaveLength(0)

  await select.press('ArrowDown')
  const options = page.getByRole('listbox', { name: 'Available dams' }).getByRole('option')
  await expect(options).toHaveCount(damCodes.length)

  for (const name of ['Iskar', 'Batak', 'Srechenska Bara', 'Hristo Smirnenski']) {
    await page.getByRole('option', { name, exact: true }).click()
    await expectAlignedSelectors()
  }
  await expect(tags).toHaveCount(4)
  await expect(cards.getByRole('heading')).toHaveText([
    'Iskar',
    'Batak',
    'Srechenska Bara',
    'Hristo Smirnenski',
  ])
  await expect(
    page.getByRole('option', { name: 'Aleksandar Stamboliyski', exact: true }),
  ).toBeDisabled()
  await expect(
    page.getByRole('option', { name: 'Golyam Beglik–Shiroka Polyana', exact: true }),
  ).toBeDisabled()
  const expectedRequests = ['ISKA', 'BATA', 'SRBA', 'HRSM'].flatMap((dam) => [
    { endpoint: 'latest', query: { dam } },
    { endpoint: 'historical', query: { dam, from: yesterday, to: yesterday } },
  ])
  await expect.poll(() => requests).toHaveLength(expectedRequests.length)
  expect(requests).toEqual(expect.arrayContaining(expectedRequests))

  for (const name of ['Hristo Smirnenski', 'Srechenska Bara', 'Batak']) {
    await page.getByRole('option', { name, exact: true }).click()
  }
  await expect(page.getByRole('option', { name: 'Iskar', exact: true })).toBeEnabled()
  await expect(
    page.getByRole('option', { name: 'Aleksandar Stamboliyski', exact: true }),
  ).toBeEnabled()
  await expect(cards.getByRole('heading')).toHaveText(['Iskar'])
  await expect(cards.locator('.filling-value')).toHaveText(['78.45%'])
  expect(requests).toHaveLength(expectedRequests.length)
  const beforeClear = requests.length

  await select.press('Escape')
  await expect(select).toBeFocused()
  await page.locator('.dam-selector').getByRole('button', { name: 'Clear input' }).click()
  await expect(select).toHaveValue('')
  await expect(error).toBeVisible()
  await expect(error).toContainText('You need to select at least 1 dam')
  await expect(tags).toHaveCount(0)
  await expect(cards).toHaveCount(0)
  await expect(page.getByRole('heading', { name: 'Latest readings' })).toHaveCount(0)
  expect(await page.evaluate(() => localStorage.getItem('bluegauge.damCodes'))).toBe('[]')
  expect(requests).toHaveLength(beforeClear)

  await page.reload()
  await expect(select).toHaveValue('')
  await expect(error).toBeHidden()
  expect(requests).toHaveLength(beforeClear)
})

test('shows both skeletons and restores the dam with separate latest and historical requests', async ({
  page,
}) => {
  const requests = await mockDamApi(page)
  const catalogue = Promise.withResolvers<void>()

  await page.route('**/api/v1/dams', async (route) => {
    await catalogue.promise
    await route.fulfill({ json: damCodes })
  })
  await seedVersionedStorage(page, {
    'bluegauge.locale': 'en',
    'bluegauge.damCodes': JSON.stringify(['BATA', 'BATAK', 'UNKNOWN', 'BATA']),
    'bluegauge.historicalPeriod': JSON.stringify({ id: 'customDay', customDay: '2026-12-02' }),
  })

  try {
    await openDashboard(page)
    await expect(
      page.locator('.selection-controls .onyx-form-element-v2__content-skeleton'),
    ).toHaveCount(2)
    expect(requests).toHaveLength(0)
  } finally {
    catalogue.resolve()
  }

  await expect(page.getByRole('combobox', { name: 'Dams', exact: true })).toHaveValue('Batak')
  await expect(page.getByRole('combobox', { name: 'Period', exact: true })).toHaveValue(
    'Custom day',
  )
  await expect(page.getByRole('combobox', { name: 'Date', exact: true })).toHaveValue('12/02/2026')
  await expect
    .poll(() => requests)
    .toEqual(
      expect.arrayContaining([
        { endpoint: 'latest', query: { dam: 'BATA' } },
        { endpoint: 'historical', query: { dam: 'BATA', from: '2026-12-02', to: '2026-12-02' } },
      ]),
    )
  expect(requests).toHaveLength(2)
})

test('requests preset and custom ranges and pauses while a range is incomplete', async ({
  page,
}) => {
  const requests = await mockDamApi(page)
  const historicalRequests = () =>
    requests.filter(({ endpoint }) => endpoint === 'historical').map(({ query }) => query)
  await seedVersionedStorage(page, { 'bluegauge.locale': 'en' })
  await openDashboard(page)
  const dam = page.getByRole('combobox', { name: 'Dams', exact: true })
  const period = page.getByRole('combobox', { name: 'Period', exact: true })
  const picker = page.locator('.onyx-date-picker-v2')
  const toggleCalendar = picker.getByRole('button', {
    name: 'Toggle selection popover',
    exact: true,
  })
  const calendar = picker.getByRole('dialog', { name: 'Calendar' })

  await period.click()
  await expect(
    page.getByRole('listbox', { name: 'Available periods' }).getByRole('option'),
  ).toHaveText([
    'Yesterday',
    'Last week',
    'Last month',
    'Last year',
    'Custom day',
    'Custom period',
    '2 years back',
    '3 years back',
    '5 years back',
  ])
  await page.getByRole('option', { name: 'Last week', exact: true }).click()
  await expect(picker).toHaveCount(0)
  expect(requests).toHaveLength(0)

  await chooseOption(page, dam, 'Iskar')
  await dam.press('Escape')
  await expect.poll(historicalRequests).toEqual([{ dam: 'ISKA', from: '2026-12-08', to: today }])
  await expect(page.locator('.historical-dam-card canvas')).toBeVisible()

  await chooseOption(page, period, 'Custom day')
  await toggleCalendar.click()
  await expect(
    calendar.getByRole('button', { name: 'Wednesday, December 16, 2026' }),
  ).toBeDisabled()
  await calendar.getByRole('button', { name: 'Tuesday, December 1, 2026' }).click()
  await expect
    .poll(() => historicalRequests().at(-1))
    .toEqual({ dam: 'ISKA', from: '2026-12-01', to: '2026-12-01' })

  const beforeRange = historicalRequests().length
  await chooseOption(page, period, 'Custom period')
  await toggleCalendar.click()
  await calendar.getByRole('button', { name: 'Tuesday, December 1, 2026' }).click()
  await toggleCalendar.click()
  await chooseOption(page, dam, 'Batak')
  await dam.press('Escape')
  await expect(picker.getByRole('combobox')).toHaveValue('12/01/2026')
  expect(historicalRequests()).toHaveLength(beforeRange)

  await toggleCalendar.click()
  await calendar.getByRole('button', { name: 'Tuesday, December 8, 2026' }).click()
  await expect
    .poll(() => historicalRequests().slice(beforeRange))
    .toEqual([{ dam: 'ISKA,BATA', from: '2026-12-01', to: '2026-12-08' }])

  const beforePreferences = requests.length
  const swatches = page.locator('.selected-dams svg circle')
  const colours = () =>
    swatches.evaluateAll((dots) => dots.map((dot) => getComputedStyle(dot).fill))
  const lightColours = await colours()
  await page.getByRole('switch').click()
  await expect.poll(colours).not.toEqual(lightColours)
  const darkColours = await colours()
  await chooseOption(page, page.locator('.language-selector').getByRole('combobox'), 'Български')
  await expect(picker.getByRole('combobox')).toHaveValue('01.12.2026 г. - 08.12.2026 г.')
  expect(await colours()).toEqual(darkColours)
  expect(requests).toHaveLength(beforePreferences)

  const historicalBeforeReload = historicalRequests().length
  await page.reload()
  await expect
    .poll(() => historicalRequests().slice(historicalBeforeReload))
    .toEqual([{ dam: 'ISKA,BATA', from: '2026-12-01', to: '2026-12-08' }])
  await expect(picker.getByRole('combobox')).toHaveValue('01.12.2026 г. - 08.12.2026 г.')
  expect(await colours()).toEqual(darkColours)
})

test('keeps an empty selector and shows one toast when the dam catalogue fails', async ({
  page,
}) => {
  const requests = await mockDamApi(page)
  await page.route('**/api/v1/dams', (route) => route.fulfill({ status: 503 }))
  await seedVersionedStorage(page, { 'bluegauge.locale': 'en' })
  await openDashboard(page)

  await expect(page.getByText('Something went wrong.', { exact: true })).toBeVisible()
  const dam = page.getByRole('combobox', { name: 'Dams', exact: true })
  await expect(dam).toBeEnabled()
  await dam.click()
  await expect(page.getByRole('listbox', { name: 'Available dams' })).toHaveText(
    'No data available',
  )
  expect(requests).toHaveLength(0)
})

for (const [locale, damLabel, periodLabel] of languageLabels) {
  for (const theme of ['light', 'dark']) {
    test(`keeps dam tags and the calendar inside the viewport in ${locale} and ${theme} mode`, async ({
      page,
    }) => {
      await mockDamApi(page)
      await seedVersionedStorage(page, {
        'bluegauge.locale': locale,
        'bluegauge.theme': theme,
        'bluegauge.damCodes': JSON.stringify(damCodes.slice(-4)),
        'bluegauge.historicalPeriod': JSON.stringify({
          id: 'customPeriod',
          customPeriod: { from: '2026-12-01', to: '2026-12-08' },
        }),
      })
      await openDashboard(page)
      await page.evaluate(() => document.fonts.ready.then(() => undefined))
      const tags = page.locator('.selected-dams').getByRole('listitem')
      await expect(tags).toHaveCount(4)

      for (const [width, height] of [
        [375, 667],
        [768, 1024],
        [1440, 900],
      ] as const) {
        await page.setViewportSize({ width, height })
        await tags.first().scrollIntoViewIfNeeded()
        const dams = (await page
          .getByRole('combobox', { name: damLabel, exact: true })
          .boundingBox())!
        const period = (await page
          .locator('.period-selector')
          .getByRole('combobox', { name: periodLabel, exact: true })
          .boundingBox())!
        if (width === 375) {
          expect(period.y).toBeGreaterThan(dams.y + dams.height)
        } else {
          expect(period.x).toBeGreaterThan(dams.x + dams.width)
          expect(period.y + period.height).toBeCloseTo(dams.y + dams.height, 0)
        }

        for (const tag of await tags.all()) await expect(tag).toBeInViewport()
        expect(
          await tags.evaluateAll((nodes) =>
            nodes.every((node) => {
              const label = node.querySelector('.onyx-truncation-ellipsis')
              return !!label && label.scrollWidth <= label.clientWidth
            }),
          ),
        ).toBe(true)

        const picker = page.locator('.onyx-date-picker-v2')
        await picker.evaluate((element) => element.scrollIntoView({ block: 'center' }))
        const toggle = picker.locator('.onyx-form-element-v2__icons--trailing button').last()
        await toggle.click()
        const calendar = (await picker.getByRole('dialog').boundingBox())!
        expect(calendar.x).toBeGreaterThanOrEqual(0)
        expect(calendar.y).toBeGreaterThanOrEqual(0)
        expect(calendar.x + calendar.width).toBeLessThanOrEqual(width)
        expect(calendar.y + calendar.height).toBeLessThanOrEqual(height)
        await toggle.click()
        expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(width)
      }
    })
  }
}
