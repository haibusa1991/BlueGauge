<script lang="ts" setup>
import { OnyxCard, OnyxPageLayout } from 'sit-onyx'

import DamSelector from '@/components/molecules/dam-selector/DamSelector.vue'
import { useDamPresentation } from '@/composables/useDamPresentation'
import { useDamSelection } from '@/composables/useDamSelection'
import { usePreferences } from '@/composables/usePreferences'
import { messages } from '@/i18n/messages'

const { locale } = usePreferences()
const { catalogue, selectedCodes, catalogueStatus, maxSelectedDams, setSelectedCodes } =
  useDamSelection()
const { options, colours } = useDamPresentation(catalogue, selectedCodes, locale, maxSelectedDams)
</script>

<template>
  <OnyxPageLayout>
    <OnyxCard class="dam-controls" :aria-busy="catalogueStatus === 'loading'">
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
    </OnyxCard>
  </OnyxPageLayout>
</template>
