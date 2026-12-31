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
const filling = computed(() => {
  const value = props.data.measurement?.currentLevel
  return value == null ? labels.value.unavailable : levelFormat.value.format(value)
})

function formatFlow(value: number | null | undefined) {
  if (value == null) return labels.value.unavailable

  return labels.value.flowValue.replace('{value}', flowFormat.value.format(value / 1_000))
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
        <OnyxHeadline is="h2">{{ data.name }}</OnyxHeadline>
        <OnyxIconButton
          v-if="damLocationUrl"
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

    <div v-if="data.loading" class="card-skeleton" aria-hidden="true">
      <OnyxSkeleton class="skeleton-line" />
      <OnyxSkeleton class="skeleton-filling" />
      <OnyxSkeleton class="skeleton-line" />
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
  flex-wrap: wrap;
  align-items: center;
  gap: var(--onyx-spacing-sm);
}

.card-values,
.card-skeleton {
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

.trend {
  display: flex;
  align-items: center;
  gap: var(--onyx-spacing-2xs);
  color: var(--onyx-color-text-icons-neutral-intense);
}

.trend :deep(.onyx-icon) {
  flex-shrink: 0;
}

.skeleton-line {
  block-size: 1rem;
  inline-size: 75%;
}

.skeleton-filling {
  block-size: 2rem;
  inline-size: 50%;
}
</style>
