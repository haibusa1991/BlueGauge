import { enableAutoUnmount, flushPromises, mount } from '@vue/test-utils'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { defineComponent, nextTick } from 'vue'

import type { DamMeasurement } from '@/services/dams'

import { createDamSelection } from '../useDamSelection'
import { createPeriodSelection } from '../usePeriodSelection'

const damKey = 'bluegauge.damCodes'
const periodKey = 'bluegauge.historicalPeriod'
const today = '2026-12-15'
const yesterday = '2026-12-14'
const codes = ['ISKAR', 'BATAK', 'SRECHENSKA_BARA', 'HRISTO_SMIRNENSKI', 'ALEXANDAR_STAMBOLIYSKI']
const measurement: DamMeasurement = {
  currentLevel: 0,
  currentInflow: 0,
  currentOutflow: 0,
  currentTrend: null,
  currentVolume: 0,
  deadVolume: 0,
  totalVolume: 10000,
  historicalLevels: {},
}
const fetchMock = vi.fn<typeof fetch>()

function measurementOn(date: string) {
  return { ...measurement, historicalLevels: { [date]: 0 } }
}

function responseFor(input: Parameters<typeof fetch>[0]) {
  const url = new URL(String(input), 'http://localhost')

  if (url.pathname === '/api/v1/dams') return Response.json(codes)

  const selected = url.searchParams.get('dam')?.split(',') ?? []
  const date = url.searchParams.get('from')
  return Response.json(
    Object.fromEntries(selected.map((code) => [code, date ? measurementOn(date) : measurement])),
  )
}

