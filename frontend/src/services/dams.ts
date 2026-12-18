export interface DamMeasurement {
  currentLevel: number | null
  currentInflow: number
  currentOutflow: number
  currentTrend: string | null
  historicalLevels: Partial<Record<string, number>>
}

export interface DamDateRange {
  from: string
  to: string
}

type DamDataResponse = Record<string, DamMeasurement>[]

interface LastUpdateResponse {
  lastUpdate: string
}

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

export async function getLastUpdate(signal: AbortSignal): Promise<LastUpdateResponse | undefined> {
  const response = await fetch('/api/v1/dams/update', { signal, redirect: 'manual' })
  if (response.status !== 200) return

  return response.json()
}

export async function getDamData(
  codes: readonly string[],
  { from, to }: DamDateRange,
  signal: AbortSignal,
) {
  const query = new URLSearchParams({ dam: codes.join(','), from, to })
  const response = await fetchJson<DamDataResponse>(`/api/v1/dams/data?${query}`, signal)

  return Object.fromEntries(response.flatMap((entry) => Object.entries(entry)))
}
