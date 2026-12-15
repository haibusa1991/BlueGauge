import { inject, onMounted, onScopeDispose, readonly, ref, shallowRef, watch } from 'vue'
import type { InjectionKey } from 'vue'

import { getDamCodes, getDamData } from '@/services/dams'
import type { DamMeasurement } from '@/services/dams'

const storageKey = 'bluegauge.damCodes'
const maxSelectedDams = 4
const sofiaDateFormatter = new Intl.DateTimeFormat('en', {
  timeZone: 'Europe/Sofia',
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
})

type CatalogueStatus = 'loading' | 'ready' | 'empty' | 'error'

function getSofiaDate() {
  const parts = sofiaDateFormatter.formatToParts(new Date())
  const date = Object.fromEntries(parts.map(({ type, value }) => [type, value]))

  return `${date.year}-${date.month}-${date.day}`
}

function restoreDamCodes(catalogue: string[]) {
  try {
    const stored: unknown = JSON.parse(window.localStorage.getItem(storageKey) ?? 'null')

    if (Array.isArray(stored)) {
      const available = stored.filter(
        (code): code is string => typeof code === 'string' && catalogue.includes(code),
      )

      return [...new Set(available)].slice(0, maxSelectedDams)
    }
  } catch {
    // Unreadable storage and malformed JSON use the same fallback as missing data.
  }

  return []
}

export function createDamSelection(showCatalogueError: () => void) {
  const catalogue = ref<string[]>([])
  const selectedCodes = ref<string[]>([])
  const catalogueStatus = ref<CatalogueStatus>('loading')
  const measurements = shallowRef<Record<string, DamMeasurement>>({})
  const catalogueRequest = new AbortController()

  onMounted(async () => {
    try {
      const codes = [...new Set(await getDamCodes(catalogueRequest.signal))]
      if (catalogueRequest.signal.aborted) return

      catalogue.value = codes

      const firstDam = codes[0]
      if (!firstDam) {
        catalogueStatus.value = 'empty'
        return
      }

      const saved = restoreDamCodes(codes)
      selectedCodes.value = saved.length ? saved : [firstDam]
      catalogueStatus.value = 'ready'
    } catch {
      if (catalogueRequest.signal.aborted) return

      catalogue.value = []
      catalogueStatus.value = 'error'
      showCatalogueError()
    }
  })

  function setSelectedCodes(codes: string[] | null | undefined) {
    if (catalogueStatus.value !== 'ready' || !codes?.length || codes.length > maxSelectedDams) {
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

    try {
      window.localStorage.setItem(storageKey, JSON.stringify(codes))
    } catch {
      // The selection stays active for the session when storage is unavailable.
    }
  }

  watch(selectedCodes, async (codes, _, onCleanup) => {
    if (catalogueStatus.value !== 'ready') return

    const request = new AbortController()
    onCleanup(() => request.abort())
    measurements.value = {}

    try {
      const today = getSofiaDate()
      const data = await getDamData(codes, { from: today, to: today }, request.signal)

      if (!request.signal.aborted) measurements.value = data
    } catch {
      // Measurements stay empty until the next successful request.
    }
  })

  onScopeDispose(() => catalogueRequest.abort())

  return {
    catalogue: readonly(catalogue),
    selectedCodes: readonly(selectedCodes),
    catalogueStatus: readonly(catalogueStatus),
    measurements: readonly(measurements),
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
