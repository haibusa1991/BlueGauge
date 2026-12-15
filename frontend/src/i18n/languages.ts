import { flagBG, flagDE, flagES, flagGB, flagIT } from '@sit-onyx/flags'

export const languages = [
  { value: 'bg', label: 'Български', icon: flagBG, onyxLocale: 'bg-BG' },
  { value: 'en', label: 'English', icon: flagGB, onyxLocale: 'en-US' },
  { value: 'de', label: 'Deutsch', icon: flagDE, onyxLocale: 'de-DE' },
  { value: 'it', label: 'Italiano', icon: flagIT, onyxLocale: 'it-IT' },
  { value: 'es', label: 'Español', icon: flagES, onyxLocale: 'es-ES' },
] as const

export type Locale = (typeof languages)[number]['value']

export function isLocale(value: unknown): value is Locale {
  return languages.some((language) => language.value === value)
}
