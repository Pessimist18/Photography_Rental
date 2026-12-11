<template>
  <span class="price-display numeric" :class="`price-display--${size}`">
    <span class="price-display__currency">¥</span><span class="price-display__amount">{{ formatted }}</span><span v-if="unit" class="price-display__unit">{{ unit }}</span>
  </span>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  value: {
    type: [Number, String],
    default: 0
  },
  unit: {
    type: String,
    default: ''
  },
  size: {
    type: String,
    default: 'md'
  },
  precision: {
    type: [Number, String],
    default: 'auto'
  }
})

const formatted = computed(() => formatValue(props.value, props.precision))

function formatValue(value, precision) {
  const number = Number(value)
  if (!Number.isFinite(number)) return String(value ?? '')
  if (precision === 2 || precision === '2') return number.toFixed(2)
  if (precision === 0 || precision === '0') return String(Math.round(number))
  return Number.isInteger(number) ? String(number) : number.toFixed(2)
}
</script>

<style scoped>
.price-display {
  display: inline-flex;
  align-items: baseline;
  gap: 1px;
  color: var(--color-ink);
  font-weight: 500;
  line-height: 1.2;
  white-space: nowrap;
}

.price-display--sm {
  font-size: var(--text-sm);
}

.price-display--md {
  font-size: var(--text-lg);
}

.price-display--lg {
  font-size: var(--text-2xl);
}

.price-display--xl {
  font-size: var(--text-3xl);
}

.price-display__currency {
  font-size: 0.72em;
  font-weight: 500;
}

.price-display__unit {
  margin-left: var(--space-1);
  color: var(--color-muted);
  font-size: var(--text-xs);
  font-weight: 400;
  letter-spacing: 0.04em;
}
</style>
