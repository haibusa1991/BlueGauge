import { computed, onScopeDispose, shallowRef, watch } from 'vue'
import type { Ref, WatchSource } from 'vue'

type DamReadings<Reading> = Partial<Record<string, Reading>>
type LoadReadings<Reading> = (
  codes: readonly string[],
  signal: AbortSignal,
) => Promise<DamReadings<Reading>>

interface PendingReadings {
  codes: string[]
  controller: AbortController
}

export function useDamReadings<Reading>(
  selectedCodes: Readonly<Ref<readonly string[]>>,
  loader: WatchSource<LoadReadings<Reading> | undefined>,
) {
  // An undefined entry means the request finished without a reading for that dam.
  const settled = shallowRef(new Map<string, Reading | undefined>())
  const pending = shallowRef<PendingReadings[]>([])

  const readings = computed<DamReadings<Reading>>(() =>
    Object.fromEntries([...settled.value].filter(([, reading]) => reading !== undefined)),
  )
  const loadingCodes = computed(() =>
    selectedCodes.value.filter((code) => pending.value.some(({ codes }) => codes.includes(code))),
  )
  const loading = computed(() => loadingCodes.value.length > 0)

  watch([selectedCodes, loader], async ([codes, load], [, previousLoad]) => {
    const sameLoader = load === previousLoad
    settled.value = sameLoader
      ? new Map([...settled.value].filter(([code]) => codes.includes(code)))
      : new Map()
    pending.value = pending.value.filter((batch) => {
      if (sameLoader && batch.codes.some((code) => codes.includes(code))) return true

      batch.controller.abort()
      return false
    })

    if (!load) return

    const missingCodes = codes.filter(
      (code) => !settled.value.has(code) && !loadingCodes.value.includes(code),
    )
    if (!missingCodes.length) return

    const controller = new AbortController()
    const batch = { codes: missingCodes, controller }
    pending.value = [...pending.value, batch]

    let response: DamReadings<Reading> | undefined
    try {
      response = await load(missingCodes, controller.signal)
    } catch {
      // The affected readings are shown as unavailable.
    }
    if (controller.signal.aborted) return

    const updated = new Map(settled.value)
    for (const code of missingCodes) {
      if (!selectedCodes.value.includes(code)) continue

      const reading = response && Object.hasOwn(response, code) ? response[code] : undefined
      updated.set(code, reading)
    }
    settled.value = updated
    pending.value = pending.value.filter((pendingBatch) => pendingBatch !== batch)
  })

  onScopeDispose(() => {
    for (const { controller } of pending.value) controller.abort()
  })

  return { readings, loading, loadingCodes }
}
