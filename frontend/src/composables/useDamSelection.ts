import { computed, inject, onMounted, onScopeDispose, readonly, ref, shallowRef, watch } from 'vue'
import type { InjectionKey } from 'vue'

import { getDamCodes, getDamData } from '@/services/dams'
import type { DamDataResponse } from '@/services/dams'

import { useCurrentDamData } from './useCurrentDamData'
import type { createPeriodSelection } from './usePeriodSelection'

const storageKey = 'bluegauge.damCodes'
const maxSelectedDams = 4

type CatalogueStatus = 'loading' | 'ready' | 'empty' | 'error'

function restoreDamCodes(catalogue: string[]) {
  try {
    const stored: unknown = JSON.parse(window.localStorage.getItem(storageKey) ?? 'null')

    if (Array.isArray(stored)) {
      if (stored.length === 0) return []

      const available = stored
        .filter((code): code is string => typeof code === 'string')
        .map((code) => legacyDamCodes.get(code) ?? code)
        .filter((code) => catalogue.includes(code))

      if (available.length) return [...new Set(available)].slice(0, maxSelectedDams)
    }
  } catch {
    // Unreadable storage and malformed JSON use the same fallback as missing data.
  }
}

export function createDamSelection(
  period: ReturnType<typeof createPeriodSelection>,
  showCatalogueError: () => void,
) {
  const catalogue = ref<string[]>([])
  const selectedCodes = ref<string[]>([])
  const catalogueStatus = ref<CatalogueStatus>('loading')
  const historicalMeasurements = shallowRef<DamDataResponse>({})
  const historicalLoading = ref(false)
  const catalogueRequest = new AbortController()
  const currentData = useCurrentDamData(selectedCodes)
  const historicalRangeMatchesCurrent = computed(() => {
    const date = currentData.requestedDate.value
    const range = period.dates.value

    return date !== undefined && range?.from === date && range.to === date
  })
  const measurements = computed(() =>
    historicalRangeMatchesCurrent.value
      ? currentData.measurements.value
      : historicalMeasurements.value,
  )
  const historyLoading = computed(() =>
    historicalRangeMatchesCurrent.value ? currentData.loading.value : historicalLoading.value,
  )

  onMounted(async () => {
    try {
      const codes = [...new Set(await getDamCodes(catalogueRequest.signal))]
      if (catalogueRequest.signal.aborted) return

      catalogue.value = codes

      if (!codes.length) {
        catalogueStatus.value = 'empty'
        return
      }

      const saved = restoreDamCodes(codes)
      const restored = saved !== undefined && period.restore()
      if (!restored) period.refreshToday()

      selectedCodes.value = restored ? saved : []
      catalogueStatus.value = 'ready'
    } catch {
      if (catalogueRequest.signal.aborted) return

      catalogue.value = []
      catalogueStatus.value = 'error'
      showCatalogueError()
    }
  })

  function setSelectedCodes(value: string[] | null | undefined) {
    const codes = value ?? []
    if (catalogueStatus.value !== 'ready' || codes.length > maxSelectedDams) {
      return
    }

    if (
      new Set(codes).size !== codes.length ||
      codes.some((code) => !catalogue.value.includes(code))
    ) {
      return
    }

    const previous = selectedCodes.value
    if (
      codes.length === previous.length &&
      codes.every((code, index) => code === previous[index])
    ) {
      return
    }

    selectedCodes.value = [...codes]
    period.refreshToday()
  }

  watch(
    [selectedCodes, period.id, () => period.dates.value?.from, () => period.dates.value?.to],
    async ([codes, , from, to], [previousCodes], onCleanup) => {
      if (catalogueStatus.value !== 'ready') return

      historicalMeasurements.value = {}
      historicalLoading.value = false

      try {
        if (codes !== previousCodes) {
          window.localStorage.setItem(storageKey, JSON.stringify(codes))
        }
        if (from && to) period.persist()
      } catch {
        // The selections stay active for the session when storage is unavailable.
      }

      // Today's request belongs to the cards so period changes cannot abort it.
      if (!codes.length || !from || !to || historicalRangeMatchesCurrent.value) return

      const request = new AbortController()
      onCleanup(() => request.abort())
      historicalLoading.value = true

      try {
        const data = await getDamData(codes, { from, to }, request.signal)

        if (!request.signal.aborted) historicalMeasurements.value = data
      } catch {
        // Measurements stay empty until the next successful request.
      } finally {
        if (!request.signal.aborted) historicalLoading.value = false
      }
    },
    // Let the current cards establish their request date first when both selections change.
    { flush: 'post' },
  )

  onScopeDispose(() => catalogueRequest.abort())

  return {
    catalogue: readonly(catalogue),
    selectedCodes: readonly(selectedCodes),
    catalogueStatus: readonly(catalogueStatus),
    measurements: readonly(measurements),
    historyLoading,
    currentDate: currentData.requestedDate,
    currentMeasurements: currentData.measurements,
    currentLoading: currentData.loading,
    maxSelectedDams,
    setSelectedCodes,
  }
}

export const damSelectionKey: InjectionKey<ReturnType<typeof createDamSelection>> =
  Symbol('BlueGauge dam selection')

export function useDamSelection() {
  const selection = inject(damSelectionKey)

  if (!selection) {
    throw new Error('BlueGauge dam selection has not been provided.')
  }

  return selection
}
