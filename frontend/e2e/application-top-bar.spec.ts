import { expect, test } from '@playwright/test'
import type { Page } from '@playwright/test'

import { consentStorageKey, openDashboard } from './fixtures/consent'
import { mockDamApi } from './fixtures/dams'
import { applicationVersion, seedVersionedStorage } from './fixtures/storage'

const languages = [
  {
    code: 'bg',
    name: 'Български',
    heading: 'Нива на язовирите и водни потоци',
    themeLabel: 'Смяна на темата',
  },
  {
    code: 'en',
    name: 'English',
    heading: 'Dam levels and water flow',
    themeLabel: 'Switch theme',
  },
] as const

const sizes = [
  { width: 375, height: 667 },
  { width: 768, height: 1024 },
  { width: 1440, height: 900 },
]

function languagePicker(page: Page) {
  return page.locator('.language-selector').getByRole('combobox')
}

test.beforeEach(async ({ page }) => {
  await mockDamApi(page)
})

for (const viewport of sizes) {
  for (const language of languages) {
    for (const theme of ['light', 'dark'] as const) {
      test(`${viewport.width}×${viewport.height} · ${language.code} · ${theme}`, async ({
        page,
      }) => {
        await page.setViewportSize(viewport)
        await seedVersionedStorage(page, {
          'bluegauge.locale': language.code,
          'bluegauge.theme': theme,
        })
        await openDashboard(page)
        await page.evaluate(() => document.fonts.ready.then(() => undefined))

        const brand = page.getByText('BlueGauge', { exact: true })
        const select = languagePicker(page)
        const themeChooser = page.locator('.theme-chooser')
        await expect(brand).toBeVisible()
        await expect(page.locator('.brand svg')).toBeVisible()
        await expect(select).toHaveValue(language.name)
        await expect(select).toHaveAccessibleName(/\S/)
        await expect(page.getByRole('switch')).toHaveAccessibleName(language.themeLabel)
        await expect(themeChooser.locator(':scope > .onyx-icon svg')).toHaveCount(2)
        await expect(page.getByRole('heading', { level: 1 })).toHaveText(language.heading)
        await expect(page.locator('html')).toHaveAttribute('lang', language.code)
        await expect(page.getByRole('switch')).toBeChecked({ checked: theme === 'dark' })

        const layout = await page.locator('.application-top-bar').evaluate((bar) => {
          const elements = ['.brand', '.language-selector', '.theme-chooser']
          const boxes = elements.map((selector) => {
            const node = bar.querySelector(selector)!
            const { left, right, top, bottom } = node.getBoundingClientRect()
            return { left, right, top, bottom }
          })
          const field = bar.querySelector<HTMLInputElement>('.language-selector input')!
          const canvas = bar.getBoundingClientRect()
          return {
            overflow:
              document.documentElement.scrollWidth > innerWidth ||
              bar.scrollWidth > bar.clientWidth,
            visible: boxes.every(
              (box) =>
                box.left >= 0 &&
                box.right <= innerWidth &&
                box.top >= canvas.top &&
                box.bottom <= canvas.bottom &&
                box.right > box.left &&
                box.bottom > box.top,
            ),
            overlap: boxes.some((a, index) =>
              boxes
                .slice(index + 1)
                .some(
                  (b) =>
                    a.left < b.right && b.left < a.right && a.top < b.bottom && b.top < a.bottom,
                ),
            ),
            clippedText: field.scrollWidth > field.clientWidth,
            scheme: getComputedStyle(document.documentElement).colorScheme,
          }
        })
        expect(layout).toEqual({
          overflow: false,
          visible: true,
          overlap: false,
          clippedText: false,
          scheme: theme,
        })

        const selectedFlag = page.locator(
          '.language-selector .onyx-form-element-v2__icons--leading svg',
        )
        await expect(selectedFlag).toBeVisible()
        const selectedSvg = await selectedFlag.evaluate((svg) => svg.outerHTML)
        await select.click()
        const options = page.locator('.application-top-bar').getByRole('option')
        await expect(options).toHaveText(languages.map(({ name }) => name))
        expect(
          await options
            .locator('svg')
            .evaluateAll((icons) => new Set(icons.map((svg) => svg.outerHTML)).size),
        ).toBe(languages.length)
        await expect(options.getByText(language.name, { exact: true })).toBeVisible()
        const optionSvg = await options
          .filter({ hasText: language.name })
          .locator('svg')
          .evaluate((svg) => svg.outerHTML)
        expect(selectedSvg).toBe(optionSvg)
        for (const option of await options.all()) {
          await expect(option).toBeInViewport()
        }
      })
    }
  }
}

