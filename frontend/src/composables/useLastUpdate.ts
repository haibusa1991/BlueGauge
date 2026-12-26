import { computed, onMounted, onScopeDispose, ref } from 'vue'

import type { Locale } from '@/i18n/languages'
import { getLastUpdate } from '@/services/dams'

import { formatLongDate } from './periodDates'

export function useLastUpdate(locale: () => Locale) {
  const lastUpdate = ref<string>()
  const request = new AbortController()

  onMounted(async () => {
    const date = await getLastUpdate(request.signal).catch(() => undefined)
    if (!request.signal.aborted) lastUpdate.value = date
  })

  onScopeDispose(() => request.abort())

  return computed(() => {
    if (!lastUpdate.value) return

    return {
      date: lastUpdate.value,
      label: formatLongDate(lastUpdate.value, locale()),
    }
  })
}
