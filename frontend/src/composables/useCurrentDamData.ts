import { readonly, ref, shallowRef, watch } from 'vue'
import type { Ref } from 'vue'

import { getDamData } from '@/services/dams'
import type { DamMeasurement } from '@/services/dams'

import { getSofiaToday } from './periodDates'

export function useCurrentDamData(selectedCodes: Readonly<Ref<readonly string[]>>) {
  const requestedDate = ref<string>()
  const measurements = shallowRef<Partial<Record<string, DamMeasurement>>>({})
  const loading = ref(false)

  watch(selectedCodes, async (codes, _, onCleanup) => {
    measurements.value = {}
    requestedDate.value = undefined
    loading.value = false
    if (!codes.length) return

    const today = getSofiaToday()
    const request = new AbortController()
    onCleanup(() => request.abort())

    requestedDate.value = today
    loading.value = true

    try {
      const data = await getDamData(codes, { from: today, to: today }, request.signal)

      if (!request.signal.aborted) {
        measurements.value = Object.fromEntries(
          codes.filter((code) => Object.hasOwn(data, code)).map((code) => [code, data[code]]),
        )
      }
    } catch {

    } finally {
      if (!request.signal.aborted) loading.value = false
    }
  })

  return {
    requestedDate: readonly(requestedDate),
    measurements: readonly(measurements),
    loading: readonly(loading),
  }
}
