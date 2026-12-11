<template>
  <span class="status-tag" :class="`status-tag--${tone}`">
    {{ label }}
  </span>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  status: {
    type: String,
    default: ''
  },
  label: {
    type: String,
    default: ''
  }
})

const STATUS_MAP = {
  PENDING: { label: '待审核', tone: 'warning' },
  PAID: { label: '已支付', tone: 'primary' },
  UNPAID: { label: '未支付', tone: 'warning' },
  RENTING: { label: '租赁中', tone: 'info' },
  COMPLETED: { label: '已完成', tone: 'success' },
  CANCELLED: { label: '已取消', tone: 'neutral' },
  OVERDUE: { label: '已逾期', tone: 'danger' },
  ON_SALE: { label: '可租', tone: 'success' },
  OFF_SALE: { label: '不可租', tone: 'neutral' },
  MAINTENANCE: { label: '维修中', tone: 'warning' },
  AVAILABLE: { label: '可预约', tone: 'success' },
  UNAVAILABLE: { label: '不可预约', tone: 'neutral' },
  IN_PROGRESS: { label: '进行中', tone: 'primary' },
  RETURNED: { label: '已归还', tone: 'success' },
  NOT_RETURNED: { label: '未归还', tone: 'info' },
  DAMAGE: { label: '损坏', tone: 'danger' },
  REPAIR: { label: '维修', tone: 'warning' },
  INSPECTION: { label: '巡检', tone: 'info' }
}

const resolved = computed(() => STATUS_MAP[props.status] || { label: props.label || props.status || '-', tone: 'neutral' })
const label = computed(() => props.label || resolved.value.label)
const tone = computed(() => resolved.value.tone)
</script>

<style scoped>
.status-tag {
  display: inline-flex;
  align-items: center;
  color: var(--color-ink-soft);
  font-size: 12px;
  font-weight: 400;
  line-height: 1.6;
  letter-spacing: 0.06em;
  white-space: nowrap;
}

.status-tag--success {
  color: var(--color-success);
}

.status-tag--warning {
  color: var(--color-warning);
}

.status-tag--danger {
  color: var(--color-danger);
}

.status-tag--info {
  color: var(--color-info);
}

.status-tag--primary {
  color: var(--color-ink);
}

.status-tag--neutral {
  color: var(--color-muted);
}
</style>
