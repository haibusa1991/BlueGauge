import { describe, expect, it } from 'vitest'
import { ref } from 'vue'

import type { Locale } from '@/i18n/languages'
import { useDamPresentation } from '../useDamPresentation'

const first = 'var(--onyx-color-base-quantitatives-100)'
const second = 'var(--onyx-color-base-quantitatives-200)'
const third = 'var(--onyx-color-base-quantitatives-300)'
const fourth = 'var(--onyx-color-base-quantitatives-400)'

function setup() {
  const catalogue = ref(['A', 'B', 'C', 'D', 'E', 'F'])
  const selectedCodes = ref<string[]>([])
  const locale = ref<Locale>('en')
  const { colours } = useDamPresentation(catalogue, selectedCodes, locale, 4)

  return { selectedCodes, colours }
}

describe('useDamPresentation', () => {
  it('reuses token 200 without shifting the other three colours', () => {
    const { selectedCodes, colours } = setup()

    selectedCodes.value = ['F', 'B', 'D', 'A']
    expect(colours.value).toEqual({ F: first, B: second, D: third, A: fourth })

    selectedCodes.value = ['F', 'D', 'A']
    expect(colours.value).toEqual({ F: first, D: third, A: fourth })

    selectedCodes.value = ['F', 'D', 'A', 'C']
    expect(colours.value).toEqual({ F: first, D: third, A: fourth, C: second })
  })

  it('reserves retained colours before assigning the lowest free tokens to new dams', () => {
    const { selectedCodes, colours } = setup()

    selectedCodes.value = ['A', 'B', 'C', 'D']
    expect(colours.value).toEqual({ A: first, B: second, C: third, D: fourth })

    selectedCodes.value = ['E', 'D', 'F', 'A']
    expect(colours.value).toEqual({ E: second, D: fourth, F: third, A: first })

    selectedCodes.value = []
    expect(colours.value).toEqual({})

    selectedCodes.value = ['D']
    expect(colours.value).toEqual({ D: first })
  })
})
