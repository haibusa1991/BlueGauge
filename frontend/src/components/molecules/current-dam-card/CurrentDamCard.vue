<script lang="ts" setup>
import {
  iconArrowSmallDownRight,
  iconArrowSmallRight,
  iconArrowSmallUpRight,
  iconLocationPin,
  iconTriangleWarning,
  iconX,
} from '@sit-onyx/icons'
import { OnyxCard, OnyxHeadline, OnyxIcon, OnyxIconButton, OnyxSkeleton } from 'sit-onyx'
import { computed } from 'vue'

import type { Locale } from '@/i18n/languages'
import type { LatestDamData } from '@/services/dams'

import bg from './locales/bg.json'
import en from './locales/en.json'

export interface CurrentDamCardData {
  name: string
  colour?: string
  locale: Locale
  loading: boolean
  measurement?: LatestDamData
}

const props = defineProps<{ data: CurrentDamCardData }>()
const emit = defineEmits<{ remove: [] }>()

const messages = { bg, en }
const labels = computed(() => messages[props.data.locale])
const removeLabel = computed(() => labels.value.remove.replace('{dam}', () => props.data.name))

const damLocationUrl = computed(() => {
  const location = props.data.measurement?.location
  if (!location) return

  return `https://www.google.com/maps/place/${location}/@${location},12z`
})

const levelFormat = computed(
  () =>
    new Intl.NumberFormat(props.data.locale, {
      style: 'unit',
      unit: 'percent',
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    }),
)
const flowFormat = computed(
  () =>
    new Intl.NumberFormat(props.data.locale, {
      minimumFractionDigits: 2,
      maximumFractionDigits: 3,
    }),
)
const volumeFormat = computed(
  () => new Intl.NumberFormat(props.data.locale, { maximumFractionDigits: 6 }),
)

const filling = computed(() => {
  const value = props.data.measurement?.currentLevel
  return value == null ? labels.value.unavailable : levelFormat.value.format(value)
})

function formatFlow(value: number | null | undefined) {
  if (value == null) return labels.value.unavailable

  return labels.value.flowValue.replace('{value}', flowFormat.value.format(value / 1_000))
}

function formatVolume(value: number | null | undefined) {
  if (value == null) return labels.value.unavailable

  return labels.value.volumeValue.replace('{value}', volumeFormat.value.format(value / 1_000_000))
}

const trendIcons = {
  UP: iconArrowSmallUpRight,
  DOWN: iconArrowSmallDownRight,
  SIDE: iconArrowSmallRight,
  OVERFLOW: iconTriangleWarning,
}

const trend = computed(() => {
  const code = props.data.measurement?.currentTrend
  if (!code || !Object.hasOwn(trendIcons, code)) return

  return { icon: trendIcons[code], label: labels.value.trends[code] }
})
</script>

<template>
  <OnyxCard
    class="current-dam-card"
    :style="{ '--dam-colour': data.colour }"
    :aria-busy="data.loading"
  >
    <div class="card-heading">
      <div class="card-title">
        <OnyxHeadline is="h2" class="dam-name" :title="data.name">{{ data.name }}</OnyxHeadline>
        <OnyxIconButton
          v-if="damLocationUrl"
          class="dam-location"
          :label="labels.locate"
          :icon="iconLocationPin"
          :link="{ href: damLocationUrl, target: '_blank' }"
          density="compact"
        />
      </div>
      <OnyxIconButton
        :label="removeLabel"
        :icon="iconX"
        type="button"
        color="neutral"
        density="compact"
        @click="emit('remove')"
      />
    </div>

    <div v-if="data.loading" class="card-values card-skeleton" aria-hidden="true">
      <div v-for="row in 4" :key="row">
        <OnyxSkeleton class="skeleton-label" />
        <OnyxSkeleton class="skeleton-value" :class="{ 'skeleton-filling': row === 1 }" />
      </div>
    </div>
    <dl v-else class="card-values">
      <div>
        <dt>{{ labels.filling }}</dt>
        <dd class="filling-value">{{ filling }}</dd>
      </div>
      <div>
        <dt>{{ labels.inflow }}</dt>
        <dd>{{ formatFlow(data.measurement?.currentInflow) }}</dd>
      </div>
      <div>
        <dt>{{ labels.outflow }}</dt>
        <dd>{{ formatFlow(data.measurement?.currentOutflow) }}</dd>
      </div>
      <div>
        <dt>{{ labels.trend }}</dt>
        <dd class="trend">
          <OnyxIcon
            v-if="trend"
            :icon="trend.icon"
            size="24px"
            color="currentColor"
            aria-hidden="true"
          />
          <span>{{ trend?.label ?? labels.unavailable }}</span>
        </dd>
      </div>
    </dl>
    <div v-if="data.loading" class="card-values volume-values" aria-hidden="true">
      <div v-for="column in 3" :key="column">
        <OnyxSkeleton class="skeleton-label" />
        <OnyxSkeleton class="skeleton-value" />
      </div>
    </div>
    <dl v-else class="card-values volume-values">
      <div>
        <dt>{{ labels.totalVolume }}</dt>
        <dd>{{ formatVolume(data.measurement?.totalVolume) }}</dd>
      </div>
      <div>
        <dt>{{ labels.currentVolume }}</dt>
        <dd>{{ formatVolume(data.measurement?.currentVolume) }}</dd>
      </div>
      <div>
        <dt>{{ labels.deadVolume }}</dt>
        <dd>{{ formatVolume(data.measurement?.deadVolume) }}</dd>
      </div>
    </dl>
  </OnyxCard>
</template>

<style scoped>
.current-dam-card {
  min-inline-size: 0;
  border-block-start: 0.25rem solid var(--dam-colour, var(--onyx-color-text-icons-neutral-medium));
  overflow-wrap: anywhere;
}

.card-heading {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: start;
  gap: var(--onyx-spacing-sm);
}

.card-title {
  display: flex;
  align-items: center;
  min-inline-size: 0;
  gap: var(--onyx-spacing-sm);
}

.dam-name {
  display: block;
  min-inline-size: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.dam-location {
  flex-shrink: 0;
}

.card-values {
  display: grid;
  gap: var(--onyx-spacing-sm);
  margin: 0;
}

.card-values dt {
  font-size: var(--onyx-font-size-sm);
  color: var(--onyx-color-text-icons-neutral-medium);
}

.card-values dd {
  margin: 0;
}

.card-values .filling-value {
  font-size: var(--onyx-font-size-xl);
  font-weight: var(--onyx-font-weight-semibold);
}

.volume-values {
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 5.5rem), 1fr));
  gap: var(--onyx-spacing-2xs) var(--onyx-spacing-xs);
  padding-block-start: var(--onyx-spacing-sm);
  border-block-start: var(--onyx-1px-in-rem) solid var(--onyx-color-component-border-neutral);
  font-size: var(--onyx-font-size-sm);
  font-variant-numeric: tabular-nums;
}

.volume-values > div {
  display: grid;
  grid-row: span 2;
  grid-template-rows: subgrid;
}

.trend {
  display: flex;
  align-items: center;
  gap: var(--onyx-spacing-2xs);
  color: var(--onyx-color-text-icons-neutral-intense);
}

.trend :deep(.onyx-icon) {
  flex-shrink: 0;
}

.skeleton-label,
.skeleton-value {
  margin-block: 0.25rem;
}

.skeleton-label {
  block-size: 0.75rem;
  inline-size: 65%;
}

.skeleton-value {
  block-size: 1rem;
  inline-size: 85%;
}

.skeleton-filling {
  block-size: 1.5rem;
  inline-size: 50%;
}
</style>
