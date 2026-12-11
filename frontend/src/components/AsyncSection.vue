<template>
  <div class="async-section" aria-live="polite">
    <div v-if="loading" class="async-state">
      <slot name="loading">
        <div class="async-loading" role="status">
          <span class="async-spinner" aria-hidden="true"></span>
          <span>{{ loadingLabel }}</span>
        </div>
      </slot>
    </div>

    <div v-else-if="errorMessage" class="async-state">
      <slot name="error" :error="error" :retry="retry">
        <div class="async-result">
          <p class="async-result-title">内容加载失败</p>
          <p class="async-result-message">{{ errorMessage }}</p>
          <el-button type="primary" @click="retry">{{ retryLabel }}</el-button>
        </div>
      </slot>
    </div>

    <div v-else-if="empty" class="async-state">
      <slot name="empty">
        <div class="async-empty">
          <p class="async-empty-label">{{ emptyLabel }}</p>
          <el-button text class="async-retry" @click="retry">重试</el-button>
        </div>
      </slot>
    </div>

    <div v-else class="async-content">
      <slot />
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  loading: {
    type: Boolean,
    default: false
  },
  error: {
    type: [String, Error],
    default: null
  },
  empty: {
    type: Boolean,
    default: false
  },
  loadingLabel: {
    type: String,
    default: '正在加载'
  },
  emptyLabel: {
    type: String,
    default: '暂无内容'
  },
  retryLabel: {
    type: String,
    default: '重试'
  }
})

const emit = defineEmits(['retry'])

const errorMessage = computed(() => {
  if (!props.error) return ''
  if (props.error instanceof Error) return props.error.message || '请求失败'
  return props.error
})

function retry() {
  emit('retry')
}
</script>

<style scoped>
.async-section {
  min-width: 0;
}

.async-state {
  min-height: 220px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--space-8) var(--space-4);
  background: transparent;
  border-top: 1px solid var(--color-line);
  border-bottom: 1px solid var(--color-line);
}

.async-loading {
  display: inline-flex;
  align-items: center;
  gap: var(--space-3);
  color: var(--color-text-secondary);
}

.async-spinner {
  width: 18px;
  height: 18px;
  border: 1px solid var(--color-line);
  border-top-color: var(--color-ink);
  border-radius: 50%;
  animation: async-spin 0.9s linear infinite;
}

.async-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-4);
}

.async-empty-label {
  margin: 0;
  color: var(--color-muted);
  font-size: 14px;
  letter-spacing: 0.06em;
}

.async-retry {
  border-bottom: 1px solid var(--color-ink);
  border-radius: 0;
  color: var(--color-ink);
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.async-result {
  max-width: 420px;
  text-align: center;
}

.async-result-title {
  margin: 0;
  font-size: var(--text-lg);
  font-weight: 600;
}

.async-result-message {
  margin: var(--space-2) 0 var(--space-5);
  color: var(--color-text-secondary);
  overflow-wrap: anywhere;
}

@keyframes async-spin {
  to {
    transform: rotate(360deg);
  }
}
</style>

