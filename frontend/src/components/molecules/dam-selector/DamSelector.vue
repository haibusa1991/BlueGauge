<script lang="ts" setup>
import { OnyxSelect, OnyxTag } from 'sit-onyx'
import type { SelectOption } from 'sit-onyx'
import { computed, ref } from 'vue'

import type { Locale } from '@/i18n/languages'

import bg from './locales/bg.json'
import en from './locales/en.json'

export interface DamSelectorData {
  options: SelectOption<string>[]
  selectedCodes: readonly string[]
  colours: Readonly<Record<string, string>>
  maxSelectedDams: number
  skeleton: boolean
  locale: Locale
}

const props = defineProps<{ data: DamSelectorData }>()
const emit = defineEmits<{ change: [codes: string[] | null | undefined] }>()

const colourDot =
  '<svg viewBox="0 0 16 16"><circle cx="8" cy="8" r="5" fill="var(--dam-colour)" /></svg>'
const messages = { bg, en }
const labels = computed(() => messages[props.data.locale])
const selectionChanged = ref(false)
const selectedValues = computed(() => [...props.data.selectedCodes])
const selectedDams = computed(() =>
  selectedValues.value.flatMap((code) => {
    const option = props.data.options.find(({ value }) => value === code)
    return option ? [option] : []
  }),
)
const counterLabel = computed(() =>
  labels.value.counter
    .replace('{count}', String(selectedValues.value.length))
    .replace('{max}', String(props.data.maxSelectedDams)),
)

function updateSelection(codes: string[] | null | undefined) {
  selectionChanged.value = true
  emit('change', codes)
}
</script>

<template>
  <div v-if="selectedDams.length" class="selected-dams" role="list">
    <OnyxTag
      v-for="{ value, label } in selectedDams"
      :key="value"
      :label="label"
      :icon="colourDot"
      :style="{ '--dam-colour': data.colours[value] }"
      role="listitem"
    />
  </div>
  <OnyxSelect
    class="dam-selector"
    :model-value="selectedValues"
    :options="data.options"
    :label="labels.label"
    :list-label="labels.listLabel"
    :placeholder="labels.placeholder"
    :error="selectedValues.length === 0 ? labels.selectionRequired : undefined"
    :show-error="selectionChanged"
    :skeleton="data.skeleton"
    multiple
    required
    keep-selection-order
    with-search
    @update:model-value="updateSelection"
  >
    <template #bottomRight>
      <span aria-hidden="true"> {{ data.selectedCodes.length }}/{{ data.maxSelectedDams }} </span>
      <span class="onyx-visually-hidden" role="status">{{ counterLabel }}</span>
    </template>
  </OnyxSelect>
</template>

<style scoped>
.selected-dams {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
}
</style>
