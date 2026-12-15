<script lang="ts" setup>
import { OnyxSelect, OnyxUnstableDatePickerV2 } from 'sit-onyx'
import type { DateRange } from 'sit-onyx'
import { computed } from 'vue'

import { periodIds } from '@/composables/periodDates'
import type { PeriodId } from '@/composables/periodDates'
import type { Locale } from '@/i18n/languages'

import bg from './locales/bg.json'
import de from './locales/de.json'
import en from './locales/en.json'
import es from './locales/es.json'
import it from './locales/it.json'

const props = defineProps<{
  period: PeriodId
  customDay?: Date
  customRange?: Readonly<DateRange>
  pickerMax: Date
  skeleton: boolean
  locale: Locale
}>()

const emit = defineEmits<{
  change: [value: PeriodId | null | undefined]
  changeDay: [value: Date | undefined]
  changeRange: [value: DateRange | undefined]
}>()

const messages = { bg, de, en, es, it }
const labels = computed(() => messages[props.locale])
const options = computed(() =>
  periodIds.map((value) => ({ value, label: labels.value.periods[value] })),
)
</script>

<template>
  <OnyxSelect
    :model-value="period"
    :options="options"
    :label="labels.label"
    :list-label="labels.listLabel"
    :skeleton="skeleton"
    alignment="full"
    hide-clear-icon
    @update:model-value="emit('change', $event)"
  />
  <OnyxUnstableDatePickerV2
    v-if="!skeleton && period === 'customDay'"
    :model-value="customDay"
    :label="labels.dayLabel"
    :max="pickerMax"
    inputmode="none"
    selection-mode="single"
    @beforeinput.prevent
    @update:model-value="emit('changeDay', $event)"
  />
  <OnyxUnstableDatePickerV2
    v-else-if="!skeleton && period === 'customPeriod'"
    :model-value="customRange"
    :label="labels.rangeLabel"
    :max="pickerMax"
    inputmode="none"
    selection-mode="range"
    @beforeinput.prevent
    @update:model-value="emit('changeRange', $event)"
  />
</template>
