<script lang="ts" setup>
import { OnyxHeadline, OnyxPageLayout } from 'sit-onyx'

import { usePreferences } from '@/composables/usePreferences'

import bg from '@/i18n/bg.json'
import de from '@/i18n/de.json'
import en from '@/i18n/en.json'
import es from '@/i18n/es.json'
import it from '@/i18n/it.json'

const { locale } = usePreferences()
const messages = { bg, de, en, es, it }
</script>

<template>
  <OnyxPageLayout>
    <OnyxHeadline is="h1" class="home-heading">{{
      messages[locale].homeView.heading
    }}</OnyxHeadline>
  </OnyxPageLayout>
</template>

<style scoped>
.home-heading {
  text-align: center;
}
</style>
