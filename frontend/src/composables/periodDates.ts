import type { Locale } from '@/i18n/languages'
import type { DamDateRange } from '@/services/dams'

export const periodIds = [
  'today',
  'yesterday',
  'lastWeek',
  'lastMonth',
  'lastYear',
  'customDay',
  'customPeriod',
  'twoYearsBack',
  'threeYearsBack',
  'fiveYearsBack',
] as const

export type PeriodId = (typeof periodIds)[number]
type PresetId = Exclude<PeriodId, 'customDay' | 'customPeriod'>

const sofiaDateFormatter = new Intl.DateTimeFormat('en', {
  timeZone: 'Europe/Sofia',
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
})

export function getSofiaToday() {
  const parts = sofiaDateFormatter.formatToParts(new Date())
  const date = Object.fromEntries(parts.map(({ type, value }) => [type, value]))

  return `${date.year}-${date.month}-${date.day}`
}

export function formatLongDate(isoDate: string, locale: Locale) {
  return new Intl.DateTimeFormat(locale === 'en' ? 'en-GB' : locale, {
    day: 'numeric',
    month: 'long',
    year: 'numeric',
    timeZone: 'UTC',
  }).format(new Date(`${isoDate}T00:00:00Z`))
}

export function formatPickerDate(date: Date) {
  const year = String(date.getFullYear()).padStart(4, '0')
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')

  return `${year}-${month}-${day}`
}

export function parsePickerDate(value: unknown, today: string) {
  if (typeof value !== 'string' || !/^\d{4}-\d{2}-\d{2}$/.test(value) || value > today) {
    return
  }

  const date = new Date(`${value}T00:00:00`)
  if (formatPickerDate(date) === value) return date
}

function formatUtcDate(date: Date) {
  return date.toISOString().slice(0, 10)
}

function daysBefore(date: Date, days: number) {
  const earlier = new Date(date)
  earlier.setUTCDate(earlier.getUTCDate() - days)

  return formatUtcDate(earlier)
}

export function resolvePreset(id: PresetId, today: string): DamDateRange {
  // UTC arithmetic operates on the Sofia calendar date regardless of the browser timezone.
  const date = new Date(`${today}T00:00:00Z`)
  const year = date.getUTCFullYear()
  const month = date.getUTCMonth()

  switch (id) {
    case 'today':
      return { from: today, to: today }
    case 'yesterday': {
      const yesterday = daysBefore(date, 1)
      return { from: yesterday, to: yesterday }
    }
    case 'lastWeek':
      return { from: daysBefore(date, 7), to: daysBefore(date, 1) }
    case 'lastMonth':
      return {
        from: formatUtcDate(new Date(Date.UTC(year, month - 1, 1))),
        to: formatUtcDate(new Date(Date.UTC(year, month, 0))),
      }
    case 'lastYear':
      return { from: `${year - 1}-01-01`, to: `${year - 1}-12-31` }
    case 'twoYearsBack':
    case 'threeYearsBack':
    case 'fiveYearsBack': {
      const yearsBack = { twoYearsBack: 2, threeYearsBack: 3, fiveYearsBack: 5 }
      const targetYear = year - yearsBack[id]
      const lastDay = new Date(Date.UTC(targetYear, month + 1, 0)).getUTCDate()
      const targetDay = Math.min(date.getUTCDate(), lastDay)

      return { from: formatUtcDate(new Date(Date.UTC(targetYear, month, targetDay))), to: today }
    }
  }
}
