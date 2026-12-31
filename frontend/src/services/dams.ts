type DamTrend = 'UP' | 'DOWN' | 'SIDE' | 'OVERFLOW'

/** Levels are percentages from 0 to 100, volumes are in m³, and flows are in L/s. */
export interface LatestDamData {
  currentLevel: number | null
  currentInflow: number | null
  currentOutflow: number | null
  currentTrend: DamTrend | null
  currentVolume: number
  deadVolume: number
  totalVolume: number
  location?: string | null
}

export interface DamDateRange {
  from: string
  to: string
}

export type LatestDamDataResponse = Partial<Record<string, LatestDamData>>
export type HistoricalDamLevels = Partial<Record<string, number>>
export type HistoricalDamDataResponse = Partial<Record<string, HistoricalDamLevels>>

async function fetchJson<T>(url: string, signal: AbortSignal): Promise<T> {
  const response = await fetch(url, { signal })

  if (!response.ok) {
    throw new Error(`Dam API request failed with status ${response.status}`)
  }

  return response.json()
}

export function getDamCodes(signal: AbortSignal) {
  return fetchJson<string[]>('/api/v1/dams', signal)
}

export async function getLastUpdate(signal: AbortSignal): Promise<string | undefined> {
  const response = await fetch('/api/v1/dams/last-update', { signal, redirect: 'manual' })
  if (response.status !== 200) return

  const date: unknown = await response.json()
  if (
    typeof date === 'string' &&
    /^\d{4}-\d{2}-\d{2}$/.test(date) &&
    Number.isFinite(Date.parse(date))
  ) {
    return date
  }
}

export function getLatestDamData(codes: readonly string[], signal: AbortSignal) {
  const query = new URLSearchParams({ dam: codes.join(',') })
  return fetchJson<LatestDamDataResponse>(`/api/v1/dams/latest-data?${query}`, signal)
}

export function getHistoricalDamData(
  codes: readonly string[],
  { from, to }: DamDateRange,
  signal: AbortSignal,
) {
  const query = new URLSearchParams({ dam: codes.join(','), from, to })
  return fetchJson<HistoricalDamDataResponse>(`/api/v1/dams/historical-data?${query}`, signal)
}
