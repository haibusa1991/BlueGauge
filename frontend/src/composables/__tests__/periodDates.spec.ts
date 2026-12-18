import { afterEach, describe, expect, it, vi } from 'vitest'

import { formatPickerDate, getSofiaToday, parsePickerDate, resolvePreset } from '../periodDates'

afterEach(() => {
  vi.useRealTimers()
})

describe('period date boundaries', () => {
  it('uses the Sofia calendar day before and after midnight', () => {
    vi.setSystemTime(new Date('2026-12-14T21:59:59Z'))
    expect(getSofiaToday()).toBe('2026-12-14')

    vi.setSystemTime(new Date('2026-12-14T22:00:00Z'))
    expect(getSofiaToday()).toBe('2026-12-15')
  })

  it.each([
    ['yesterday', '2024-02-28', '2024-02-28'],
    ['lastWeek', '2024-02-22', '2024-02-28'],
    ['lastMonth', '2024-01-01', '2024-01-31'],
    ['lastYear', '2023-01-01', '2023-12-31'],
    ['twoYearsBack', '2022-02-28', '2024-02-29'],
    ['threeYearsBack', '2021-02-28', '2024-02-29'],
    ['fiveYearsBack', '2019-02-28', '2024-02-29'],
  ] as const)('resolves %s on a leap day', (id, from, to) => {
    expect(resolvePreset(id, '2024-02-29')).toEqual({ from, to })
  })

  it('handles calendar boundaries without counting daylight-saving hours', () => {
    expect(resolvePreset('yesterday', '2026-01-01')).toEqual({
      from: '2025-12-31',
      to: '2025-12-31',
    })
    expect(resolvePreset('lastMonth', '2026-01-01')).toEqual({
      from: '2025-12-01',
      to: '2025-12-31',
    })
    expect(resolvePreset('lastWeek', '2026-04-02')).toEqual({
      from: '2026-03-26',
      to: '2026-04-01',
    })
  })

  it('preserves the calendar date of a custom picker value', () => {
    const selected = new Date(2026, 11, 15, 23, 45)
    expect(formatPickerDate(selected)).toBe('2026-12-15')
    expect(parsePickerDate('2026-12-15', '2026-12-15')).toEqual(new Date(2026, 11, 15))
  })

  it.each(['2026-02-29', '2026-12-16', '12/15/2026'])(
    'rejects unusable stored date %s',
    (value) => {
      expect(parsePickerDate(value, '2026-12-15')).toBeUndefined()
    },
  )
})