function measurementRequests() {
  return fetchMock.mock.calls.flatMap(([input, init]) => {
    const url = new URL(String(input), 'http://localhost')
    return url.pathname === '/api/v1/dams/data'
      ? [{ query: Object.fromEntries(url.searchParams), signal: init?.signal }]
      : []
  })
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
    const queries = measurementRequests().map(({ query }) => query)
    expect(queries).toHaveLength(2)
    expect(queries).toEqual(
      expect.arrayContaining([
        { dam, from: today, to: today },
        { dam, from: '2026-12-01', to: '2026-12-10' },
      ]),
    )
    expect(dams.currentDate.value).toBe(today)
    expect(dams.currentMeasurements.value.BATAK).toEqual(measurementOn(today))
    expect(dams.measurements.value.BATAK).toEqual(measurementOn('2026-12-01'))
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
    expect(measurementRequests().map(({ query }) => query)).toEqual([
      { dam: 'ISKAR', from: today, to: today },
      { dam: 'ISKAR', from: yesterday, to: yesterday },
    ])

    dams.setSelectedCodes([])
    await flushPromises()
    expect(localStorage.getItem(damKey)).toBe('[]')
    expect(dams.measurements.value).toEqual({})
    expect(measurementRequests()).toHaveLength(2)
  })

  it('waits for a complete custom period and retains the last complete value in storage', async () => {
    const { dams, period } = setup()
    await flushPromises()

    period.setPeriod('customPeriod')
    period.setCustomRange({ start: new Date(2026, 11, 3) })
    dams.setSelectedCodes(['BATAK'])
    await flushPromises()
    expect(measurementRequests().map(({ query }) => query)).toEqual([
      { dam: 'BATAK', from: today, to: today },
    ])

    period.setCustomRange({ start: new Date(2026, 11, 3), end: new Date(2026, 11, 2) })
    await flushPromises()
    expect(measurementRequests()).toHaveLength(1)

    period.setCustomRange({ start: new Date(2026, 11, 3), end: new Date(2026, 11, 8) })
    await flushPromises()
    expect(measurementRequests()[1]?.query).toEqual({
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

  it('combines simultaneous changes and ignores a late response from an aborted request', async () => {
    const oldResponse = Promise.withResolvers<Response>()
    const { dams, period } = setup()
    await flushPromises()

    fetchMock.mockReturnValueOnce(oldResponse.promise)
    period.setPeriod('customDay')
    period.setCustomDay(new Date(2026, 11, 15))
    dams.setSelectedCodes(['ISKAR'])
    await nextTick()

    dams.setSelectedCodes(['BATAK'])
    period.setPeriod('yesterday')
    await flushPromises()

    const requests = measurementRequests()
    expect(requests).toHaveLength(3)
    expect(requests[0]?.signal?.aborted).toBe(true)
    expect(requests.slice(1).map(({ query }) => query)).toEqual(
      expect.arrayContaining([
        { dam: 'BATAK', from: today, to: today },
        { dam: 'BATAK', from: yesterday, to: yesterday },
      ]),
    )
    oldResponse.resolve(Response.json({ ISKAR: measurement }))
    await flushPromises()
    expect(dams.currentMeasurements.value).toEqual({ BATAK: measurementOn(today) })
    expect(dams.measurements.value).toEqual({ BATAK: measurementOn(yesterday) })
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
    expect(dams.measurements.value).toEqual({})

    period.setPeriod('lastMonth')
    await nextTick()
    expect(measurementRequests().map(({ query }) => query)).toEqual([
      { dam: 'ISKAR', from: today, to: today },
      { dam: 'ISKAR', from: yesterday, to: yesterday },
      { dam: 'ISKAR', from: '2026-12-08', to: today },
      { dam: 'ISKAR', from: '2026-11-01', to: '2026-11-30' },
    ])
    expect(measurementRequests()[2]?.signal?.aborted).toBe(true)
    stale.resolve(Response.json({ ISKAR: measurementOn('2026-12-08') }))
    await flushPromises()
    expect(dams.measurements.value).toEqual({})
    expect(dams.historyLoading.value).toBe(true)

    active.resolve(new Response(null, { status: 503 }))
    await flushPromises()
    expect(dams.historyLoading.value).toBe(false)
    expect(dams.measurements.value).toEqual({})
    expect(dams.currentMeasurements.value).toEqual({ ISKAR: measurementOn(today) })
    expect(showError).not.toHaveBeenCalled()
  })

  it('shares the pending and completed current request with single-day history for today', async () => {
    localStorage.setItem(damKey, '["ISKAR"]')
    localStorage.setItem(periodKey, JSON.stringify({ id: 'customDay', customDay: today }))
    const currentResponse = Promise.withResolvers<Response>()
    fetchMock
      .mockResolvedValueOnce(Response.json(codes))
      .mockReturnValueOnce(currentResponse.promise)

    const { dams, period } = setup()
    await flushPromises()

    const [currentRequest] = measurementRequests()
    expect(dams.currentLoading.value).toBe(true)
    expect(dams.historyLoading.value).toBe(true)
    expect(currentRequest?.query).toEqual({ dam: 'ISKAR', from: today, to: today })
    expect(measurementRequests()).toHaveLength(1)

    period.setPeriod('yesterday')
    await flushPromises()
    expect(measurementRequests()).toHaveLength(2)
    expect(dams.measurements.value).toEqual({ ISKAR: measurementOn(yesterday) })
    expect(dams.historyLoading.value).toBe(false)
    expect(dams.currentMeasurements.value).toEqual({})
    expect(currentRequest?.signal?.aborted).toBe(false)

    period.setPeriod('customDay')
    await nextTick()
    expect(measurementRequests()).toHaveLength(2)
    expect(dams.measurements.value).toEqual({})
    expect(dams.historyLoading.value).toBe(true)

    const currentMeasurement = {
      ...measurement,
      currentLevel: 78.45,
      historicalLevels: { [today]: 78.45 },
    }
    currentResponse.resolve(Response.json({ ISKAR: currentMeasurement }))
    await flushPromises()
    expect(dams.currentLoading.value).toBe(false)
    expect(dams.historyLoading.value).toBe(false)
    expect(dams.currentMeasurements.value).toEqual({ ISKAR: currentMeasurement })
    expect(dams.measurements.value).toEqual(dams.currentMeasurements.value)

    period.setPeriod('customPeriod')
    period.setCustomRange({ start: new Date(2026, 11, 15), end: new Date(2026, 11, 15) })
    await flushPromises()
    expect(measurementRequests()).toHaveLength(2)
    expect(dams.measurements.value).toEqual(dams.currentMeasurements.value)
  })

  it('ignores extra response codes and clears current state when the selection is cleared', async () => {
    const { dams } = setup()
    await flushPromises()

    fetchMock.mockResolvedValueOnce(Response.json({ ISKAR: measurement, UNKNOWN: measurement }))
    dams.setSelectedCodes(['ISKAR', 'BATAK'])
    await flushPromises()
    expect(dams.currentMeasurements.value).toEqual({ ISKAR: measurement })
    expect(dams.selectedCodes.value).toEqual(['ISKAR', 'BATAK'])

    const pending = Promise.withResolvers<Response>()
    fetchMock.mockReturnValueOnce(pending.promise)
    dams.setSelectedCodes(['BATAK'])
    await nextTick()
    expect(dams.currentLoading.value).toBe(true)

    dams.setSelectedCodes([])
    await nextTick()
    const requests = measurementRequests()
    expect(requests).toHaveLength(4)
    expect(requests.slice(2).every(({ signal }) => signal?.aborted)).toBe(true)
    expect(dams.currentDate.value).toBeUndefined()
    expect(dams.currentLoading.value).toBe(false)

    pending.reject(new Error('Aborted'))
    await flushPromises()
    expect(dams.currentMeasurements.value).toEqual({})
    expect(dams.currentLoading.value).toBe(false)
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
    expect(dams.measurements.value).toEqual({})
    expect(measurementRequests()).toHaveLength(2)
    expect(showError).not.toHaveBeenCalled()
  })
})
