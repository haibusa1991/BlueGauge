import { enableAutoUnmount, mount } from '@vue/test-utils'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { Line } from 'vue-chartjs'

import { createPreferences, preferencesKey } from '@/composables/usePreferences'

import HistoricalDamCard from '../HistoricalDamCard.vue'

vi.mock('@sit-onyx/chartjs-plugin', async (importOriginal) => ({
  ...(await importOriginal<typeof import('@sit-onyx/chartjs-plugin')>()),
  getCSSVariableValue: (variable: string) => variable,
}))

vi.mock('vue-chartjs', async () => {
  const { defineComponent, h } = await import('vue')
  return {
    Line: defineComponent({
      props: ['data', 'options'],
      setup: () => () => h('canvas'),
    }),
  }
})

const range = { from: '2026-12-01', to: '2026-12-03' }
const dams = [
  {
    code: 'ISKAR',
    name: 'Iskar',
    colour: 'var(--onyx-color-base-quantitatives-400)',
    historicalLevels: { '2026-12-03': 78.35, '2026-12-01': 78.15 },
  },
  { code: 'BATAK', name: 'Batak', historicalLevels: { '2026-12-02': 0 } },
  { code: 'SRECHENSKA_BARA', name: 'Srechenska Bara', historicalLevels: {} },
  { code: 'HRISTO_SMIRNENSKI', name: 'Hristo Smirnenski' },
] as const

function mountCard() {
  const preferences = createPreferences(localStorage, vi.fn())
  return mount(HistoricalDamCard, {
    props: { range, dams, loading: false, locale: 'en' },
    global: {
      provide: { [preferencesKey as symbol]: preferences },
    },
  })
}

enableAutoUnmount(afterEach)
beforeEach(() => localStorage.clear())

describe('HistoricalDamCard', () => {
  it('aligns unsorted and disjoint dates and keeps zeroes and gaps when translating', async () => {
    const card = mountCard()
    const chart = card.getComponent(Line)

    expect(card.get('h2').text()).toBe('Historical filling levels')
    expect(card.get('.history-period').text()).toMatch(/1\s*–\s*3 December 2026/)
    expect(card.findAll('.history-legend li').map((item) => item.text())).toEqual([
      'Iskar',
      'Batak',
    ])
    expect(chart.props('data')).toMatchObject({
      labels: ['2026-12-01', '2026-12-02', '2026-12-03'],
      datasets: [
        {
          code: 'ISKAR',
          label: 'Iskar',
          data: [78.15, null, 78.35],
          borderColor: '--onyx-color-base-quantitatives-400',
          pointBackgroundColor: '--onyx-color-base-quantitatives-400',
        },
        { code: 'BATAK', label: 'Batak', data: [null, 0, null] },
      ],
    })
    expect(chart.props('options')).toMatchObject({
      spanGaps: false,
      scales: {
        x: { title: { text: 'Observation date' } },
        y: { title: { text: 'Filling level' } },
      },
    })

    await card.setProps({
      locale: 'bg',
      dams: [
        { ...dams[0], name: 'Искър' },
        { ...dams[1], name: 'Батак' },
      ],
    })
    expect(card.get('h2').text()).toBe('Нива за периода')
    expect(card.get('.history-period').text()).toMatch(/декември 2026/)
    expect(chart.props('data').datasets.map(({ label, data }) => ({ label, data }))).toEqual([
      { label: 'Искър', data: [78.15, null, 78.35] },
      { label: 'Батак', data: [null, 0, null] },
    ])
    expect(chart.props('options')).toMatchObject({
      scales: {
        x: { title: { text: 'Дата на измерване' } },
        y: { title: { text: 'Ниво' } },
      },
    })
  })

  it('shows the selected day and one value per dam before restoring the chart for a range', async () => {
    const card = mountCard()
    const day = '2026-12-02'

    await card.setProps({ range: { from: day, to: day } })
    expect(card.findComponent(Line).exists()).toBe(false)
    expect(card.get('.history-period').text()).toBe('2 December 2026')
    expect(
      card.findAll('.history-reading').map((row) => [row.get('dt').text(), row.get('dd').text()]),
    ).toEqual([
      ['Iskar', 'Unavailable'],
      ['Batak', '0.00%'],
      ['Srechenska Bara', 'Unavailable'],
      ['Hristo Smirnenski', 'Unavailable'],
    ])

    await card.setProps({ locale: 'bg' })
    expect(card.get('.history-period').text()).toBe('2 декември 2026 г.')
    expect(card.findAll('dd').map((value) => value.text())).toEqual([
      'Няма данни',
      '0,00%',
      'Няма данни',
      'Няма данни',
    ])

    await card.setProps({ range })
    expect(card.findComponent(Line).exists()).toBe(true)
    expect(card.findAll('.history-reading')).toHaveLength(0)
  })

  it('keeps loaded daily readings visible while another dam is loading', async () => {
    const card = mountCard()
    const day = '2026-12-02'
    const dailyValues = () => card.findAll('.history-reading dd').map((value) => value.text())

    await card.setProps({
      range: { from: day, to: day },
      dams: [dams[1], { ...dams[3], loading: true }],
      loading: true,
    })
    expect(dailyValues()).toEqual(['0.00%', ''])
    expect(card.findAll('.history-reading-skeleton')).toHaveLength(1)

    await card.setProps({
      dams: [dams[1], { ...dams[3], historicalLevels: { [day]: 72.31 } }],
      loading: false,
    })
    expect(dailyValues()).toEqual(['0.00%', '72.31%'])
    expect(card.find('.history-reading-skeleton').exists()).toBe(false)
  })

  it('keeps the period visible while loading and shows the empty state when no history is returned', async () => {
    const card = mountCard()

    await card.setProps({
      loading: true,
      dams: [{ code: 'BATAK', name: 'Batak', historicalLevels: {} }],
    })
    expect(card.attributes('aria-busy')).toBe('true')
    expect(card.get('.history-period').isVisible()).toBe(true)
    expect(card.find('[role="status"]').exists()).toBe(false)

    await card.setProps({ loading: false })
    expect(card.attributes('aria-busy')).toBe('false')
    expect(card.findComponent(Line).exists()).toBe(false)
    expect(card.get('[role="status"]').text()).toBe(
      'No filling measurements available for this period.',
    )
  })
})
