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

export async function getDamData(
  codes: readonly string[],
  { from, to }: DamDateRange,
  signal: AbortSignal,
) {
  const query = new URLSearchParams({ dam: codes.join(','), from, to })
  const response = await fetchJson<DamDataResponse>(`/api/v1/dams/data?${query}`, signal)

  return Object.fromEntries(response.flatMap((entry) => Object.entries(entry)))
}
