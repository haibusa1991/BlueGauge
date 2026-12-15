import { enableAutoUnmount, flushPromises, mount } from '@vue/test-utils'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { defineComponent, nextTick } from 'vue'

import { createDamSelection } from '../useDamSelection'
import { createPeriodSelection } from '../usePeriodSelection'

const damKey = 'bluegauge.damCodes'
const periodKey = 'bluegauge.historicalPeriod'
const codes = ['ISKAR', 'BATAK', 'SRECHENSKA_BARA', 'HRISTO_SMIRNENSKI', 'ALEXANDAR_STAMBOLIYSKI']
const measurement = { levelPercentage: 0, inflow: 0, outflow: 0, trend: null }
const fetchMock = vi.fn<typeof fetch>()

function responseFor(input: Parameters<typeof fetch>[0]) {
  const url = new URL(String(input), 'http://localhost')

  if (url.pathname === '/api/v1/dams') return Response.json(codes)

  const selected = url.searchParams.get('dam')?.split(',') ?? []
  return Response.json(selected.map((code) => ({ [code]: measurement })))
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
        period = createPeriodSelection()
        dams = createDamSelection(period, showError)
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
      expect(period.id.value).toBe('today')
      expect(measurementRequests()).toEqual([])
    },
  )

  it('restores a filtered selection and a custom range with one request', async () => {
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
    expect(measurementRequests()).toHaveLength(1)
    expect(measurementRequests()[0]?.query).toEqual({
      dam: 'BATAK,ISKAR,SRECHENSKA_BARA,HRISTO_SMIRNENSKI',
      from: '2026-12-01',
      to: '2026-12-10',
    })
    expect(dams.measurements.value.BATAK).toEqual(measurement)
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
    expect(measurementRequests()[0]?.query).toEqual({
      dam: 'ISKAR',
      from: '2026-12-15',
      to: '2026-12-15',
    })

    dams.setSelectedCodes([])
    await flushPromises()
    expect(localStorage.getItem(damKey)).toBe('[]')
    expect(dams.measurements.value).toEqual({})
    expect(measurementRequests()).toHaveLength(1)
  })

  it('waits for a complete custom period and retains the last complete value in storage', async () => {
    const { dams, period } = setup()
    await flushPromises()

    period.setPeriod('customPeriod')
    period.setCustomRange({ start: new Date(2026, 11, 3) })
    dams.setSelectedCodes(['BATAK'])
    await flushPromises()
    expect(measurementRequests()).toHaveLength(0)

    period.setCustomRange({ start: new Date(2026, 11, 3), end: new Date(2026, 11, 2) })
    await flushPromises()
    expect(measurementRequests()).toHaveLength(0)

    period.setCustomRange({ start: new Date(2026, 11, 3), end: new Date(2026, 11, 8) })
    await flushPromises()
    expect(measurementRequests()[0]?.query).toEqual({
      dam: 'BATAK',
      from: '2026-12-03',
      to: '2026-12-08',
    })

    period.setCustomRange({ start: new Date(2026, 11, 10) })
    await flushPromises()
    expect(measurementRequests()).toHaveLength(1)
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
    dams.setSelectedCodes(['ISKAR'])
    await nextTick()

    dams.setSelectedCodes(['BATAK'])
    period.setPeriod('yesterday')
    await flushPromises()

    const requests = measurementRequests()
    expect(requests).toHaveLength(2)
    expect(requests[0]?.signal?.aborted).toBe(true)
    expect(requests[1]?.query).toEqual({ dam: 'BATAK', from: '2026-12-14', to: '2026-12-14' })
    oldResponse.resolve(Response.json([{ ISKAR: measurement }]))
    await flushPromises()
    expect(dams.measurements.value).toEqual({ BATAK: measurement })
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
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 503 }))
    dams.setSelectedCodes(['BATAK'])
    await flushPromises()

    expect(dams.selectedCodes.value).toEqual(['BATAK'])
    expect(dams.measurements.value).toEqual({})
    expect(measurementRequests()).toHaveLength(1)
    expect(showError).not.toHaveBeenCalled()
  })
})
