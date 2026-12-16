import type { Page, Route } from '@playwright/test'

import type { DamMeasurement } from '../../src/services/dams'

export const damCodes = [
  'ISKAR',
  'BATAK',
  'SRECHENSKA_BARA',
  'HRISTO_SMIRNENSKI',
  'ALEXANDAR_STAMBOLIYSKI',
  'BOLYAM_BEGLIK_SHIROKA_POLYANA',
]

const measurements: Partial<Record<string, DamMeasurement>> = {
  ISKAR: { levelPercentage: 78.45, inflow: 12.35, outflow: 8.2, trend: 'INCREASING' },
  HRISTO_SMIRNENSKI: { levelPercentage: 72.31, inflow: 0.9, outflow: 1.15, trend: 'DECREASING' },
  BOLYAM_BEGLIK_SHIROKA_POLYANA: {
    levelPercentage: 91.08,
    inflow: 0,
    outflow: 0,
    trend: 'UNCHANGED',
  },
}
const defaultMeasurement = { levelPercentage: 64.82, inflow: 4.5, outflow: 6.75, trend: null }

export async function mockDamApi(
  page: Page,
  respond?: (route: Route, query: URLSearchParams) => Promise<void> | undefined,
) {
  const requests: Record<string, string>[] = []
  await page.route('**/api/v1/dams', (route) => route.fulfill({ json: damCodes }))
  await page.route('**/api/v1/dams/data?*', (route) => {
    const params = new URL(route.request().url()).searchParams
    requests.push(Object.fromEntries(params))

    const response = respond?.(route, params)
    if (response) return response

    const selected = params.get('dam')?.split(',') ?? []
    return route.fulfill({
      json: selected.map((code) => ({
        [code]: measurements[code] ?? defaultMeasurement,
      })),
    })
  })

  return requests
}
