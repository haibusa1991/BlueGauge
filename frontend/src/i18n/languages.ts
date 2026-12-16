import { flagBG, flagGB } from '@sit-onyx/flags'

export const languages = [
  { value: 'bg', label: 'Български', icon: flagBG, onyxLocale: 'bg-BG' },
  { value: 'en', label: 'English', icon: flagGB, onyxLocale: 'en-US' },
] as const

export type Locale = (typeof languages)[number]['value']

export function isLocale(value: unknown): value is Locale {
  return languages.some((language) => language.value === value)
}
