import { getCSSVariableValue } from '@sit-onyx/chartjs-plugin'
import type { ChartOptions } from 'chart.js'
import { computed, shallowRef, watch } from 'vue'

import type { Locale } from '@/i18n/languages'
import type { DamDateRange, HistoricalDamLevels } from '@/services/dams'

import { usePreferences } from './usePreferences'

interface HistoricalDam {
  code: string
  name: string
  colour?: string
  loading?: boolean
  historicalLevels?: HistoricalDamLevels
}

export interface HistoricalDamPresentation {
  range: Readonly<DamDateRange>
  dams: readonly HistoricalDam[]
  locale: Locale
}

interface ChartLabels {
  dateAxis: string
  levelAxis: string
  unavailable: string
}

const neutralColour = '--onyx-color-text-icons-neutral-medium'

function isReading(value: unknown): value is number {
  return typeof value === 'number' && Number.isFinite(value)
}

function calendarDate(isoDate: string) {
  return new Date(`${isoDate}T00:00:00Z`)
}

export function useHistoricalDamPresentation(
  selection: HistoricalDamPresentation,
  getLabels: () => ChartLabels,
) {
  const { theme } = usePreferences()
  const singleDay = computed(() => selection.range.from === selection.range.to)
  const dateFormat = computed(
    () =>
      new Intl.DateTimeFormat(selection.locale === 'en' ? 'en-GB' : 'bg', {
        day: 'numeric',
        month: 'long',
        year: 'numeric',
        timeZone: 'UTC',
      }),
  )
  const dateTickFormat = computed(
    () =>
      new Intl.DateTimeFormat(selection.locale === 'en' ? 'en-GB' : 'bg', {
        dateStyle: 'short',
        timeZone: 'UTC',
      }),
  )
  const levelFormat = computed(
    () =>
      new Intl.NumberFormat(selection.locale, {
        style: 'unit',
        unit: 'percent',
        minimumFractionDigits: 2,
        maximumFractionDigits: 2,
      }),
  )

  const periodLabel = computed(() => {
    const from = calendarDate(selection.range.from)
    if (singleDay.value) return dateFormat.value.format(from)
    return dateFormat.value.formatRange(from, calendarDate(selection.range.to))
  })

  const dayReadings = computed(() =>
    selection.dams.map((dam) => {
      const level = dam.historicalLevels?.[selection.range.from]
      return {
        code: dam.code,
        name: dam.name,
        colour: dam.colour,
        loading: dam.loading,
        value: isReading(level) ? levelFormat.value.format(level) : getLabels().unavailable,
      }
    }),
  )

  const plottedDams = computed(() => {
    if (singleDay.value) return []

    return selection.dams.flatMap((dam) => {
      const readings = Object.entries(dam.historicalLevels ?? {}).filter(
        (entry): entry is [string, number] => isReading(entry[1]),
      )
      if (!readings.length) return []

      return [{ ...dam, readings: new Map(readings) }]
    })
  })

  const dates = computed(() => {
    const observationDates = new Set<string>()
    for (const { readings } of plottedDams.value) {
      for (const date of readings.keys()) observationDates.add(date)
    }
    return [...observationDates].sort()
  })

  const canvasColours = shallowRef(new Map<string, string>())
  const axisTitleColour = shallowRef<string>()
  watch(
    [theme, plottedDams],
    ([, dams]) => {
      // Read the Onyx colours after the theme class has been applied to the document.
      const colours = new Map<string, string>()
      for (const dam of dams) {
        const token = dam.colour?.match(/^var\((--[^)]+)\)$/)?.[1] ?? neutralColour
        colours.set(dam.code, getCSSVariableValue(token))
      }
      canvasColours.value = colours
      axisTitleColour.value = dams.length ? getCSSVariableValue(neutralColour) : undefined
    },
    { immediate: true, flush: 'post' },
  )

  const chartData = computed(() => ({
    labels: dates.value,
    datasets: plottedDams.value.map((dam) => {
      const colour = canvasColours.value.get(dam.code)
      return {
        code: dam.code,
        label: dam.name,
        data: dates.value.map((date) => dam.readings.get(date) ?? null),
        borderColor: colour,
        pointBorderColor: colour,
        pointBackgroundColor: colour,
        backgroundColor: colour,
      }
    }),
  }))

  const chartOptions = computed<ChartOptions<'line'>>(() => ({
    locale: selection.locale,
    responsive: true,
    maintainAspectRatio: false,
    animation: false,
    spanGaps: false,
    elements: { line: { borderWidth: 2 }, point: { radius: 2 } },
    interaction: { intersect: false, mode: 'nearest' },
    scales: {
      x: {
        type: 'category',
        title: { display: true, text: getLabels().dateAxis, color: axisTitleColour.value },
        ticks: {
          maxTicksLimit: 8,
          maxRotation: 0,
          callback(value) {
            return dateTickFormat.value.format(calendarDate(this.getLabelForValue(Number(value))))
          },
        },
      },
      y: {
        type: 'linear',
        min: 0,
        max: 100,
        title: { display: true, text: getLabels().levelAxis, color: axisTitleColour.value },
        ticks: {
          callback: (value) => levelFormat.value.format(Number(value)),
        },
      },
    },
    plugins: {
      legend: { display: false },
      tooltip: {
        callbacks: {
          title: ([point]) => (point ? dateFormat.value.format(calendarDate(point.label)) : ''),
          label: (point) => {
            const level = point.parsed.y
            if (!isReading(level)) return ''
            return [point.dataset.label ?? '', levelFormat.value.format(level)]
          },
        },
      },
    },
  }))

  return { singleDay, periodLabel, dayReadings, plottedDams, chartData, chartOptions }
}
