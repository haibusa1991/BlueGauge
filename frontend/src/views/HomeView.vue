<script lang="ts" setup>
import { OnyxCard, OnyxPageLayout } from 'sit-onyx'

import DamSelector from '@/components/molecules/dam-selector/DamSelector.vue'
import HistoricalPeriodSelector from '@/components/molecules/historical-period-selector/HistoricalPeriodSelector.vue'
import { useDamPresentation } from '@/composables/useDamPresentation'
import { useDamSelection } from '@/composables/useDamSelection'
import { usePeriodSelection } from '@/composables/usePeriodSelection'
import { usePreferences } from '@/composables/usePreferences'
import { messages } from '@/i18n/messages'

const { locale } = usePreferences()
const { catalogue, selectedCodes, catalogueStatus, maxSelectedDams, setSelectedCodes } =
  useDamSelection()
const { options, colours } = useDamPresentation(catalogue, selectedCodes, locale, maxSelectedDams)
const { id, customDay, customRange, pickerMax, setPeriod, setCustomDay, setCustomRange } =
  usePeriodSelection()
</script>

<template>
  <OnyxPageLayout>
    <OnyxCard :aria-busy="catalogueStatus === 'loading'">
      <div class="selection-controls">
        <div class="selection-group dam-controls">
          <DamSelector
            :options="options"
            :selected-codes="selectedCodes"
            :colours="colours"
            :max-selected-dams="maxSelectedDams"
            :skeleton="catalogueStatus === 'loading'"
            :locale="locale"
            @change="setSelectedCodes"
          />
          <p v-if="catalogueStatus === 'empty'" class="onyx-text" role="status">
            {{ messages[locale].dams.empty }}
          </p>
        </div>
        <div class="selection-group">
          <HistoricalPeriodSelector
            :period="id"
            :custom-day="customDay"
            :custom-range="customRange"
            :picker-max="pickerMax"
            :skeleton="catalogueStatus === 'loading'"
            :locale="locale"
            @change="setPeriod"
            @change-day="setCustomDay"
            @change-range="setCustomRange"
          />
        </div>
      </div>
    </OnyxCard>
  </OnyxPageLayout>
</template>

<style scoped>
.selection-controls {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-around;
  align-items: start;
  gap: var(--onyx-spacing-lg);
}

.selection-group {
  display: flex;
  flex: 1 1 20rem;
  flex-direction: column;
  min-inline-size: 0;
  max-inline-size: 30rem;
  gap: var(--onyx-card-gap);
}
</style>
