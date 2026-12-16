import {
  iconArrowSmallDownRight,
  iconArrowSmallRight,
  iconArrowSmallUpRight,
} from '@sit-onyx/icons'
import { enableAutoUnmount, mount } from '@vue/test-utils'
import { OnyxIcon } from 'sit-onyx'
import { afterEach, describe, expect, it } from 'vitest'

import CurrentDamCard from '../CurrentDamCard.vue'

const props = {
  name: 'Iskar',
  observationDate: '15 December 2026',
  locale: 'en',
  loading: false,
} as const
const measurement = { levelPercentage: 78.45, inflow: 12.35, outflow: 0, trend: null }

enableAutoUnmount(afterEach)

function displayedValues(card: ReturnType<typeof mount<typeof CurrentDamCard>>) {
  return Object.fromEntries(
    card.findAll('dl > div').map((field) => [field.get('dt').text(), field.get('dd').text()]),
  )
}

describe('CurrentDamCard', () => {
  it('formats the supplied measurements and retains numeric zeroes when changing locale', async () => {
    const card = mount(CurrentDamCard, { props: { ...props, measurement } })

    expect(displayedValues(card)).toEqual({
      'Observation date': '15 December 2026',
      Filling: '78.45%',
      'Daily filling change': 'Unavailable',
      'Average daily inflow': '12.35 m³/s',
      'Average daily outflow': '0.00 m³/s',
      Trend: 'Unavailable',
    })

    await card.setProps({ locale: 'bg', name: 'Искър', observationDate: '15 декември 2026 г.' })
    expect(card.get('h2').text()).toBe('Искър')
    expect(displayedValues(card)).toEqual({
      'Дата на наблюдение': '15 декември 2026 г.',
      Запълненост: '78,45%',
      'Дневна промяна в запълнеността': 'Няма данни',
      'Среднодневен приток': '12,35 м³/с',
      'Среднодневен отток': '0,00 м³/с',
      Тенденция: 'Няма данни',
    })

    await card.setProps({ measurement: { ...measurement, levelPercentage: 0 } })
    expect(displayedValues(card).Запълненост).toBe('0,00%')
  })

  it.each([
    ['INCREASING', 'Increasing', iconArrowSmallUpRight],
    ['DECREASING', 'Decreasing', iconArrowSmallDownRight],
    ['UNCHANGED', 'No change', iconArrowSmallRight],
  ])('pairs %s with its label and decorative icon', (trend, label, icon) => {
    const card = mount(CurrentDamCard, {
      props: { ...props, measurement: { ...measurement, trend } },
    })

    expect(displayedValues(card).Trend).toBe(label)
    const trendIcon = card.getComponent(OnyxIcon)
    expect(trendIcon.props('icon')).toBe(icon)
    expect(trendIcon.attributes('aria-hidden')).toBe('true')
  })

  it.each([null, 'UNKNOWN', 'constructor'])('shows no icon for the trend %s', (trend) => {
    const card = mount(CurrentDamCard, {
      props: { ...props, measurement: { ...measurement, trend } },
    })

    expect(displayedValues(card).Trend).toBe('Unavailable')
    expect(card.findComponent(OnyxIcon).exists()).toBe(false)
  })

  it('keeps the name visible while loading and shows unavailable measurements after a failed request', async () => {
    const card = mount(CurrentDamCard, { props: { ...props, loading: true } })

    expect(card.attributes('aria-busy')).toBe('true')
    expect(card.get('h2').text()).toBe('Iskar')
    expect(card.find('dl').exists()).toBe(false)

    await card.setProps({ loading: false })
    expect(card.attributes('aria-busy')).toBe('false')
    expect(displayedValues(card)).toEqual({
      'Observation date': '15 December 2026',
      Filling: 'Unavailable',
      'Daily filling change': 'Unavailable',
      'Average daily inflow': 'Unavailable',
      'Average daily outflow': 'Unavailable',
      Trend: 'Unavailable',
    })
    expect(card.findComponent(OnyxIcon).exists()).toBe(false)
  })
})
