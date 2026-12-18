import type { DateRange } from 'sit-onyx'
import { computed, inject, readonly, ref, shallowRef } from 'vue'
import type { InjectionKey } from 'vue'

import {
  formatPickerDate,
  getSofiaToday,
  parsePickerDate,
  periodIds,
  resolvePreset,
} from './periodDates'
import type { PeriodId } from './periodDates'
import type { DamDateRange } from '@/services/dams'

const storageKey = 'bluegauge.historicalPeriod'
const defaultPeriod = 'yesterday'

function isPeriodId(value: unknown): value is PeriodId {
  return periodIds.some((id) => id === value)
}

function resolveCustomDates(start: Date | undefined, end: Date | undefined, today: string) {
  if (!start || !end || !Number.isFinite(start.getTime()) || !Number.isFinite(end.getTime())) {
    return
  }

  const from = formatPickerDate(start)
  const to = formatPickerDate(end)
  if (from <= to && to <= today) return { from, to }
}

function readStoredPeriod(today: string) {
  try {
    const saved: unknown = JSON.parse(window.localStorage.getItem(storageKey) ?? 'null')
    if (!saved || typeof saved !== 'object' || !('id' in saved)) return

    const id = saved.id === 'today' ? defaultPeriod : saved.id
    if (!isPeriodId(id)) return

    const day = 'customDay' in saved ? parsePickerDate(saved.customDay, today) : undefined
    const range = 'customPeriod' in saved ? saved.customPeriod : undefined
    let customRange: DateRange | undefined

    if (range && typeof range === 'object' && 'from' in range && 'to' in range) {
      const start = parsePickerDate(range.from, today)
      const end = parsePickerDate(range.to, today)
      if (start && end && start <= end) customRange = { start, end }
    }

    if (id === 'customDay' && !day) return
    if (id === 'customPeriod' && !customRange) return

    return { id, day, range: customRange }
  } catch {
    // Missing and unreadable selections use the same fallback.
  }
}

export function createPeriodSelection() {
  const id = ref<PeriodId>(defaultPeriod)
  const today = ref(getSofiaToday())
  const customDay = shallowRef<Date>()
  const customRange = shallowRef<DateRange>()
  let lastCompleteDay: string | undefined
  let lastCompleteRange: DamDateRange | undefined

  const pickerMax = computed(() => new Date(`${today.value}T00:00:00`))
  const dates = computed(() => {
    if (id.value === 'customDay') {
      return resolveCustomDates(customDay.value, customDay.value, today.value)
    }

    if (id.value === 'customPeriod') {
      return resolveCustomDates(customRange.value?.start, customRange.value?.end, today.value)
    }

    return resolvePreset(id.value, today.value)
  })

  function refreshToday() {
    today.value = getSofiaToday()
  }

  function restore() {
    refreshToday()
    const saved = readStoredPeriod(today.value)
    if (!saved) return false

    id.value = saved.id
    setCustomDay(saved.day)
    setCustomRange(saved.range)
    return true
  }

  function setPeriod(value: PeriodId | null | undefined) {
    if (!isPeriodId(value) || value === id.value) return

    refreshToday()
    id.value = value
  }

  function setCustomDay(value: Date | undefined) {
    refreshToday()
    customDay.value = value

    const completeDay = resolveCustomDates(value, value, today.value)
    if (completeDay) lastCompleteDay = completeDay.from
  }

  function setCustomRange(value: DateRange | undefined) {
    refreshToday()
    customRange.value = value

    const completeRange = resolveCustomDates(value?.start, value?.end, today.value)
    if (completeRange) lastCompleteRange = completeRange
  }

  function persist() {
    window.localStorage.setItem(
      storageKey,
      JSON.stringify({
        id: id.value,
        customDay: lastCompleteDay,
        customPeriod: lastCompleteRange,
      }),
    )
  }

  return {
    id: readonly(id),
    customDay: readonly(customDay),
    customRange: readonly(customRange),
    pickerMax,
    dates,
    refreshToday,
    restore,
    persist,
    setPeriod,
    setCustomDay,
    setCustomRange,
  }
}

export const periodSelectionKey: InjectionKey<ReturnType<typeof createPeriodSelection>> = Symbol(
  'BlueGauge period selection',
)

export function usePeriodSelection() {
  const selection = inject(periodSelectionKey)

  if (!selection) {
    throw new Error('BlueGauge period selection has not been provided.')
  }

  return selection
}