test('updates preferences live and restores both after reload', async ({ page }) => {
  await page.emulateMedia({ colorScheme: 'dark' })
  await openDashboard(page)
  const select = languagePicker(page)
  const themeSwitch = page.getByRole('switch')
  await expect(select).toHaveValue('Български')
  await expect(themeSwitch).toBeChecked()
  await page.evaluate(() => {
    document.documentElement.dataset.loadedOnce = 'yes'
  })

  for (const { code, name, heading, themeLabel } of languages) {
    await select.click()
    await page.locator('.application-top-bar').getByRole('option', { name, exact: true }).click()
    await expect(select).toHaveValue(name)
    await expect(themeSwitch).toHaveAccessibleName(themeLabel)
    await expect(page.getByRole('heading', { level: 1 })).toHaveText(heading)
    await expect(page.locator('html')).toHaveAttribute('lang', code)
  }

  await themeSwitch.click()
  await expect(themeSwitch).not.toBeChecked()
  await expect(page.locator('html')).toHaveAttribute('data-loaded-once', 'yes')
  expect(
    await page.evaluate(() => [
      localStorage.getItem('bluegauge.locale'),
      localStorage.getItem('bluegauge.theme'),
    ]),
  ).toEqual(['en', 'light'])

  await page.reload()
  await expect(select).toHaveValue('English')
  await expect(themeSwitch).not.toBeChecked()
})

for (const version of [null, '0.9.0']) {
  test(`resets saved preferences when the storage version is ${version ?? 'missing'}`, async ({
    page,
  }) => {
    await page.emulateMedia({ colorScheme: 'light' })
    await page.addInitScript((storedVersion) => {
      if (storedVersion !== null) localStorage.setItem('bluegauge.version', storedVersion)
      localStorage.setItem('bluegauge.locale', 'en')
      localStorage.setItem('bluegauge.theme', 'dark')
      localStorage.setItem('bluegauge.damCodes', JSON.stringify(['ISKA']))
      localStorage.setItem('bluegauge.historicalPeriod', JSON.stringify({ id: 'lastWeek' }))
      localStorage.setItem('another-app.preference', 'keep')
    }, version)
    await openDashboard(page)

    await expect(languagePicker(page)).toHaveValue('Български')
    await expect(page.getByRole('switch')).not.toBeChecked()
    await expect(page.locator('.current-dam-card')).toHaveCount(0)
    await expect(page.getByRole('combobox', { name: 'Период', exact: true })).toHaveValue('Вчера')
    expect(
      await page.evaluate(() => [
        localStorage.getItem('bluegauge.version'),
        localStorage.getItem('another-app.preference'),
      ]),
    ).toEqual([applicationVersion, 'keep'])
  })
}

test('falls back from invalid preferences and follows the system theme', async ({ page }) => {
  await seedVersionedStorage(page, {
    'bluegauge.locale': 'fr',
    'bluegauge.theme': 'sepia',
  })
  await page.emulateMedia({ colorScheme: 'light' })
  await openDashboard(page)
  await expect(languagePicker(page)).toHaveValue('Български')
  await expect(page.getByRole('switch')).not.toBeChecked()
  await page.emulateMedia({ colorScheme: 'dark' })
  await expect(page.getByRole('switch')).toBeChecked()
})

test('supports keyboard selection, dismissal, and theme switching', async ({ page }) => {
  await openDashboard(page)
  const select = languagePicker(page)
  await expect(select).toHaveAccessibleName('Език')
  const themeSwitch = page.getByRole('switch')

  await page.keyboard.press('Tab')
  await expect(page.getByRole('link', { name: /началн/i })).toBeFocused()
  await page.keyboard.press('Tab')
  await expect(select).toBeFocused()
  await page.keyboard.press('ArrowDown')
  await expect(page.locator('.application-top-bar').getByRole('listbox')).toBeVisible()
  await page.keyboard.press('Escape')
  await expect(page.locator('.application-top-bar').getByRole('listbox')).toBeHidden()
  await expect(select).toHaveValue('Български')

  await select.press('ArrowDown')
  await page.keyboard.press('ArrowDown')
  await page.keyboard.press('Enter')
  await expect(select).toHaveValue('English')
  await expect(select).toHaveAccessibleName('Language')
  await expect(select).toBeFocused()
  await page.keyboard.press('Tab')
  await expect(themeSwitch).toBeFocused()
  await page.keyboard.press('Space')
  await expect(themeSwitch).toBeChecked()
  await expect(themeSwitch).toBeFocused()
})

test('shows a localized dismissible error when preferences cannot be saved', async ({ page }) => {
  await page.addInitScript(
    ({ version, consentKey }) => {
      localStorage.setItem('bluegauge.version', version)
      localStorage.setItem('bluegauge.locale', 'en')
      localStorage.setItem(consentKey, 'true')
      Storage.prototype.setItem = () => {
        throw new DOMException('Storage unavailable', 'QuotaExceededError')
      }
    },
    { version: applicationVersion, consentKey: consentStorageKey },
  )
  await page.emulateMedia({ colorScheme: 'light' })
  await page.clock.install()
  await page.goto('/')
  await page.getByRole('switch').click()
  const toast = page.locator('.onyx-toast-message--danger')
  await expect(toast).toContainText('Your preferences could not be saved.')
  await expect(page.getByRole('switch')).toBeChecked()
  await page.mouse.move(0, 0)
  await page.clock.fastForward(10_000)
  await expect(toast).toBeVisible()
  await toast.getByRole('button').click()
  await expect(toast).toBeHidden()
})

