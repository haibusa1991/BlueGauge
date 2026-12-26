<script lang="ts" setup>
import { iconChevronUp } from '@sit-onyx/icons'
import { OnyxFAB } from 'sit-onyx'

import { useBackToTop } from '@/composables/useBackToTop'

const { isVisible, scrollToTop } = useBackToTop()
</script>

<template>
  <Transition name="back-to-top">
    <OnyxFAB
      v-if="isVisible"
      class="back-to-top-button"
      label="Back to top"
      :icon="iconChevronUp"
      density="compact"
      hide-label
      @click="scrollToTop"
    />
  </Transition>
</template>

<style scoped>
.back-to-top-button {
  opacity: 0.85;
}

.back-to-top-enter-active {
  transition: transform 220ms ease-out;
}

.back-to-top-enter-from {
  transform: translateX(calc(100% + var(--onyx-fab-viewport-gap) + var(--onyx-fab-offset-x)));
}

@media (prefers-reduced-motion: reduce) {
  .back-to-top-enter-active {
    transition: none;
  }
}
</style>
