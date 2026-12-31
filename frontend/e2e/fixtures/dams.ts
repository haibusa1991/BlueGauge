import type { Page, Route } from '@playwright/test'

import type { HistoricalDamLevels, LatestDamData } from '../../src/services/dams'

export const damCodes = ['ISKA', 'BATA', 'SRBA', 'HRSM', 'ALST', 'GBSP']

const measurements: Record<string, Partial<LatestDamData>> = {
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
    location: '41.841,24.132',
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

function latestMeasurement(code: string): LatestDamData {
  const current = { ...defaultMeasurement, ...measurements[code] }

  return { ...current, currentVolume: (current.currentLevel ?? 0) * 100 }
}

function historicalLevels(code: string, from: string, to: string): HistoricalDamLevels {
  const level = latestMeasurement(code).currentLevel ?? undefined
  const daily: HistoricalDamLevels = {
    '2026-12-01': level,
    '2026-12-03': code === 'BATA' ? 0 : level,
    '2026-12-15': level,
  }
  if (code !== 'BATA') daily['2026-12-02'] = level

  return Object.fromEntries(Object.entries(daily).filter(([date]) => date >= from && date <= to))
}

type DamDataEndpoint = 'latest' | 'historical'
type DamDataResponder = (route: Route, query: URLSearchParams) => Promise<void> | undefined
type DamDataRequest = { endpoint: DamDataEndpoint; query: Record<string, string> }

export async function mockDamApi(
  page: Page,
  respond?: Partial<Record<DamDataEndpoint, DamDataResponder>>,
) {
  const requests: DamDataRequest[] = []
  await page.route('**/api/v1/dams', (route) => route.fulfill({ json: damCodes }))
  await page.route('**/api/v1/dams/last-update', (route) => route.fulfill({ json: '2026-12-03' }))
  await page.route('**/api/v1/dams/{latest,historical}-data?*', (route) => {
    const url = new URL(route.request().url())
    const endpoint = url.pathname.endsWith('/latest-data') ? 'latest' : 'historical'
    const params = url.searchParams
    requests.push({ endpoint, query: Object.fromEntries(params) })

    const response = respond?.[endpoint]?.(route, params)
    if (response) return response

    const selected = params.get('dam')?.split(',') ?? []
    if (endpoint === 'latest') {
      return route.fulfill({
        json: Object.fromEntries(selected.map((code) => [code, latestMeasurement(code)])),
      })
    }

    const from = params.get('from') ?? ''
    const to = params.get('to') ?? ''
    return route.fulfill({
      json: Object.fromEntries(selected.map((code) => [code, historicalLevels(code, from, to)])),
    })
  })

  return requests
}
