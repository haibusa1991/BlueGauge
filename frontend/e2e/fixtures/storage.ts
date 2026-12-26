import type { Page } from '@playwright/test'

import packageJson from '../../package.json' with { type: 'json' }

export const applicationVersion = packageJson.version

export async function seedVersionedStorage(page: Page, values: Record<string, string>) {
  await page.addInitScript(
    ({ version, values }) => {
      if (localStorage.getItem('bluegauge.version') === version) return

      localStorage.setItem('bluegauge.version', version)
      for (const [key, value] of Object.entries(values)) localStorage.setItem(key, value)
    },
    { version: applicationVersion, values },
  )
}
