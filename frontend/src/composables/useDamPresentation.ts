import { computed } from 'vue'
import type { Ref } from 'vue'

import bg from '@/i18n/dams/bg.json'
import en from '@/i18n/dams/en.json'
import type { Locale } from '@/i18n/languages'

const names: Record<Locale, Record<string, string>> = { bg, en }

export function useDamPresentation(
  catalogue: Readonly<Ref<readonly string[]>>,
  selectedCodes: Readonly<Ref<readonly string[]>>,
  locale: Readonly<Ref<Locale>>,
  maxSelectedDams: number,
) {
  const palette = Array.from(
    { length: maxSelectedDams },
    (_, index) => `var(--onyx-color-base-quantitatives-${(index + 1) * 100})`,
  )

  const colours = computed<Record<string, string>>((previous = {}) => {
    const codes = selectedCodes.value
    const assigned = new Map(Object.entries(previous).filter(([code]) => codes.includes(code)))
    const used = new Set(assigned.values())
    const available = palette.filter((colour) => !used.has(colour))

    for (const code of codes) {
      if (assigned.has(code)) continue

      const colour = available.shift()
      if (colour) assigned.set(code, colour)
    }

    return Object.fromEntries(assigned)
  })

  const options = computed(() => {
    const selected = new Set(selectedCodes.value)
    const language = locale.value

    return catalogue.value
      .map((code) => ({
        value: code,
        label: names[language][code] ?? code,
        disabled: !selected.has(code) && selected.size >= maxSelectedDams,
      }))
      .sort((first, second) => first.label.localeCompare(second.label, language))
  })

  return { colours, options }
}
