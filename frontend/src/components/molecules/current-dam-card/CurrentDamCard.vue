<script lang="ts" setup>
import {
  iconArrowSmallDownRight,
  iconArrowSmallRight,
  iconArrowSmallUpRight,
} from '@sit-onyx/icons'
import { OnyxCard, OnyxHeadline, OnyxIcon, OnyxSkeleton } from 'sit-onyx'
import { computed } from 'vue'

import type { Locale } from '@/i18n/languages'
import type { DamMeasurement } from '@/services/dams'

import bg from './locales/bg.json'
import en from './locales/en.json'

export interface CurrentDamCardData {
  name: string
  colour?: string
  locale: Locale
  observationDate: string
  loading: boolean
  measurement?: DamMeasurement
}

const props = defineProps<{ data: CurrentDamCardData }>()
const messages = { bg, en }
const labels = computed(() => messages[props.data.locale])

const fractionDigits = { minimumFractionDigits: 2, maximumFractionDigits: 2 }
const numberFormat = computed(() => new Intl.NumberFormat(props.data.locale, fractionDigits))
const percentageFormat = computed(
  () => new Intl.NumberFormat(props.data.locale, { ...fractionDigits, style: 'unit', unit: 'percent' }),
)
const filling = computed(() => {
  const value = props.data.measurement?.currentLevel
  return value == null ? labels.value.unavailable : percentageFormat.value.format(value)
})

function formatFlow(value: number | null | undefined) {
  if (value == null) return labels.value.unavailable

  return labels.value.flowValue.replace('{value}', numberFormat.value.format(value))
}

const trendIcons = {
  INCREASING: iconArrowSmallUpRight,
  DECREASING: iconArrowSmallDownRight,
  UNCHANGED: iconArrowSmallRight,
}

const trend = computed(() => {
  const code = props.data.measurement?.currentTrend
  if (!code || !Object.hasOwn(trendIcons, code)) return

  const direction = code as keyof typeof trendIcons
  return { icon: trendIcons[direction], label: labels.value.trends[direction] }
})
</script>

<template>
  <OnyxCard
    class="current-dam-card"
    :style="{ '--dam-colour': data.colour }"
    :aria-busy="data.loading"
  >
    <OnyxHeadline is="h2">{{ data.name }}</OnyxHeadline>

    <div v-if="data.loading" class="card-skeleton" aria-hidden="true">
      <OnyxSkeleton class="skeleton-line" />
      <OnyxSkeleton class="skeleton-filling" />
      <OnyxSkeleton class="skeleton-line" />
    </div>
    <dl v-else class="card-values">
      <div>
        <dt>{{ labels.observationDate }}</dt>
        <dd>{{ data.observationDate }}</dd>
      </div>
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
            size="16px"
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
