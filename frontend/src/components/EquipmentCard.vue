<template>
  <router-link :to="`/equipment/${item.id}`" class="equipment-card" data-testid="equipment-card">
    <div class="card-media">
      <ResourceImage
        :images="item.images"
        :alt="alt"
        variant="equipment"
        :resource="item"
        ratio="4 / 3"
        fit="contain"
      />
      <FavoriteButton :equipment-id="item.id" class="card-favorite" />
    </div>

    <div class="card-body">
      <p v-if="brand" class="card-brand">{{ brand }}</p>
      <h3 class="card-name">{{ item.name }}</h3>
      <p v-if="model" class="card-model">{{ model }}</p>

      <div class="card-price-row">
        <PriceDisplay :value="item.dailyPrice" unit="/天" size="md" />
        <span v-if="hasDeposit" class="card-deposit numeric">押金 ¥{{ formatAmount(item.deposit) }}</span>
      </div>

      <div class="card-foot">
        <span class="card-stock numeric" :class="{ 'is-full': !available }">
          {{ available ? `近7日可用 ${item.availableStock} 台` : '近7日租期已满' }}
        </span>
        <span class="card-link">查看详情</span>
      </div>
    </div>
  </router-link>
</template>

<script setup>
import { computed } from 'vue'
import ResourceImage from '@/components/ResourceImage.vue'
import PriceDisplay from '@/components/PriceDisplay.vue'
import FavoriteButton from '@/components/FavoriteButton.vue'

const props = defineProps({
  item: {
    type: Object,
    required: true
  }
})

const brand = computed(() => String(props.item.brand || '').trim())
const model = computed(() => {
  const value = String(props.item.model || '').trim()
  return value && value !== props.item.name ? value : ''
})
const hasDeposit = computed(() => {
  const deposit = Number(props.item.deposit)
  return Number.isFinite(deposit) && deposit > 0
})
const available = computed(() => Number(props.item.availableStock) > 0)
const alt = computed(() => [props.item.name, props.item.brand].filter(Boolean).join(' · '))

function formatAmount(value) {
  const number = Number(value)
  return Number.isFinite(number) ? number.toLocaleString('zh-CN') : '-'
}
</script>

<style scoped>
.equipment-card {
  display: flex;
  flex-direction: column;
  min-width: 0;
  border: 1px solid var(--color-line);
  background: var(--color-paper);
  color: var(--color-ink);
  text-decoration: none;
  transition:
    transform 320ms var(--ease),
    border-color 320ms var(--ease);
}

.equipment-card:hover {
  border-color: var(--color-border-strong);
  transform: translateY(-3px);
}

.card-media {
  position: relative;
  overflow: hidden;
  border-bottom: 1px solid var(--color-line);
  background-color: #ffffff;
}

.card-favorite {
  position: absolute;
  top: 10px;
  right: 10px;
  z-index: 1;
}

.card-body {
  display: flex;
  flex: 1;
  flex-direction: column;
  padding: var(--space-4) var(--space-4) var(--space-5);
}

.card-brand {
  margin: 0;
  color: var(--color-muted);
  font-size: 11px;
  letter-spacing: var(--tracking-wide);
  text-transform: uppercase;
}

.card-name {
  margin: var(--space-2) 0 0;
  color: var(--color-ink);
  font-size: 15px;
  font-weight: 500;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-model {
  margin: var(--space-1) 0 0;
  color: var(--color-muted);
  font-size: 12px;
  letter-spacing: 0.04em;
}

.card-price-row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-3);
  margin-top: var(--space-4);
}

.card-deposit {
  color: var(--color-muted);
  font-size: 12px;
  white-space: nowrap;
}

.card-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  margin-top: auto;
  padding-top: var(--space-3);
}

.card-stock {
  color: var(--color-ink-soft);
  font-size: 12px;
}

.card-stock.is-full {
  color: var(--color-danger);
}

.card-link {
  color: var(--color-muted);
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  white-space: nowrap;
  transition: color 320ms var(--ease);
}

.equipment-card:hover .card-link {
  color: var(--color-ink);
}
</style>
