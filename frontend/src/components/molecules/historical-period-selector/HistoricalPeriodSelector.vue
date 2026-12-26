<script lang="ts" setup>
import { OnyxSelect, OnyxUnstableDatePickerV2 } from 'sit-onyx'
import type { DateRange } from 'sit-onyx'
import { computed } from 'vue'

import { periodIds } from '@/composables/periodDates'
import type { PeriodId } from '@/composables/periodDates'
import type { Locale } from '@/i18n/languages'

import bg from './locales/bg.json'
import en from './locales/en.json'

export interface HistoricalPeriodSelectorData {
  period: PeriodId
  customDay?: Date
  customRange?: Readonly<DateRange>
  pickerMax: Date
  skeleton: boolean
  locale: Locale
}

const props = defineProps<{ data: HistoricalPeriodSelectorData }>()
const emit = defineEmits<{
  change: [value: PeriodId | null | undefined]
  changeDay: [value: Date | undefined]
  changeRange: [value: DateRange | undefined]
}>()

const messages = { bg, en }
const labels = computed(() => messages[props.data.locale])
const options = computed(() =>
  periodIds.map((value) => ({ value, label: labels.value.periods[value] })),
)
</script>

<template>
  <OnyxSelect
    class="period-selector"
    :model-value="data.period"
    :options="options"
    :label="labels.label"
    :list-label="labels.listLabel"
    :skeleton="data.skeleton"
    alignment="full"
    hide-clear-icon
    @update:model-value="emit('change', $event)"
  />
  <OnyxUnstableDatePickerV2
    v-if="!data.skeleton && data.period === 'customDay'"
    class="period-date-picker"
    :model-value="data.customDay"
    :label="labels.dayLabel"
    :max="data.pickerMax"
    inputmode="none"
    selection-mode="single"
    @beforeinput.prevent
    @update:model-value="emit('changeDay', $event)"
  />
  <OnyxUnstableDatePickerV2
    v-else-if="!data.skeleton && data.period === 'customPeriod'"
    class="period-date-picker"
    :model-value="data.customRange"
    :label="labels.rangeLabel"
    :max="data.pickerMax"
    inputmode="none"
    selection-mode="range"
    @beforeinput.prevent
    @update:model-value="emit('changeRange', $event)"
  />
</template>

<style scoped>
@supports (position-area: bottom) and (max-block-size: stretch) {
  .period-date-picker :deep(.onyx-basic-popover__dialog) {
    max-block-size: stretch;
    overflow-y: auto;
  }
}
</style>
