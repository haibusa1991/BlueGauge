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
import { getSofiaToday } from '@/composables/periodDates'
import { useDamPresentation } from '@/composables/useDamPresentation'
import { useDamSelection } from '@/composables/useDamSelection'
import { usePeriodSelection } from '@/composables/usePeriodSelection'
import { usePreferences } from '@/composables/usePreferences'
import { messages } from '@/i18n/messages'

const HistoricalDamCard = defineAsyncComponent(
  () => import('@/components/molecules/historical-dam-card/HistoricalDamCard.vue'),
)

const { locale } = usePreferences()
const {
  catalogue,
  selectedCodes,
  catalogueStatus,
  measurements,
  historyLoading,
  currentDate,
  currentMeasurements,
  currentLoading,
  maxSelectedDams,
  setSelectedCodes,
} = useDamSelection()
const todayLabel = computed(() => {
  const date = currentDate.value ?? getSofiaToday()

  return new Intl.DateTimeFormat(locale.value === 'en' ? 'en-GB' : locale.value, {
    day: 'numeric',
    month: 'long',
    year: 'numeric',
    timeZone: 'UTC',
  }).format(new Date(`${date}T00:00:00Z`))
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
      observationDate: todayLabel.value,
      loading: currentLoading.value,
      measurement: currentMeasurements.value[code],
    },
  })),
)

const { id, dates, customDay, customRange, pickerMax, setPeriod, setCustomDay, setCustomRange } =
  usePeriodSelection()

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
    historicalLevels: measurements.value[code]?.historicalLevels,
  })),
)
</script>

<template>
  <OnyxPageLayout class="home-page">
    <header class="monitoring-heading">
      <OnyxHeadline is="h1">{{ messages[locale].dams.waterFlowHeading }}</OnyxHeadline>
      <OnyxHeadline is="h3">{{ todayLabel }}</OnyxHeadline>
    </header>

    <OnyxCard :aria-busy="catalogueStatus === 'loading'">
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
        {{ messages[locale].dams.todayLevelsHeading }}
      </OnyxHeadline>

      <CurrentDamCard v-for="{ code, data } in currentDamCards" :key="code" :data="data" />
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
  display: grid;
  gap: var(--onyx-spacing-2xs);
  margin-block-end: 2rem;
  text-align: start;
}

.selection-heading {
  margin-block-end: 2rem;
  text-align: center;
}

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

.current-dam-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: var(--onyx-spacing-lg);
  margin-block-start: var(--onyx-spacing-lg);
}

.current-dam-heading {
  grid-column: 1 / -1;
}

@media (min-width: 48rem) {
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
