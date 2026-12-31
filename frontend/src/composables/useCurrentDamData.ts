import { readonly, ref, shallowRef, watch } from 'vue'
import type { Ref } from 'vue'

import { getLatestDamData } from '@/services/dams'
import type { LatestDamDataResponse } from '@/services/dams'

export function useCurrentDamData(selectedCodes: Readonly<Ref<readonly string[]>>) {
  const measurements = shallowRef<LatestDamDataResponse>({})
  const loading = ref(false)

  watch(selectedCodes, async (codes, _, onCleanup) => {
    measurements.value = {}
    loading.value = false
    if (!codes.length) return

    const request = new AbortController()
    onCleanup(() => request.abort())

    loading.value = true

    try {
      const data = await getLatestDamData(codes, request.signal)

      if (!request.signal.aborted) {
        measurements.value = Object.fromEntries(
          codes.filter((code) => Object.hasOwn(data, code)).map((code) => [code, data[code]]),
        )
      }
    } catch {
      // Measurements stay empty until the next successful request.
    } finally {
      if (!request.signal.aborted) loading.value = false
    }
  })

  return {
    measurements: readonly(measurements),
    loading: readonly(loading),
  }
}
