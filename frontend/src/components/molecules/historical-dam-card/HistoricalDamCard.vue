<script lang="ts">
import { registerOnyxPlugin } from '@sit-onyx/chartjs-plugin'
import { CategoryScale, Chart, LineElement, LinearScale, PointElement, Tooltip } from 'chart.js'

Chart.register(CategoryScale, LineElement, LinearScale, PointElement, Tooltip)
registerOnyxPlugin(Chart)

// The card's theme watcher redraws the chart. The plugin observer outlives destroyed charts.
const onyxPlugin = Chart.registry.getPlugin('onyx')
if (onyxPlugin) {
  Chart.unregister(onyxPlugin)
  Chart.register({ ...onyxPlugin, afterInit: undefined })
}
</script>

<script lang="ts" setup>
import { iconFullscreen, iconFullscreenExit } from '@sit-onyx/icons'
import { OnyxCard, OnyxHeadline, OnyxIconButton, OnyxSkeleton } from 'sit-onyx'
import { Line } from 'vue-chartjs'
import { computed, useId, useTemplateRef } from 'vue'

import { useElementFullscreen } from '@/composables/useElementFullscreen'
import { useHistoricalDamPresentation } from '@/composables/useHistoricalDamPresentation'
import type { HistoricalDamPresentation } from '@/composables/useHistoricalDamPresentation'

import bg from './locales/bg.json'
import en from './locales/en.json'

interface HistoricalDamCardProps extends HistoricalDamPresentation {
  loading: boolean
}

const props = defineProps<HistoricalDamCardProps>()
const titleId = useId()
const periodId = useId()
const messages = { bg, en }
const labels = computed(() => messages[props.locale])
const { singleDay, periodLabel, dayReadings, plottedDams, chartData, chartOptions } =
  useHistoricalDamPresentation(props, () => labels.value)
const historyCard = useTemplateRef<InstanceType<typeof OnyxCard>>('historyCard')
const fullscreenTarget = computed(() => {
  const element: unknown = historyCard.value?.$el
  return element instanceof HTMLElement ? element : null
})
const { canFullscreen, isFullscreen, toggleFullscreen } = useElementFullscreen(fullscreenTarget, {
  lockLandscapeOnMobile: true,
})
const showFullscreenButton = computed(
  () =>
    isFullscreen.value || (canFullscreen.value && !singleDay.value && plottedDams.value.length > 0),
)
</script>

<template>
  <OnyxCard
    ref="historyCard"
    class="historical-dam-card"
    :aria-labelledby="titleId"
    :aria-busy="loading"
  >
    <header class="history-heading">
      <OnyxHeadline :id="titleId" is="h2">{{ labels.title }}</OnyxHeadline>
      <OnyxIconButton
        v-if="showFullscreenButton"
        :icon="isFullscreen ? iconFullscreenExit : iconFullscreen"
        :label="isFullscreen ? labels.exitFullscreen : labels.fullscreen"
        type="button"
        color="neutral"
        density="compact"
        @click="toggleFullscreen"
      />
      <p :id="periodId" class="onyx-text history-period">{{ periodLabel }}</p>
    </header>

    <dl v-if="singleDay" class="history-readings">
      <div v-for="dam in dayReadings" :key="dam.code" class="history-reading">
        <dt class="history-dam">
          <span class="history-colour" :style="{ '--dam-colour': dam.colour }" aria-hidden="true" />
          <span>{{ dam.name }}</span>
        </dt>
        <dd>
          <OnyxSkeleton v-if="dam.loading" class="history-reading-skeleton" aria-hidden="true" />
          <template v-else>{{ dam.value }}</template>
        </dd>
      </div>
    </dl>
    <template v-else-if="plottedDams.length">
      <ul class="history-legend" role="list">
        <li v-for="dam in plottedDams" :key="dam.code" class="history-dam">
          <span class="history-colour" :style="{ '--dam-colour': dam.colour }" aria-hidden="true" />
          <span>{{ dam.name }}</span>
        </li>
      </ul>
      <div class="history-chart">
        <Line
          :data="chartData"
          :options="chartOptions"
          dataset-id-key="code"
          :aria-label="labels.title"
          :aria-describedby="periodId"
        />
      </div>
    </template>
    <OnyxSkeleton v-else-if="loading" class="history-skeleton" aria-hidden="true" />
    <p v-else class="onyx-text" role="status">{{ labels.empty }}</p>
  </OnyxCard>
</template>

<style scoped>
.historical-dam-card {
  --history-chart-height: clamp(17rem, 42vw, 25rem);
  margin-block-start: var(--onyx-spacing-lg);
  min-inline-size: 0;
  overflow-wrap: anywhere;
}

.history-heading {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: var(--onyx-spacing-2xs) var(--onyx-spacing-md);
}

.history-period {
  grid-column: 1 / -1;
  color: var(--onyx-color-text-icons-neutral-medium);
}

.history-readings,
.history-chart,
.history-skeleton,
.history-legend {
  margin-block: var(--onyx-spacing-md) 0;
}

.history-readings {
  display: grid;
  gap: var(--onyx-spacing-2xs);
}

.history-reading {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--onyx-spacing-2xs) var(--onyx-spacing-md);
  padding-block: var(--onyx-spacing-2xs);
  border-block-end: 1px solid var(--onyx-color-base-neutral-300);
}

.history-reading dd {
  margin: 0;
  font-variant-numeric: tabular-nums;
}

.history-reading-skeleton {
  block-size: 1rem;
  inline-size: 3.5rem;
}

.history-legend {
  display: flex;
  flex-wrap: wrap;
  gap: var(--onyx-spacing-xs) var(--onyx-spacing-lg);
  padding: 0;
  list-style: none;
}

.history-dam {
  display: flex;
  align-items: baseline;
  min-inline-size: 0;
  gap: var(--onyx-spacing-xs);
}

.history-colour {
  flex: none;
  inline-size: 0.65rem;
  block-size: 0.65rem;
  border-radius: 50%;
  background-color: var(--dam-colour, var(--onyx-color-text-icons-neutral-medium));
}

.history-chart {
  position: relative;
  block-size: var(--history-chart-height);
}

.historical-dam-card:fullscreen {
  margin: 0;
  border: 0;
  border-radius: 0;
  overflow: auto;
}

.historical-dam-card:fullscreen .history-chart {
  flex: 1 0 12rem;
  min-block-size: 12rem;
  block-size: auto;
}

.history-skeleton {
  block-size: calc(var(--history-chart-height) + var(--onyx-spacing-md) + 1lh);
}
</style>
