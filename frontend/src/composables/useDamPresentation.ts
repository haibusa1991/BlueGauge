import { computed } from 'vue'
import type { Ref } from 'vue'

import bg from '@/i18n/dams/bg.json'
import de from '@/i18n/dams/de.json'
import en from '@/i18n/dams/en.json'
import es from '@/i18n/dams/es.json'
import it from '@/i18n/dams/it.json'
import type { Locale } from '@/i18n/languages'

const names: Record<Locale, Record<string, string>> = { bg, de, en, es, it }

export function useDamPresentation(
  catalogue: Readonly<Ref<readonly string[]>>,
  selectedCodes: Readonly<Ref<readonly string[]>>,
  locale: Readonly<Ref<Locale>>,
  maxSelectedDams: number,
) {
  const sortedCodes = computed(() => [...catalogue.value].sort())
  const colours = computed(() =>
    Object.fromEntries(
      selectedCodes.value.map((code) => {
        const rank = sortedCodes.value.indexOf(code) + 1
        return [code, `var(--onyx-color-base-quantitatives-${rank * 100})`]
      }),
    ),
  )

  const options = computed(() => {
    const selected = new Set(selectedCodes.value)

    return catalogue.value.map((code) => ({
      value: code,
      label: names[locale.value][code] ?? code,
      disabled: selected.has(code) ? selected.size === 1 : selected.size === maxSelectedDams,
    }))
  })

  return { colours, options }
}
