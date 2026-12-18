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

const measurements: Partial<Record<string, Omit<DamMeasurement, 'historicalLevels'>>> = {
  ISKAR: {
    currentLevel: 78.45,
    currentInflow: 12.35,
    currentOutflow: 8.2,
    currentTrend: 'INCREASING',
  },
  HRISTO_SMIRNENSKI: {
    currentLevel: 72.31,
    currentInflow: 0.9,
    currentOutflow: 1.15,
    currentTrend: 'DECREASING',
  },
  BOLYAM_BEGLIK_SHIROKA_POLYANA: {
    currentLevel: 91.08,
    currentInflow: 0,
    currentOutflow: 0,
    currentTrend: 'UNCHANGED',
  },
}
const defaultMeasurement = {
  currentLevel: 64.82,
  currentInflow: 4.5,
  currentOutflow: 6.75,
  currentTrend: null,
}

function damMeasurement(code: string, from: string, to: string): DamMeasurement {
  const current = measurements[code] ?? defaultMeasurement
  const daily: DamMeasurement['historicalLevels'] = {
    '2026-12-01': current.currentLevel ?? undefined,
    '2026-12-03': code === 'BATAK' ? 0 : (current.currentLevel ?? undefined),
    '2026-12-15': current.currentLevel ?? undefined,
  }
  if (code !== 'BATAK') daily['2026-12-02'] = current.currentLevel ?? undefined

  const historicalLevels = Object.fromEntries(
    Object.entries(daily).filter(([date]) => date >= from && date <= to),
  )
  return { ...current, historicalLevels }
}

export async function mockDamApi(
  page: Page,
  respond?: (route: Route, query: URLSearchParams) => Promise<void> | undefined,
) {
  const requests: Record<string, string>[] = []
  await page.route('**/api/v1/dams', (route) => route.fulfill({ json: damCodes }))
  await page.route('**/api/v1/dams/update', (route) =>
    route.fulfill({ json: { lastUpdate: '2026-12-03' } }),
  )
  await page.route('**/api/v1/dams/data?*', (route) => {
    const params = new URL(route.request().url()).searchParams
    requests.push(Object.fromEntries(params))

    const response = respond?.(route, params)
    if (response) return response

    const selected = params.get('dam')?.split(',') ?? []
    const from = params.get('from') ?? ''
    const to = params.get('to') ?? ''
    return route.fulfill({
      json: selected.map((code) => ({
        [code]: damMeasurement(code, from, to),
      })),
    })
  })

  return requests
}
