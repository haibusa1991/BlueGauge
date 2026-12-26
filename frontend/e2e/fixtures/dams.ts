import type { Page, Route } from '@playwright/test'

import type { DamMeasurement } from '../../src/services/dams'

export const damCodes = ['ISKA', 'BATA', 'SRBA', 'HRSM', 'ALST', 'GBSP']

const measurements: Record<string, Partial<DamMeasurement>> = {
  ISKA: {
    currentLevel: 78.45,
    currentInflow: 12350,
    currentOutflow: 8200,
    currentTrend: 'UP',
  },
  HRSM: {
    currentLevel: 72.31,
    currentInflow: 900,
    currentOutflow: 1150,
    currentTrend: 'DOWN',
  },
  GBSP: {
    currentLevel: 91.08,
    currentInflow: 0,
    currentOutflow: 0,
    currentTrend: 'SIDE',
  },
}
const defaultMeasurement = {
  currentLevel: 64.82,
  currentInflow: 4500,
  currentOutflow: 6750,
  currentTrend: null,
  deadVolume: 0,
  totalVolume: 10000,
}

function damMeasurement(code: string, from: string, to: string): DamMeasurement {
  const current = { ...defaultMeasurement, ...measurements[code] }
  const daily: DamMeasurement['historicalLevels'] = {
    '2026-12-01': current.currentLevel ?? undefined,
    '2026-12-03': code === 'BATA' ? 0 : (current.currentLevel ?? undefined),
    '2026-12-15': current.currentLevel ?? undefined,
  }
  if (code !== 'BATA') daily['2026-12-02'] = current.currentLevel ?? undefined

  const historicalLevels = Object.fromEntries(
    Object.entries(daily).filter(([date]) => date >= from && date <= to),
  )
  return { ...current, currentVolume: (current.currentLevel ?? 0) * 100, historicalLevels }
}

export async function mockDamApi(
  page: Page,
  respond?: (route: Route, query: URLSearchParams) => Promise<void> | undefined,
) {
  const requests: Record<string, string>[] = []
  await page.route('**/api/v1/dams', (route) => route.fulfill({ json: damCodes }))
  await page.route('**/api/v1/dams/last-update', (route) => route.fulfill({ json: '2026-12-03' }))
  await page.route('**/api/v1/dams/data?*', (route) => {
    const params = new URL(route.request().url()).searchParams
    requests.push(Object.fromEntries(params))

    const response = respond?.(route, params)
    if (response) return response

    const selected = params.get('dam')?.split(',') ?? []
    const from = params.get('from') ?? ''
    const to = params.get('to') ?? ''
    return route.fulfill({
      json: Object.fromEntries(selected.map((code) => [code, damMeasurement(code, from, to)])),
    })
  })

  return requests
}