for (const width of [3440, 5120]) {
  test(`centers 1600 px content under a full-width top bar at ${width} px`, async ({ page }) => {
    await page.setViewportSize({ width, height: 900 })
    await openDashboard(page)
    await expect(page.getByRole('heading', { level: 1 })).toHaveCSS('text-align', 'start')
    for (const selector of ['.app-layout', '.application-top-bar']) {
      const area = await page.locator(selector).boundingBox()
      expect(area?.width).toBe(width)
      expect(area?.x).toBe(0)
    }

    for (const selector of ['.application-top-bar .onyx-nav-bar__content', '.onyx-page']) {
      const area = await page.locator(selector).boundingBox()
      expect(area?.width).toBe(1600)
      expect(area?.x).toBe((width - 1600) / 2)
    }
    await expect(page.locator('.onyx-nav-bar__app')).toHaveCSS('padding-left', '16px')
  })
}

for (const theme of ['light', 'dark'] as const) {
  test(`applies the required Onyx colours in ${theme} mode`, async ({ page }) => {
    await page.emulateMedia({ colorScheme: theme })
    await openDashboard(page)

    const switchControl = page.getByRole('switch')
    await expect(switchControl).toBeChecked({ checked: theme === 'dark' })

    await expect
      .poll(() =>
        page.locator('.application-top-bar').evaluate((bar, dark) => {
          const probe = document.createElement('span')
          bar.append(probe)

          const expectations = [
            ['.application-top-bar', 'backgroundColor', 'base-background-blank'],
            ['.brand', 'color', 'text-icons-neutral-intense'],
            ['.brand svg path:first-child', 'fill', 'text-icons-primary-intense'],
            ['.brand svg path:last-child', 'stroke', 'base-background-blank'],
            [
              '.language-selector .onyx-form-element-v2__input-container',
              'borderTopColor',
              'component-border-neutral',
            ],
            ['.theme-chooser > .onyx-icon', 'color', 'text-icons-neutral-medium'],
            [
              '.onyx-switch__toggle',
              'backgroundColor',
              dark ? 'component-cta-default' : 'base-neutral-400',
            ],
          ] as const

          const mismatches = expectations.flatMap(([selector, property, token]) => {
            probe.style.color = `var(--onyx-color-${token})`
            const expected = getComputedStyle(probe).color
            const target = bar.matches(selector) ? bar : bar.querySelector(selector)!
            const actual = getComputedStyle(target)[property]
            return actual === expected ? [] : [{ selector, property, expected, actual }]
          })
          probe.remove()
          return mismatches
        }, theme === 'dark'),
      )
      .toEqual([])

    await page.keyboard.press('Tab')
    await page.keyboard.press('Tab')
    await expect(languagePicker(page)).toBeFocused()

    const focus = await page.locator('.language-selector').evaluate((select) => {
      const probe = document.createElement('span')
      probe.style.color = 'var(--onyx-color-component-focus-primary)'
      select.append(probe)

      const input = select.querySelector('.onyx-form-element-v2__input-container')!
      const styles = getComputedStyle(input)
      return {
        themeColour: getComputedStyle(probe).color,
        actualColour: styles.outlineColor,
        outlineWidth: Number.parseFloat(styles.outlineWidth),
      }
    })
    expect(focus.actualColour).toBe(focus.themeColour)
    expect(focus.outlineWidth).toBeGreaterThan(0)
  })
}

test('loads Source Sans 3 and scales typography with the root text size', async ({ page }) => {
  await openDashboard(page)
  const heading = page.getByRole('heading', { level: 1 })
  const select = languagePicker(page)
  const brand = page.getByText('BlueGauge', { exact: true })
  await page.evaluate(() => document.fonts.ready.then(() => undefined))

  await expect(heading).toHaveCSS('font-family', /Source Sans 3 Variable/)
  expect(
    await page.evaluate(() =>
      [...document.fonts].some(
        (font) => font.family === 'Source Sans 3 Variable' && font.status === 'loaded',
      ),
    ),
  ).toBe(true)

  await expect(heading).toHaveCSS('font-size', '28px')
  await expect(select).toHaveCSS('font-size', '16px')
  await expect(brand).toHaveCSS('font-size', '20px')

  await page.addStyleTag({ content: 'html { font-size: 125%; }' })
  await expect(heading).toHaveCSS('font-size', '35px')
  await expect(select).toHaveCSS('font-size', '20px')
  await expect(brand).toHaveCSS('font-size', '25px')
})
