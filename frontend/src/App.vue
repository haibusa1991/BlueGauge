<script lang="ts" setup>
import { OnyxAppLayout, OnyxNavBar, OnyxNavItem } from "sit-onyx";
import { RouterView } from "vue-router";
</script>

<template>
  <OnyxAppLayout>
    <template #navBar>
      <OnyxNavBar app-name="Example app">
        <OnyxNavItem label="Home" link="/" />
      </OnyxNavBar>
    </template>

    <RouterView />
  </OnyxAppLayout>
</template>
