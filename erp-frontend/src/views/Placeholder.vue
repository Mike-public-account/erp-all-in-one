<script setup>
defineProps({
  title: { type: String, default: '模块开发中' }
})
</script>

<template>
  <div class="placeholder">
    <el-icon :size="48" color="#3b82f6"><Loading /></el-icon>
    <p class="ph-title">{{ title }}</p>
    <p class="ph-desc">该模块页面正在建设中，敬请期待</p>
  </div>
</template>

<style scoped>
.placeholder {
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: var(--text-secondary);
}

.ph-title {
  margin: 12px 0 0;
  font-size: 18px;
  font-weight: 500;
  color: var(--text-primary);
}

.ph-desc {
  margin: 0;
  font-size: 13px;
  color: var(--text-tertiary);
}

.el-icon {
  animation: pulse 1.6s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 0.4; }
  50% { opacity: 1; }
}
</style>
