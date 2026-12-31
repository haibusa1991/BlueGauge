import { computed, onMounted, onScopeDispose, readonly, ref, watch } from 'vue'

import { getDamCodes, getHistoricalDamData, getLatestDamData } from '@/services/dams'

import { preferenceStorageKeys } from './useCookieConsent'
import type { PreferenceStorage } from './useCookieConsent'
import { useDamReadings } from './useDamReadings'
import type { createPeriodSelection } from './usePeriodSelection'

const storageKey = preferenceStorageKeys.damCodes
const maxSelectedDams = 4

type CatalogueStatus = 'loading' | 'ready' | 'empty' | 'error'

function restoreDamCodes(storage: PreferenceStorage, catalogue: string[]) {
  try {
    const stored: unknown = JSON.parse(storage.getItem(storageKey) ?? 'null')

    if (Array.isArray(stored)) {
      if (stored.length === 0) return []

      const available = stored.filter(
        (code): code is string => typeof code === 'string' && catalogue.includes(code),
      )

      if (available.length) return [...new Set(available)].slice(0, maxSelectedDams)
    }
  } catch {
    // Unreadable storage and malformed JSON use the same fallback as missing data.
  }
}

export function createDamSelection(
  period: ReturnType<typeof createPeriodSelection>,
  storage: PreferenceStorage,
  showCatalogueError: () => void,
) {
  const catalogue = ref<string[]>([])
  const selectedCodes = ref<string[]>([])
  const catalogueStatus = ref<CatalogueStatus>('loading')
  const catalogueRequest = new AbortController()

  const fromDate = computed(() => period.dates.value?.from)
  const toDate = computed(() => period.dates.value?.to)
  const loadHistory = computed(() => {
    const from = fromDate.value
    const to = toDate.value
    if (!from || !to) return

    return (codes: readonly string[], signal: AbortSignal) =>
      getHistoricalDamData(codes, { from, to }, signal)
  })
  const currentData = useDamReadings(selectedCodes, () => getLatestDamData)
  const historyData = useDamReadings(selectedCodes, loadHistory)

  onMounted(async () => {
    try {
      const codes = [...new Set(await getDamCodes(catalogueRequest.signal))]
      if (catalogueRequest.signal.aborted) return

      catalogue.value = codes

      if (!codes.length) {
        catalogueStatus.value = 'empty'
        return
      }

      const saved = restoreDamCodes(storage, codes)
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

  function removeSelectedCode(code: string) {
    setSelectedCodes(selectedCodes.value.filter((selectedCode) => selectedCode !== code))
  }

  watch(
    [selectedCodes, period.id, fromDate, toDate],
    ([codes, , from, to], [previousCodes]) => {
      if (catalogueStatus.value !== 'ready') return

      try {
        if (codes !== previousCodes) {
          storage.setItem(storageKey, JSON.stringify(codes))
        }
        if (from && to) period.persist()
      } catch {
        // The selections stay active for the session when storage is unavailable.
      }
    },
  )

  onScopeDispose(() => catalogueRequest.abort())

  return {
    catalogue: readonly(catalogue),
    selectedCodes: readonly(selectedCodes),
    catalogueStatus: readonly(catalogueStatus),
    historicalLevels: historyData.readings,
    historyLoading: historyData.loading,
    historyLoadingCodes: historyData.loadingCodes,
    currentMeasurements: currentData.readings,
    currentLoading: currentData.loading,
    currentLoadingCodes: currentData.loadingCodes,
    maxSelectedDams,
    setSelectedCodes,
    removeSelectedCode,
  }
}
