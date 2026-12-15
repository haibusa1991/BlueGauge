import type { Page } from '@playwright/test'

export const damCodes = [
  'ISKAR',
  'BATAK',
  'SRECHENSKA_BARA',
  'HRISTO_SMIRNENSKI',
  'ALEXANDAR_STAMBOLIYSKI',
  'BOLYAM_BEGLIK_SHIROKA_POLYANA',
]

export async function mockDamApi(page: Page) {
  const requests: Record<string, string>[] = []
  await page.route('**/api/v1/dams', (route) => route.fulfill({ json: damCodes }))
  await page.route('**/api/v1/dams/data?*', (route) => {
    const params = new URL(route.request().url()).searchParams
    requests.push(Object.fromEntries(params))

    const selected = params.get('dam')?.split(',') ?? []
    return route.fulfill({
      json: selected.map((code) => ({
        [code]: { levelPercentage: 78.45, inflow: 12.35, outflow: 0, trend: null },
      })),
    })
  })

  return requests
}
