<script lang="ts" setup>
import { OnyxSelect, OnyxTag } from 'sit-onyx'
import type { SelectOption } from 'sit-onyx'
import { computed } from 'vue'

import type { Locale } from '@/i18n/languages'

import bg from './locales/bg.json'
import de from './locales/de.json'
import en from './locales/en.json'
import es from './locales/es.json'
import it from './locales/it.json'

const props = defineProps<{
  options: SelectOption<string>[]
  selectedCodes: readonly string[]
  colours: Readonly<Record<string, string>>
  maxSelectedDams: number
  skeleton: boolean
  locale: Locale
}>()

const emit = defineEmits<{ change: [codes: string[] | null | undefined] }>()

const colourDot =
  '<svg viewBox="0 0 16 16"><circle cx="8" cy="8" r="5" fill="var(--dam-colour)" /></svg>'
const messages = { bg, de, en, es, it }
const labels = computed(() => messages[props.locale])
const selectedValues = computed(() => [...props.selectedCodes])
const selectedDams = computed(() =>
  selectedValues.value.flatMap((code) => {
    const option = props.options.find(({ value }) => value === code)
    return option ? [option] : []
  }),
)
const counterLabel = computed(() =>
  labels.value.counter
    .replace('{count}', String(selectedValues.value.length))
    .replace('{max}', String(props.maxSelectedDams)),
)
</script>

<template>
  <div v-if="selectedDams.length" class="selected-dams" role="list">
    <template v-for="{ value, label } in selectedDams" :key="value">
      <OnyxTag
        :label="label"
        :icon="colourDot"
        :style="{ '--dam-colour': colours[value] }"
        role="listitem"
      />
      {{ ' ' }}
    </template>
  </div>
  <OnyxSelect
    class="dam-selector"
    :model-value="selectedValues"
    :options="options"
    :label="labels.label"
    :list-label="labels.listLabel"
    :skeleton="skeleton"
    multiple
    keep-selection-order
    hide-clear-icon
    @update:model-value="emit('change', $event)"
  >
    <template #bottomRight>
      <span aria-hidden="true"> {{ selectedCodes.length }}/{{ maxSelectedDams }} </span>
      <span class="onyx-visually-hidden" role="status">{{ counterLabel }}</span>
    </template>
  </OnyxSelect>
</template>
