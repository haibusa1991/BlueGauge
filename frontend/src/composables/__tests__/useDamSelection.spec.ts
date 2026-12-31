import { enableAutoUnmount, flushPromises, mount } from '@vue/test-utils'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { defineComponent, nextTick } from 'vue'

import type { LatestDamData } from '@/services/dams'

import { createDamSelection } from '../useDamSelection'
import { createPeriodSelection } from '../usePeriodSelection'

const damKey = 'bluegauge.damCodes'
const periodKey = 'bluegauge.historicalPeriod'
const today = '2026-12-15'
const yesterday = '2026-12-14'
const codes = ['ISKAR', 'BATAK', 'SRECHENSKA_BARA', 'HRISTO_SMIRNENSKI', 'ALEXANDAR_STAMBOLIYSKI']
const latestPath = '/api/v1/dams/latest-data'
const historicalPath = '/api/v1/dams/historical-data'
const measurement: LatestDamData = {
  currentLevel: 0,
  currentInflow: 0,
  currentOutflow: 0,
  currentTrend: null,
  currentVolume: 0,
  deadVolume: 0,
  totalVolume: 10000,
}
const fetchMock = vi.fn<typeof fetch>()

function responseFor(input: Parameters<typeof fetch>[0]) {
  const url = new URL(String(input), 'http://localhost')

  if (url.pathname === '/api/v1/dams') return Response.json(codes)

  const selected = url.searchParams.get('dam')?.split(',') ?? []
  if (url.pathname === latestPath) {
    return Response.json(Object.fromEntries(selected.map((code) => [code, measurement])))
  }
  if (url.pathname === historicalPath) {
    const date = url.searchParams.get('from')
    return Response.json(
      Object.fromEntries(selected.map((code) => [code, date ? { [date]: 0 } : {}])),
    )
  }
  return new Response(null, { status: 404 })
}

function measurementRequests() {
  return fetchMock.mock.calls.flatMap(([input, init]) => {
    const url = new URL(String(input), 'http://localhost')
    if (url.pathname !== latestPath && url.pathname !== historicalPath) return []

    return [
      { path: url.pathname, query: Object.fromEntries(url.searchParams), signal: init?.signal },
    ]
  })
}

function measurementQueries() {
  return measurementRequests().map(({ path, query }) => ({ path, ...query }))
}

function setup() {
  const showError = vi.fn()
  let dams!: ReturnType<typeof createDamSelection>
  let period!: ReturnType<typeof createPeriodSelection>

  mount(
    defineComponent({
      setup() {
        period = createPeriodSelection(localStorage)
        dams = createDamSelection(period, localStorage, showError)
        return () => null
      },
    }),
  )

  return { dams, period, showError }
}

enableAutoUnmount(afterEach)

beforeEach(() => {
  localStorage.clear()
  vi.setSystemTime(new Date('2026-12-14T22:30:00Z'))
  fetchMock.mockReset()
  fetchMock.mockImplementation(async (input) => responseFor(input))
  vi.stubGlobal('fetch', fetchMock)
})

afterEach(() => {
  vi.useRealTimers()
  vi.restoreAllMocks()
  vi.unstubAllGlobals()
})

