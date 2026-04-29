<template>
  <a
    class="icp-badge"
    :href="icpLink"
    target="_blank"
    rel="noreferrer"
    :title="icpText"
  >
    <span class="icp-dot" />
    <span class="icp-text">{{ icpText }}</span>
  </a>
</template>

<script setup>
const icpText = import.meta.env.VITE_ICP_TEXT || 'ICP备案号请配置'
const icpLink = import.meta.env.VITE_ICP_LINK || 'https://beian.miit.gov.cn/'
</script>

<style scoped>
.icp-badge {
  position: fixed;
  left: 50%;
  bottom: 18px;
  transform: translateX(-50%);
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 14px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.85);
  color: #334155;
  font-size: 12px;
  font-weight: 600;
  text-decoration: none;
  border: 1px solid rgba(148, 163, 184, 0.4);
  box-shadow: 0 10px 28px rgba(15, 23, 42, 0.12);
  backdrop-filter: blur(10px);
  transition: transform 0.2s, box-shadow 0.2s, color 0.2s;
  z-index: 120;
}

.icp-badge:hover {
  transform: translateX(-50%) translateY(-2px);
  color: #0f172a;
  box-shadow: 0 14px 32px rgba(15, 23, 42, 0.18);
}

.icp-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: linear-gradient(135deg, #60a5fa, #38bdf8);
  box-shadow: 0 0 8px rgba(56, 189, 248, 0.8);
}

@media (max-width: 768px) {
  .icp-badge {
    bottom: 10px;
    padding: 6px 12px;
    font-size: 11px;
  }
}
</style>
