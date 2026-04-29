<template>
  <div class="app-shell">
    <router-view />
    <IcpBadge />
  </div>
</template>

<script setup>
import IcpBadge from './components/IcpBadge.vue'
</script>
