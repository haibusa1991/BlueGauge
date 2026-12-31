<script lang="ts" setup>
import { OnyxCard, OnyxHeadline, OnyxPageLayout } from 'sit-onyx'
import { computed, defineAsyncComponent } from 'vue'

import CurrentDamCard, {
  type CurrentDamCardData,
} from '@/components/molecules/current-dam-card/CurrentDamCard.vue'
import DamSelector, { type DamSelectorData } from '@/components/molecules/dam-selector/DamSelector.vue'
import HistoricalPeriodSelector, {
  type HistoricalPeriodSelectorData,
} from '@/components/molecules/historical-period-selector/HistoricalPeriodSelector.vue'
import { useCookieConsent } from '@/composables/useCookieConsent'
import { useDamPresentation } from '@/composables/useDamPresentation'
import { createDamSelection } from '@/composables/useDamSelection'
import { useErrorToast } from '@/composables/useErrorToast'
import { createPeriodSelection } from '@/composables/usePeriodSelection'
import { usePreferences } from '@/composables/usePreferences'
import { messages } from '@/i18n/messages'

const HistoricalDamCard = defineAsyncComponent(
  () => import('@/components/molecules/historical-dam-card/HistoricalDamCard.vue'),
)

const { locale } = usePreferences()
const { storage } = useCookieConsent()
const { showError } = useErrorToast()
const periodSelection = createPeriodSelection(storage)
const {
  catalogue,
  selectedCodes,
  catalogueStatus,
  historicalLevels,
  historyLoading,
  historyLoadingCodes,
  currentMeasurements,
  currentLoadingCodes,
  maxSelectedDams,
  setSelectedCodes,
  removeSelectedCode,
} = createDamSelection(periodSelection, storage, () => {
  showError(messages[locale.value].dams.catalogueError)
})
const { options, colours } = useDamPresentation(catalogue, selectedCodes, locale, maxSelectedDams)

const damSelectorData = computed<DamSelectorData>(() => ({
  options: options.value,
  selectedCodes: selectedCodes.value,
  colours: colours.value,
  maxSelectedDams,
  skeleton: catalogueStatus.value === 'loading',
  locale: locale.value,
}))

const damNames = computed(() =>
  Object.fromEntries(options.value.map(({ value, label }) => [value, label])),
)

const currentDamCards = computed<{ code: string; data: CurrentDamCardData }[]>(() =>
  selectedCodes.value.map((code) => ({
    code,
    data: {
      name: damNames.value[code] ?? code,
      colour: colours.value[code],
      locale: locale.value,
      loading: currentLoadingCodes.value.includes(code),
      measurement: currentMeasurements.value[code],
    },
  })),
)

const { id, dates, customDay, customRange, pickerMax, setPeriod, setCustomDay, setCustomRange } =
  periodSelection

const historicalPeriodSelectorData = computed<HistoricalPeriodSelectorData>(() => ({
  period: id.value,
  customDay: customDay.value,
  customRange: customRange.value,
  pickerMax: pickerMax.value,
  skeleton: catalogueStatus.value === 'loading',
  locale: locale.value,
}))

const historicalDams = computed(() =>
  selectedCodes.value.map((code) => ({
    code,
    name: damNames.value[code] ?? code,
    colour: colours.value[code],
    loading: historyLoadingCodes.value.includes(code),
    historicalLevels: historicalLevels.value[code],
  })),
)
</script>

<template>
  <OnyxPageLayout class="home-page">
    <header class="monitoring-heading">
      <OnyxHeadline is="h1">{{ messages[locale].dams.waterFlowHeading }}</OnyxHeadline>
    </header>

    <OnyxCard class="selection-card" :aria-busy="catalogueStatus === 'loading'">
      <OnyxHeadline is="h2" class="selection-heading">
        {{ messages[locale].dams.selectionHeading }}
      </OnyxHeadline>
      <div class="selection-controls">
        <div class="selection-group dam-controls">
          <DamSelector :data="damSelectorData" @change="setSelectedCodes" />
          <p v-if="catalogueStatus === 'empty'" class="onyx-text" role="status">
            {{ messages[locale].dams.empty }}
          </p>
        </div>
        <div class="selection-group">
          <HistoricalPeriodSelector
            :data="historicalPeriodSelectorData"
            @change="setPeriod"
            @change-day="setCustomDay"
            @change-range="setCustomRange"
          />
        </div>
      </div>
    </OnyxCard>

    <div v-if="currentDamCards.length" class="current-dam-grid">
      <OnyxHeadline is="h1" class="current-dam-heading">
        {{ messages[locale].dams.latestReadingsHeading }}
      </OnyxHeadline>

      <CurrentDamCard
        v-for="{ code, data } in currentDamCards"
        :key="code"
        :data="data"
        @remove="removeSelectedCode(code)"
      />
    </div>

    <HistoricalDamCard
      v-if="dates && historicalDams.length"
      :range="dates"
      :dams="historicalDams"
      :locale="locale"
      :loading="historyLoading"
    />
  </OnyxPageLayout>
</template>

<style scoped>
.home-page :deep(.onyx-page__main > .onyx-grid-layout) {
  padding-block-start: 2rem;
}

.monitoring-heading {
  margin-block-end: 2rem;
  text-align: start;
}

.selection-heading {
  margin-block-end: 2rem;
  text-align: center;
}

.selection-card {
  container: dam-period-selection / inline-size;
}

.selection-controls {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--onyx-spacing-lg);
}

.selection-group {
  display: flex;
  flex-direction: column;
  inline-size: 100%;
  min-inline-size: 0;
  max-inline-size: 30rem;
  gap: var(--onyx-card-gap);
}

@container dam-period-selection (min-width: 42rem) {
  .selection-controls {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 30rem));
    justify-content: space-around;
    align-items: start;
    row-gap: 0;
  }

  .selection-group {
    display: contents;
  }

  .selection-group > :deep(.selected-dams) {
    grid-area: 1 / 1;
    margin-block-end: var(--onyx-card-gap);
  }

  .selection-group > :deep(.dam-selector) {
    grid-area: 2 / 1;
  }

  .selection-group > :deep(.period-selector) {
    grid-area: 2 / 2;
  }

  .selection-group > :deep(.period-date-picker) {
    grid-area: 3 / 2;
    margin-block-start: var(--onyx-card-gap);
  }

  .dam-controls > [role='status'] {
    grid-area: 3 / 1;
    margin-block-start: var(--onyx-card-gap);
  }
}

.current-dam-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: var(--onyx-spacing-lg);
  margin-block-start: var(--onyx-spacing-lg);
}

.current-dam-heading {
  grid-column: 1 / -1;
}

@media (min-width: 40rem) {
  .current-dam-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (min-width: 75rem) {
  .current-dam-grid {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
}
</style>
