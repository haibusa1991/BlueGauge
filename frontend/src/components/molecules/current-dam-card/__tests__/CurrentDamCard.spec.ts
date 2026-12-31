import {
  iconArrowSmallDownRight,
  iconArrowSmallRight,
  iconArrowSmallUpRight,
  iconLocationPin,
  iconTriangleWarning,
  iconX,
} from '@sit-onyx/icons'
import { enableAutoUnmount, mount } from '@vue/test-utils'
import { OnyxIcon, OnyxIconButton } from 'sit-onyx'
import { afterEach, describe, expect, it } from 'vitest'

import type { LatestDamData } from '@/services/dams'

import CurrentDamCard, { type CurrentDamCardData } from '../CurrentDamCard.vue'

const data: CurrentDamCardData = {
  name: 'Iskar',
  locale: 'en',
  loading: false,
}

const measurement: LatestDamData = {
  currentLevel: 78.45,
  currentInflow: 12350,
  currentOutflow: 0,
  currentTrend: null,
  currentVolume: 7_845_123,
  deadVolume: 0,
  totalVolume: 10_000_000,
}

enableAutoUnmount(afterEach)

function displayedValues(card: ReturnType<typeof mount<typeof CurrentDamCard>>) {
  return Object.fromEntries(
    card.findAll('dl > div').map((field) => [field.get('dt').text(), field.get('dd').text()]),
  )
}

describe('CurrentDamCard', () => {
  it.each([
    ['en', 'Iskar', 'Remove Iskar from selection'],
    ['bg', 'Искър', 'Премахни „Искър“ от избора'],
  ] as const)('emits removal from an icon button with a hint in %s', async (locale, name, label) => {
    const card = mount(CurrentDamCard, { props: { data: { ...data, locale, name } } })

    const button = card.get('button')
    expect(card.getComponent(OnyxIconButton).props('icon')).toBe(iconX)
    expect(button.attributes('title')).toBe(label)
    expect(button.attributes('aria-label')).toBe(label)

    await button.trigger('click')
    expect(card.emitted('remove')).toEqual([[]])
  })

  it.each([
    ['en', '42.469216,23.574256', 'Show on map'],
    ['bg', '41.977427,24.192067', 'Виж на картата'],
  ] as const)('renders an icon-only map link with a tooltip in %s', (locale, location, label) => {
    const card = mount(CurrentDamCard, {
      props: { data: { ...data, locale, measurement: { ...measurement, location } } },
    })

    const link = card.get('a')
    expect(link.attributes('href')).toBe(
      `https://www.google.com/maps/place/${location}/@${location},12z`,
    )
    expect(link.attributes('target')).toBe('_blank')
    expect(link.attributes('title')).toBe(label)
    expect(link.attributes('aria-label')).toBe(label)
    expect(link.text()).not.toContain(label)
    expect(card.getComponent(OnyxIcon).props('icon')).toBe(iconLocationPin)
  })

  it('hides the map link when the API returns a null location', () => {
    const card = mount(CurrentDamCard, {
      props: { data: { ...data, measurement: { ...measurement, location: null } } },
    })

    expect(card.find('a').exists()).toBe(false)
  })

  it('formats the supplied measurements and retains numeric zeroes when changing locale', async () => {
    const card = mount(CurrentDamCard, { props: { data: { ...data, measurement } } })

    expect(displayedValues(card)).toEqual({
      Filling: '78.45%',
      'Average daily inflow': '12.35 m³/s',
      'Average daily outflow': '0.00 m³/s',
      Trend: 'Unavailable',
      'Total volume': '10 mil. m³',
      'Current volume': '7.845123 mil. m³',
      'Dead volume': '0 mil. m³',
    })
    const volumeLabels = card.findAll('.volume-values dt').map((label) => label.text())
    expect(volumeLabels).toEqual([
      'Total volume',
      'Current volume',
      'Dead volume',
    ])

    const bulgarianData: CurrentDamCardData = {
      ...data,
      locale: 'bg',
      name: 'Искър',
      measurement,
    }
    await card.setProps({ data: bulgarianData })
    expect(card.get('h2').text()).toBe('Искър')
    expect(displayedValues(card)).toEqual({
      Запълненост: '78,45%',
      'Среднодневен приток': '12,35 м³/с',
      'Среднодневен отток': '0,00 м³/с',
      Тенденция: 'Няма данни',
      'Общ обем': '10 млн. м³',
      'Текущ обем': '7,845123 млн. м³',
      'Мъртъв обем': '0 млн. м³',
    })

    await card.setProps({
      data: { ...bulgarianData, measurement: { ...measurement, currentLevel: 0 } },
    })
    expect(displayedValues(card).Запълненост).toBe('0,00%')
  })

  it.each([
    ['UP', 'Increasing', iconArrowSmallUpRight],
    ['DOWN', 'Decreasing', iconArrowSmallDownRight],
    ['SIDE', 'No change', iconArrowSmallRight],
    ['OVERFLOW', 'Overflow', iconTriangleWarning],
  ] as const)('pairs %s with its label and decorative icon', (trend, label, icon) => {
    const card = mount(CurrentDamCard, {
      props: { data: { ...data, measurement: { ...measurement, currentTrend: trend } } },
    })

    expect(displayedValues(card).Trend).toBe(label)
    const trendIcon = card
      .findAllComponents(OnyxIcon)
      .find((component) => component.props('icon') === icon)
    expect(trendIcon?.attributes('aria-hidden')).toBe('true')
  })

  it.each([null, 'UNKNOWN', 'constructor'])('shows no icon for the trend %s', (trend) => {
    const reading = { ...measurement, currentTrend: trend as LatestDamData['currentTrend'] }
    const card = mount(CurrentDamCard, {
      props: { data: { ...data, measurement: reading } },
    })

    expect(displayedValues(card).Trend).toBe('Unavailable')
    expect(card.find('.trend svg').exists()).toBe(false)
  })

  it('keeps the name visible while loading and shows unavailable measurements after a failed request', async () => {
    const card = mount(CurrentDamCard, { props: { data: { ...data, loading: true } } })

    expect(card.attributes('aria-busy')).toBe('true')
    expect(card.get('h2').text()).toBe('Iskar')
    expect(card.find('dl').exists()).toBe(false)

    await card.setProps({ data })
    expect(card.attributes('aria-busy')).toBe('false')
    expect(displayedValues(card)).toEqual({
      Filling: 'Unavailable',
      'Average daily inflow': 'Unavailable',
      'Average daily outflow': 'Unavailable',
      Trend: 'Unavailable',
      'Total volume': 'Unavailable',
      'Current volume': 'Unavailable',
      'Dead volume': 'Unavailable',
    })
    expect(card.find('.trend svg').exists()).toBe(false)
  })
})