describe('dam and period state', () => {
  it.each([undefined, '{broken', '["UNKNOWN"]'])(
    'falls back to an empty selection for %s',
    async (saved) => {
      if (saved !== undefined) localStorage.setItem(damKey, saved)
      localStorage.setItem(periodKey, '{"id":"lastYear"}')

      const { dams, period } = setup()
      expect(dams.catalogueStatus.value).toBe('loading')
      await flushPromises()

      expect(dams.catalogueStatus.value).toBe('ready')
      expect(dams.selectedCodes.value).toEqual([])
      expect(period.id.value).toBe('yesterday')
      expect(period.dates.value).toEqual({ from: yesterday, to: yesterday })
      expect(measurementRequests()).toEqual([])
    },
  )

  it('restores a filtered selection and batches the current and historical requests separately', async () => {
    localStorage.setItem(damKey, JSON.stringify(['BATAK', ...codes, 'UNKNOWN']))
    localStorage.setItem(
      periodKey,
      JSON.stringify({
        id: 'customPeriod',
        customPeriod: { from: '2026-12-01', to: '2026-12-10' },
      }),
    )

    const { dams, period } = setup()
    await flushPromises()

    expect(dams.selectedCodes.value).toEqual([
      'BATAK',
      'ISKAR',
      'SRECHENSKA_BARA',
      'HRISTO_SMIRNENSKI',
    ])
    expect(period.dates.value).toEqual({ from: '2026-12-01', to: '2026-12-10' })
    const dam = 'BATAK,ISKAR,SRECHENSKA_BARA,HRISTO_SMIRNENSKI'
    const queries = measurementQueries()
    expect(queries).toHaveLength(2)
    expect(queries).toEqual(
      expect.arrayContaining([
        { path: latestPath, dam },
        { path: historicalPath, dam, from: '2026-12-01', to: '2026-12-10' },
      ]),
    )
    expect(dams.currentMeasurements.value.BATAK).toEqual(measurement)
    expect(dams.historicalLevels.value.BATAK).toEqual({ '2026-12-01': 0 })
  })

  it('restores the saved period when the dam selection was explicitly cleared', async () => {
    localStorage.setItem(damKey, '[]')
    localStorage.setItem(periodKey, '{"id":"lastYear"}')

    const { dams, period } = setup()
    await flushPromises()

    expect(dams.selectedCodes.value).toEqual([])
    expect(period.id.value).toBe('lastYear')
    expect(measurementRequests()).toHaveLength(0)
  })

  it('rejects invalid codes, duplicates and a fifth dam, and persists clearing the last dam', async () => {
    const { dams } = setup()
    await flushPromises()

    for (const invalid of [codes, ['UNKNOWN'], ['BATAK', 'BATAK']]) {
      dams.setSelectedCodes(invalid)
    }
    expect(dams.selectedCodes.value).toEqual([])

    dams.setSelectedCodes(['ISKAR'])
    await flushPromises()
    expect(measurementQueries()).toEqual(
      expect.arrayContaining([
        { path: latestPath, dam: 'ISKAR' },
        { path: historicalPath, dam: 'ISKAR', from: yesterday, to: yesterday },
      ]),
    )

    dams.setSelectedCodes([])
    await flushPromises()
    expect(localStorage.getItem(damKey)).toBe('[]')
    expect(dams.historicalLevels.value).toEqual({})
    expect(measurementRequests()).toHaveLength(2)
  })

  it('waits for a complete custom period and retains the last complete value in storage', async () => {
    const { dams, period } = setup()
    await flushPromises()

    period.setPeriod('customPeriod')
    period.setCustomRange({ start: new Date(2026, 11, 3) })
    dams.setSelectedCodes(['BATAK'])
    await flushPromises()
    expect(measurementQueries()).toEqual([{ path: latestPath, dam: 'BATAK' }])

    period.setCustomRange({ start: new Date(2026, 11, 3), end: new Date(2026, 11, 2) })
    await flushPromises()
    expect(measurementRequests()).toHaveLength(1)

    period.setCustomRange({ start: new Date(2026, 11, 3), end: new Date(2026, 11, 8) })
    await flushPromises()
    expect(measurementQueries()[1]).toEqual({
      path: historicalPath,
      dam: 'BATAK',
      from: '2026-12-03',
      to: '2026-12-08',
    })

    period.setCustomRange({ start: new Date(2026, 11, 10) })
    await flushPromises()
    expect(measurementRequests()).toHaveLength(2)
    expect(JSON.parse(localStorage.getItem(periodKey) ?? '{}').customPeriod).toEqual({
      from: '2026-12-03',
      to: '2026-12-08',
    })
  })

  it('batches simultaneous changes and discards both responses for a previous dam selection', async () => {
    const oldLatest = Promise.withResolvers<Response>()
    const oldHistory = Promise.withResolvers<Response>()
    const { dams, period } = setup()
    await flushPromises()

    fetchMock.mockImplementation(async (input) => {
      const url = new URL(String(input), 'http://localhost')
      if (url.searchParams.get('dam') === 'ISKAR') {
        return url.pathname === latestPath ? oldLatest.promise : oldHistory.promise
      }
      return responseFor(input)
    })
    period.setPeriod('customDay')
    period.setCustomDay(new Date(2026, 11, 15))
    dams.setSelectedCodes(['ISKAR'])
    await nextTick()

    const previousRequests = measurementRequests()
    expect(previousRequests).toHaveLength(2)
    expect(measurementQueries()).toEqual(
      expect.arrayContaining([
        { path: latestPath, dam: 'ISKAR' },
        { path: historicalPath, dam: 'ISKAR', from: today, to: today },
      ]),
    )

    dams.setSelectedCodes(['BATAK'])
    period.setPeriod('yesterday')
    await flushPromises()

    expect(measurementRequests()).toHaveLength(4)
    expect(previousRequests.every(({ signal }) => signal?.aborted)).toBe(true)
    expect(measurementQueries().slice(2)).toEqual(
      expect.arrayContaining([
        { path: latestPath, dam: 'BATAK' },
        { path: historicalPath, dam: 'BATAK', from: yesterday, to: yesterday },
      ]),
    )
    oldLatest.resolve(Response.json({ ISKAR: measurement }))
    oldHistory.resolve(Response.json({ ISKAR: { [today]: 70 } }))
    await flushPromises()
    expect(dams.currentMeasurements.value).toEqual({ BATAK: measurement })
    expect(dams.historicalLevels.value).toEqual({ BATAK: { [yesterday]: 0 } })
  })

  it('keeps in-flight readings for retained dams and merges out-of-order responses', async () => {
    const { dams } = setup()
    await flushPromises()

    const latest = Promise.withResolvers<Response>()
    const historical = Promise.withResolvers<Response>()
    fetchMock.mockImplementation(async (input) => {
      const url = new URL(String(input), 'http://localhost')
      if (url.searchParams.get('dam') === 'ISKAR,BATAK') {
        return url.pathname === latestPath ? latest.promise : historical.promise
      }
      return responseFor(input)
    })

    dams.setSelectedCodes(['ISKAR', 'BATAK'])
    await nextTick()
    const firstBatch = measurementRequests()
    expect(firstBatch).toHaveLength(2)

    dams.setSelectedCodes(['ISKAR', 'SRECHENSKA_BARA'])
    await flushPromises()

    expect(firstBatch.every(({ signal }) => signal?.aborted === false)).toBe(true)
    expect(measurementQueries().slice(2)).toEqual(
      expect.arrayContaining([
        { path: latestPath, dam: 'SRECHENSKA_BARA' },
        { path: historicalPath, dam: 'SRECHENSKA_BARA', from: yesterday, to: yesterday },
      ]),
    )
    expect(measurementRequests()).toHaveLength(4)
    expect(dams.currentLoadingCodes.value).toEqual(['ISKAR'])
    expect(dams.historyLoadingCodes.value).toEqual(['ISKAR'])
    expect(dams.currentMeasurements.value).toEqual({ SRECHENSKA_BARA: measurement })
    expect(dams.historicalLevels.value).toEqual({ SRECHENSKA_BARA: { [yesterday]: 0 } })

    latest.resolve(Response.json({ ISKAR: measurement, BATAK: measurement }))
    historical.resolve(Response.json({ ISKAR: { [yesterday]: 50 }, BATAK: { [yesterday]: 80 } }))
    await flushPromises()

    expect(dams.currentMeasurements.value).toEqual({
      ISKAR: measurement,
      SRECHENSKA_BARA: measurement,
    })
    expect(dams.historicalLevels.value).toEqual({
      ISKAR: { [yesterday]: 50 },
      SRECHENSKA_BARA: { [yesterday]: 0 },
    })
    expect(dams.currentLoadingCodes.value).toEqual([])
    expect(dams.historyLoadingCodes.value).toEqual([])
  })

  it('discards a stale history response and clears loading after a failed range request', async () => {
    const { dams, period, showError } = setup()
    await flushPromises()
    dams.setSelectedCodes(['ISKAR'])
    await flushPromises()

    const stale = Promise.withResolvers<Response>()
    const active = Promise.withResolvers<Response>()
    fetchMock.mockReturnValueOnce(stale.promise).mockReturnValueOnce(active.promise)
    period.setPeriod('lastWeek')
    await nextTick()
    expect(dams.historyLoading.value).toBe(true)
    expect(dams.historicalLevels.value).toEqual({})

    period.setPeriod('lastMonth')
    await nextTick()
    expect(measurementQueries().filter(({ path }) => path === historicalPath)).toEqual([
      { path: historicalPath, dam: 'ISKAR', from: yesterday, to: yesterday },
      { path: historicalPath, dam: 'ISKAR', from: '2026-12-08', to: today },
      { path: historicalPath, dam: 'ISKAR', from: '2026-11-01', to: '2026-11-30' },
    ])
    const staleRequest = measurementRequests().find(({ query }) => query.from === '2026-12-08')
    expect(staleRequest?.signal?.aborted).toBe(true)
    stale.resolve(Response.json({ ISKAR: { '2026-12-08': 0 } }))
    await flushPromises()
    expect(dams.historicalLevels.value).toEqual({})
    expect(dams.historyLoading.value).toBe(true)

    active.resolve(new Response(null, { status: 503 }))
    await flushPromises()
    expect(dams.historyLoading.value).toBe(false)
    expect(dams.historicalLevels.value).toEqual({})
    expect(dams.currentMeasurements.value).toEqual({ ISKAR: measurement })
    expect(showError).not.toHaveBeenCalled()
  })

  it('loads single-day history for today independently of the latest reading', async () => {
    localStorage.setItem(damKey, '["ISKAR"]')
    localStorage.setItem(periodKey, JSON.stringify({ id: 'customDay', customDay: today }))
    const currentResponse = Promise.withResolvers<Response>()
    const todayHistory = Promise.withResolvers<Response>()
    fetchMock.mockImplementation(async (input) => {
      const url = new URL(String(input), 'http://localhost')
      if (url.pathname === latestPath) return currentResponse.promise
      if (url.pathname === historicalPath && url.searchParams.get('from') === today) {
        return todayHistory.promise
      }
      return responseFor(input)
    })

    const { dams, period } = setup()
    await flushPromises()

    const currentRequest = measurementRequests().find(({ path }) => path === latestPath)
    expect(dams.currentLoading.value).toBe(true)
    expect(dams.historyLoading.value).toBe(true)
    expect(currentRequest?.query).toEqual({ dam: 'ISKAR' })
    expect(measurementRequests()).toHaveLength(2)
    expect(measurementQueries()).toContainEqual({
      path: historicalPath,
      dam: 'ISKAR',
      from: today,
      to: today,
    })

    todayHistory.resolve(Response.json({ ISKAR: { [today]: 63.25 } }))
    await flushPromises()
    expect(dams.historicalLevels.value).toEqual({ ISKAR: { [today]: 63.25 } })
    expect(dams.historyLoading.value).toBe(false)
    expect(dams.currentLoading.value).toBe(true)
    expect(dams.currentMeasurements.value).toEqual({})

    period.setPeriod('yesterday')
    await flushPromises()
    expect(dams.historicalLevels.value).toEqual({ ISKAR: { [yesterday]: 0 } })
    expect(currentRequest?.signal?.aborted).toBe(false)
    expect(measurementRequests().filter(({ path }) => path === latestPath)).toHaveLength(1)

    currentResponse.resolve(Response.json({ ISKAR: measurement }))
    await flushPromises()
    expect(dams.currentLoading.value).toBe(false)
    expect(dams.currentMeasurements.value).toEqual({ ISKAR: measurement })
    expect(dams.historicalLevels.value).toEqual({ ISKAR: { [yesterday]: 0 } })
  })

  it('ignores extra codes, retains omitted results and aborts pending requests on clear', async () => {
    const { dams } = setup()
    await flushPromises()

    fetchMock.mockResolvedValueOnce(Response.json({ ISKAR: measurement, UNKNOWN: measurement }))
    dams.setSelectedCodes(['ISKAR', 'BATAK'])
    await flushPromises()
    expect(dams.currentMeasurements.value).toEqual({ ISKAR: measurement })
    expect(dams.selectedCodes.value).toEqual(['ISKAR', 'BATAK'])

    dams.setSelectedCodes(['BATAK'])
    await nextTick()
    expect(measurementRequests()).toHaveLength(2)
    expect(dams.currentMeasurements.value).toEqual({})
    expect(dams.historicalLevels.value).toEqual({ BATAK: { [yesterday]: 0 } })

    const pendingLatest = Promise.withResolvers<Response>()
    const pendingHistory = Promise.withResolvers<Response>()
    fetchMock.mockReturnValueOnce(pendingLatest.promise).mockReturnValueOnce(pendingHistory.promise)
    dams.setSelectedCodes(['BATAK', 'SRECHENSKA_BARA'])
    await nextTick()
    expect(dams.currentLoadingCodes.value).toEqual(['SRECHENSKA_BARA'])
    expect(dams.historyLoadingCodes.value).toEqual(['SRECHENSKA_BARA'])

    dams.setSelectedCodes([])
    await nextTick()
    const requests = measurementRequests()
    expect(requests).toHaveLength(4)
    expect(requests.slice(2).every(({ signal }) => signal?.aborted)).toBe(true)
    expect(dams.currentLoading.value).toBe(false)

    pendingLatest.resolve(Response.json({ SRECHENSKA_BARA: measurement }))
    pendingHistory.resolve(Response.json({ SRECHENSKA_BARA: { [yesterday]: 45 } }))
    await flushPromises()
    expect(dams.currentMeasurements.value).toEqual({})
    expect(dams.historicalLevels.value).toEqual({})
    expect(dams.currentLoading.value).toBe(false)
    expect(dams.historyLoading.value).toBe(false)
  })

  it('reports a catalogue failure without requesting measurements or replacing saved choices', async () => {
    localStorage.setItem(damKey, '["BATAK"]')
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 503 }))

    const { dams, showError } = setup()
    await flushPromises()

    expect(showError).toHaveBeenCalledTimes(1)
    expect(dams.catalogueStatus.value).toBe('error')
    expect(dams.catalogue.value).toEqual([])
    expect(localStorage.getItem(damKey)).toBe('["BATAK"]')
    expect(measurementRequests()).toHaveLength(0)
  })

  it('keeps selection active when saving and fetching measurements fail', async () => {
    const { dams, showError } = setup()
    await flushPromises()

    vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new DOMException('Storage unavailable', 'QuotaExceededError')
    })
    fetchMock.mockImplementation(async () => new Response(null, { status: 503 }))
    dams.setSelectedCodes(['BATAK'])
    await flushPromises()

    expect(dams.selectedCodes.value).toEqual(['BATAK'])
    expect(dams.currentLoading.value).toBe(false)
    expect(dams.currentMeasurements.value).toEqual({})
    expect(dams.historicalLevels.value).toEqual({})
    expect(measurementRequests()).toHaveLength(2)
    expect(showError).not.toHaveBeenCalled()
  })
})
