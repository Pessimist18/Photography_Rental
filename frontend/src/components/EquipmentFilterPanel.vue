<template>
  <div class="filter-panel" data-testid="equipment-filter-panel">
    <section class="filter-group">
      <h2 class="group-title">商品分类</h2>
      <ul class="option-list">
        <li>
          <label class="option-row">
            <input
              type="radio"
              name="equipment-category"
              :checked="filters.categoryId === null"
              aria-label="全部分类"
              @change="emit('select-category', null)"
            />
            <span class="option-label">全部器材</span>
            <span class="option-count numeric">{{ allCount }}</span>
          </label>
        </li>
        <li v-for="category in categories" :key="category.id">
          <label class="option-row">
            <input
              type="radio"
              name="equipment-category"
              :checked="filters.categoryId === category.id"
              :aria-label="category.name"
              @change="emit('select-category', category.id)"
            />
            <span class="option-label">{{ category.name }}</span>
            <span class="option-count numeric">{{ category.count }}</span>
          </label>
        </li>
      </ul>
    </section>

    <section v-if="brandOptions.length" class="filter-group">
      <h2 class="group-title">品牌</h2>
      <ul class="option-list">
        <li v-for="option in brandOptions" :key="option.name">
          <label class="option-row">
            <input
              type="checkbox"
              :checked="filters.brands.includes(option.name)"
              :aria-label="option.name"
              @change="emit('toggle-brand', option.name)"
            />
            <span class="option-label">{{ option.name }}</span>
            <span class="option-count numeric">{{ option.count }}</span>
          </label>
        </li>
      </ul>
    </section>

    <section class="filter-group">
      <h2 class="group-title">价格范围</h2>
      <div class="price-inputs">
        <div class="price-field">
          <span class="price-prefix" aria-hidden="true">¥</span>
          <input
            v-model="priceMinInput"
            class="price-input numeric"
            type="number"
            min="0"
            step="1"
            placeholder="最低"
            aria-label="最低日租金"
            data-testid="price-min-input"
            @keyup.enter="applyPrice"
          />
        </div>
        <span class="price-separator" aria-hidden="true">—</span>
        <div class="price-field">
          <span class="price-prefix" aria-hidden="true">¥</span>
          <input
            v-model="priceMaxInput"
            class="price-input numeric"
            type="number"
            min="0"
            step="1"
            placeholder="最高"
            aria-label="最高日租金"
            data-testid="price-max-input"
            @keyup.enter="applyPrice"
          />
        </div>
      </div>
      <p class="price-hint">日租金 ¥{{ formatAmount(priceBounds.min) }} – ¥{{ formatAmount(priceBounds.max) }}</p>
      <button type="button" class="price-apply" data-testid="price-apply" @click="applyPrice">确定</button>
    </section>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'

const props = defineProps({
  filters: {
    type: Object,
    required: true
  },
  categories: {
    type: Array,
    default: () => []
  },
  brandOptions: {
    type: Array,
    default: () => []
  },
  priceBounds: {
    type: Object,
    default: () => ({ min: 0, max: 0 })
  },
  allCount: {
    type: Number,
    default: 0
  }
})

const emit = defineEmits(['select-category', 'toggle-brand', 'apply-price', 'reset'])

const priceMinInput = ref(props.filters.priceMin ?? '')
const priceMaxInput = ref(props.filters.priceMax ?? '')

watch(
  () => [props.filters.priceMin, props.filters.priceMax],
  ([min, max]) => {
    priceMinInput.value = min ?? ''
    priceMaxInput.value = max ?? ''
  }
)

function applyPrice() {
  const min = parsePrice(priceMinInput.value)
  const max = parsePrice(priceMaxInput.value)
  emit('apply-price', { min, max })
}

function parsePrice(value) {
  if (value === '' || value === null || value === undefined) return null
  const number = Number(value)
  return Number.isFinite(number) && number >= 0 ? number : null
}

function formatAmount(value) {
  const number = Number(value)
  return Number.isFinite(number) ? number.toLocaleString('zh-CN') : '-'
}
</script>

<style scoped>
.filter-panel {
  display: flex;
  flex-direction: column;
}

.filter-group {
  padding: var(--space-5) 0;
  border-bottom: 1px solid var(--color-line);
}

.filter-group:first-child {
  padding-top: 0;
}

.filter-group:last-child {
  border-bottom: 0;
  padding-bottom: 0;
}

.group-title {
  margin: 0 0 var(--space-4);
  color: var(--color-muted);
  font-size: 11px;
  font-weight: 500;
  letter-spacing: var(--tracking-wide);
  text-transform: uppercase;
}

.option-list {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
  margin: 0;
  padding: 0;
  list-style: none;
}

.option-row {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  min-height: 34px;
  cursor: pointer;
}

.option-row input[type='radio'],
.option-row input[type='checkbox'] {
  appearance: none;
  flex-shrink: 0;
  width: 14px;
  height: 14px;
  margin: 0;
  border: 1px solid var(--color-border-strong);
  background: var(--color-paper);
  cursor: pointer;
  position: relative;
}

.option-row input[type='radio'] {
  border-radius: 50%;
}

.option-row input[type='radio']:checked::after {
  content: '';
  position: absolute;
  inset: 3px;
  border-radius: 50%;
  background: var(--color-ink);
}

.option-row input[type='checkbox']:checked {
  background: var(--color-ink);
  border-color: var(--color-ink);
}

.option-row input[type='checkbox']:checked::after {
  content: '';
  position: absolute;
  left: 3px;
  top: 3px;
  width: 7px;
  height: 4px;
  border-left: 1.5px solid var(--color-paper);
  border-bottom: 1.5px solid var(--color-paper);
  transform: rotate(-45deg);
}

.option-row input:focus-visible {
  outline: 1px solid var(--color-ink);
  outline-offset: 2px;
}

.option-label {
  flex: 1;
  min-width: 0;
  color: var(--color-ink-soft);
  font-size: 13px;
  line-height: 1.5;
  transition: color 240ms var(--ease);
  overflow-wrap: anywhere;
}

.option-row:hover .option-label {
  color: var(--color-ink);
}

.option-row input:checked + .option-label {
  color: var(--color-ink);
  font-weight: 500;
}

.option-count {
  color: var(--color-muted);
  font-size: 12px;
}

.price-inputs {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.price-field {
  position: relative;
  flex: 1;
  min-width: 0;
}

.price-prefix {
  position: absolute;
  left: 8px;
  top: 50%;
  transform: translateY(-50%);
  color: var(--color-muted);
  font-size: 12px;
  pointer-events: none;
}

.price-input {
  width: 100%;
  height: 36px;
  padding: 0 6px 0 22px;
  border: 1px solid var(--color-line);
  background: var(--color-paper);
  color: var(--color-ink);
  font-size: 13px;
}

.price-input:focus {
  outline: none;
  border-color: var(--color-ink);
}

.price-separator {
  color: var(--color-muted);
  font-size: 12px;
}

.price-hint {
  margin: var(--space-3) 0 0;
  color: var(--color-muted);
  font-size: 12px;
}

.price-apply {
  margin-top: var(--space-3);
  min-height: 32px;
  padding: 0 var(--space-4);
  border: 1px solid var(--color-line);
  background: transparent;
  color: var(--color-ink);
  font-size: 12px;
  letter-spacing: 0.08em;
  cursor: pointer;
  transition: background 240ms var(--ease), color 240ms var(--ease), border-color 240ms var(--ease);
}

.price-apply:hover {
  border-color: var(--color-ink);
  background: var(--color-ink);
  color: var(--color-paper);
}
</style>
