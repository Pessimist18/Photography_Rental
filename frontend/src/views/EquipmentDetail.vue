<template>
  <AppPage>
    <template #toolbar>
      <button class="back-button" type="button" @click="router.back()">
        <span aria-hidden="true">←</span>
        返回
      </button>
    </template>

    <div class="detail-layout">
      <section v-if="loading || loadError" class="gallery-panel gallery-panel--state" aria-hidden="true">
        <div class="gallery-state"></div>
      </section>
      <EquipmentGallery
        v-else
        :images="galleryImages"
        :alt="equipmentAlt"
        :name="equipment.name || ''"
        :resource="equipment"
      />

      <AsyncSection
        :loading="loading"
        :error="loadError"
        loading-label="正在加载器材详情"
        class="detail-info"
        @retry="loadDetail"
      >
        <template #loading>
          <div class="info-skeleton" aria-hidden="true">
            <div class="skeleton-bar skeleton-eyebrow"></div>
            <div class="skeleton-bar skeleton-title"></div>
            <div class="skeleton-bar skeleton-price"></div>
            <div class="skeleton-bar skeleton-line"></div>
            <div class="skeleton-bar skeleton-line"></div>
            <div class="skeleton-bar skeleton-line short"></div>
            <div class="skeleton-bar skeleton-block"></div>
          </div>
        </template>

        <section class="info-panel">
          <p class="eyebrow">{{ brandLine }}</p>
          <div class="title-row">
            <h1 class="equipment-title">{{ equipment.name }}</h1>
            <FavoriteButton :equipment-id="equipment.id" class="title-favorite" />
          </div>

          <div class="price-row">
            <PriceDisplay :value="equipment.dailyPrice" unit="/天" size="lg" />
            <StatusTag :status="equipment.status" />
            <span v-if="depositValue > 0" class="deposit-note numeric">
              押金 ¥{{ formatAmount(equipment.deposit) }}
            </span>
          </div>

          <div v-if="hasDescription" class="description-block">
            <p class="description" :class="{ 'is-expanded': descriptionExpanded }">
              {{ equipment.description }}
            </p>
            <button
              v-if="canToggleDescription"
              type="button"
              class="text-toggle"
              @click="descriptionExpanded = !descriptionExpanded"
            >
              {{ descriptionExpanded ? '收起' : '展开全部' }}
            </button>
          </div>

          <div class="booking-section">
            <div class="booking-head">
              <h2 class="block-title">预约租赁</h2>
              <span class="booking-mode">按天计费</span>
            </div>

            <div class="rental-summary">
              <template v-if="summary.valid">
                <div class="summary-main">
                  <p class="summary-days">共 {{ summary.days }} 天</p>
                  <p class="summary-rent numeric">¥{{ formatAmount(summary.rentTotal) }}</p>
                  <p class="summary-caption">租金小计</p>
                </div>
                <dl class="summary-breakdown">
                  <div class="summary-row">
                    <dt>租金</dt>
                    <dd class="numeric">¥{{ formatAmount(summary.rentTotal) }}</dd>
                  </div>
                  <div class="summary-row">
                    <dt>押金</dt>
                    <dd class="numeric">¥{{ formatAmount(summary.depositTotal) }}</dd>
                  </div>
                  <div class="summary-row summary-row--total">
                    <dt>合计（含押金）</dt>
                    <dd class="numeric">¥{{ formatAmount(summary.total) }}</dd>
                  </div>
                </dl>
              </template>
              <p v-else class="summary-empty">{{ summaryHint }}</p>
            </div>

            <div class="quantity-row">
              <span class="quantity-label">数量</span>
              <div class="quantity-stepper" role="group" aria-label="预约数量">
                <button
                  type="button"
                  class="stepper-button"
                  aria-label="减少数量"
                  :disabled="!canDecreaseQuantity"
                  @click="changeQuantity(-1)"
                >
                  −
                </button>
                <span class="quantity-value numeric" data-testid="booking-quantity">{{ form.quantity }}</span>
                <button
                  type="button"
                  class="stepper-button"
                  aria-label="增加数量"
                  :disabled="!canIncreaseQuantity"
                  @click="changeQuantity(1)"
                >
                  +
                </button>
              </div>
              <span class="quantity-hint numeric">最多 {{ maxQuantity }} 台</span>
            </div>

            <div class="calendar-wrap">
              <BookingCalendar
                :equipment-id="equipment.id"
                :active="isOnSale"
                :disabled="!canBook"
                :start-date="form.startDate"
                :end-date="form.endDate"
                :start-clock="form.startClock"
                :end-clock="form.endClock"
                @update:start-date="form.startDate = $event"
                @update:end-date="form.endDate = $event"
                @update:start-clock="form.startClock = $event"
                @update:end-clock="form.endClock = $event"
                @range-invalid-change="rangeHasUnavailable = $event"
              />
            </div>

            <div class="remark-field">
              <el-input
                v-model="form.remark"
                placeholder="备注（选填）"
                maxlength="200"
                clearable
              />
            </div>

            <el-button
              type="primary"
              size="large"
              :loading="submitting"
              :disabled="!canSubmit"
              class="submit-button"
              @click="handleCreateOrder"
            >
              立即预约
            </el-button>
            <p v-if="!canBook" class="booking-hint">
              该器材当前不可预约
              <button
                v-if="form.startDate || form.endDate"
                type="button"
                class="text-toggle booking-reset"
                @click="clearSelection"
              >
                重新选择日期
              </button>
            </p>
          </div>
        </section>
      </AsyncSection>
    </div>

    <section
      v-if="!loading && !loadError && showSpecs"
      class="specs-section"
      data-testid="equipment-specs"
    >
      <header class="specs-head">
        <p class="eyebrow">SPECIFICATIONS</p>
        <h2 class="specs-title">规格参数</h2>
      </header>

      <dl v-if="specIsCompact" class="specs-compact">
        <div v-for="item in structuredSpecs" :key="item.label" class="specs-compact-item">
          <dt>{{ item.label }}</dt>
          <dd>{{ item.text }}</dd>
        </div>
      </dl>

      <div v-else class="specs-grid" :class="{ 'specs-grid--single': !showSpecImage }">
        <ul class="spec-list">
          <li
            v-for="(item, index) in specListItems"
            :key="`${item.key}-${index}`"
            class="spec-item"
          >
            {{ item.text }}
          </li>
        </ul>
        <div v-if="showSpecImage" class="spec-image">
          <ResourceImage
            :images="specImage"
            :alt="equipmentAlt"
            variant="equipment"
            :resource="equipment"
            ratio="4 / 3"
            fit="contain"
          />
        </div>
      </div>
    </section>
  </AppPage>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getEquipmentDetail, createOrder, getCategoryList } from '@/api'
import { getResponseMessage, shouldShowError } from '@/api/requestError'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import AppPage from '@/components/AppPage.vue'
import AsyncSection from '@/components/AsyncSection.vue'
import ResourceImage from '@/components/ResourceImage.vue'
import PriceDisplay from '@/components/PriceDisplay.vue'
import StatusTag from '@/components/StatusTag.vue'
import FavoriteButton from '@/components/FavoriteButton.vue'
import EquipmentGallery from '@/components/EquipmentGallery.vue'
import BookingCalendar from '@/components/BookingCalendar.vue'
import { parseImageList } from '@/assets/images'
import {
  DEFAULT_START_CLOCK,
  DEFAULT_END_CLOCK,
  EQUIPMENT_STATUS_LABELS,
  buildDateTime,
  computeRentalSummary,
  formatAmount
} from '@/utils/rentalCalendar'

const userStore = useUserStore()
const router = useRouter()
const route = useRoute()
const loading = ref(true)
const submitting = ref(false)
const equipment = ref({})
const categoryNames = ref({})
const loadError = ref(null)
const rangeHasUnavailable = ref(false)
const descriptionExpanded = ref(false)
let bookingRequestId = createRequestId()
let availabilityLookupSeq = 0

const galleryImages = computed(() => parseImageList(equipment.value.images))
const equipmentAlt = computed(() => {
  const category = categoryNames.value[equipment.value.categoryId] || ''
  return [equipment.value.name, category].filter(Boolean).join(' · ')
})

const form = reactive({
  startDate: '',
  endDate: '',
  startClock: DEFAULT_START_CLOCK,
  endClock: DEFAULT_END_CLOCK,
  quantity: 1,
  remark: ''
})

const startTime = computed(() => buildDateTime(form.startDate, form.startClock))
const endTime = computed(() => buildDateTime(form.endDate, form.endClock))

const brandLine = computed(() => {
  const brand = String(equipment.value.brand || '').trim()
  const model = String(equipment.value.model || '').trim()
  if (!brand && !model) return '器材租赁'
  return [brand || '器材租赁', model].filter(Boolean).join(' · ')
})

const depositValue = computed(() => {
  const value = Number(equipment.value.deposit)
  return Number.isFinite(value) && value > 0 ? value : 0
})

const descriptionLines = computed(() => String(equipment.value.description || '')
  .split(/\r?\n/)
  .map(line => line.trim())
  .filter(Boolean))
const hasDescription = computed(() => descriptionLines.value.length > 0)
const canToggleDescription = computed(() => (
  descriptionLines.value.length > 1 || String(equipment.value.description || '').length > 80
))

const isOnSale = computed(() => equipment.value.status === 'ON_SALE')
const availableStockNumber = computed(() => {
  const value = Number(equipment.value.availableStock)
  return Number.isFinite(value) && value > 0 ? Math.floor(value) : 0
})
const canBook = computed(() => isOnSale.value && availableStockNumber.value > 0)
const maxQuantity = computed(() => (canBook.value ? Math.max(1, availableStockNumber.value) : 1))
const canDecreaseQuantity = computed(() => canBook.value && form.quantity > 1)
const canIncreaseQuantity = computed(() => canBook.value && form.quantity < maxQuantity.value)
const canSubmit = computed(() => canBook.value && !rangeHasUnavailable.value)

const summary = computed(() => computeRentalSummary({
  startDate: form.startDate,
  endDate: form.endDate,
  dailyPrice: equipment.value.dailyPrice,
  deposit: equipment.value.deposit,
  quantity: form.quantity
}))
const summaryHint = computed(() => (
  form.startDate && !form.endDate
    ? '已选 1 天，请选择结束日期'
    : '选择起止日期后显示租金'
))

const categoryName = computed(() => categoryNames.value[equipment.value.categoryId] || '')
const statusLabel = computed(() => EQUIPMENT_STATUS_LABELS[equipment.value.status] || '')
const stockCount = computed(() => {
  const raw = equipment.value.capacityStock ?? equipment.value.stock
  const number = Number(raw)
  return Number.isFinite(number) && number > 0 ? Math.floor(number) : null
})

const structuredSpecs = computed(() => {
  const item = equipment.value
  const specs = []
  const brand = String(item.brand || '').trim()
  if (brand) specs.push({ label: '品牌', text: brand })
  const model = String(item.model || '').trim()
  if (model) specs.push({ label: '型号', text: model })
  if (categoryName.value) specs.push({ label: '分类', text: categoryName.value })
  const dailyPrice = Number(item.dailyPrice)
  if (Number.isFinite(dailyPrice) && dailyPrice > 0) {
    specs.push({ label: '日租金', text: `¥${formatAmount(dailyPrice)}/天` })
  }
  if (depositValue.value > 0) specs.push({ label: '押金', text: `¥${formatAmount(item.deposit)}` })
  if (stockCount.value !== null) specs.push({ label: '库存', text: `${stockCount.value} 台` })
  if (item.id != null) specs.push({ label: '租赁方式', text: '按天计费' })
  if (statusLabel.value) specs.push({ label: '状态', text: statusLabel.value })
  return specs
})

const specListItems = computed(() => [
  ...descriptionLines.value.map((line, index) => ({ key: `desc-${index}`, text: line })),
  ...structuredSpecs.value.map(item => ({ key: item.label, text: `${item.label}：${item.text}` }))
])
const specIsCompact = computed(() => (
  descriptionLines.value.length === 0 && structuredSpecs.value.length < 3
))
const showSpecs = computed(() => specListItems.value.length > 0)
const showSpecImage = computed(() => !specIsCompact.value && galleryImages.value.length > 0)
const specImage = computed(() => galleryImages.value[1] || galleryImages.value[0] || '')

function createRequestId() {
  const uuid = globalThis.crypto?.randomUUID?.()
  if (uuid) return uuid.replaceAll('-', '')
  return `${Date.now().toString(16)}${Math.random().toString(16).slice(2)}`.padEnd(32, '0').slice(0, 32)
}

function changeQuantity(delta) {
  if (!canBook.value) return
  const next = Math.min(maxQuantity.value, Math.max(1, form.quantity + delta))
  if (next !== form.quantity) form.quantity = next
}

async function clearSelection() {
  form.startDate = ''
  form.endDate = ''
  form.startClock = DEFAULT_START_CLOCK
  form.endClock = DEFAULT_END_CLOCK
  form.quantity = 1
  rangeHasUnavailable.value = false
  availabilityLookupSeq += 1
  try {
    const res = await getEquipmentDetail(route.params.id)
    equipment.value = res.data || equipment.value
  } catch {
    // 仅用于清除区间后恢复默认可用量展示，失败时保持当前数据。
  }
}

async function handleCreateOrder() {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录后再预约')
    router.push('/login')
    return
  }
  if (!form.startDate || !form.endDate) {
    ElMessage.warning('请选择租赁日期')
    return
  }
  if (rangeHasUnavailable.value) {
    ElMessage.warning('所选区间含不可租日期，请重新选择')
    return
  }
  if (!startTime.value || !endTime.value) {
    ElMessage.warning('请选择租赁时间')
    return
  }
  if (startTime.value >= endTime.value) {
    ElMessage.warning('开始时间必须早于结束时间')
    return
  }
  submitting.value = true
  try {
    await createOrder({
      startTime: startTime.value,
      endTime: endTime.value,
      remark: form.remark,
      requestId: bookingRequestId,
      items: [{
        resourceType: 'EQUIPMENT',
        resourceId: equipment.value.id,
        quantity: form.quantity
      }]
    })
    ElMessage.success('预约成功')
    router.push('/orders')
  } catch (e) {
    if (shouldShowError(e)) {
      ElMessage.error(getResponseMessage(e, '预约失败，请重试'))
    }
  } finally {
    submitting.value = false
  }
}

async function loadAvailability() {
  const id = route.params.id
  if (!id || !startTime.value || !endTime.value || startTime.value >= endTime.value) return
  const seq = ++availabilityLookupSeq
  try {
    const res = await getEquipmentDetail(id, {
      startTime: startTime.value,
      endTime: endTime.value
    })
    if (seq !== availabilityLookupSeq) return
    equipment.value = res.data || equipment.value
    const max = Math.max(1, Number(equipment.value.availableStock || 0))
    if (form.quantity > max) {
      form.quantity = max
    }
  } catch {
    // 提交时服务端仍会做最终库存校验；这里只影响展示数量。
  }
}

async function loadDetail() {
  const id = route.params.id
  if (!id) return
  loading.value = true
  loadError.value = null
  availabilityLookupSeq += 1
  bookingRequestId = createRequestId()
  form.startDate = ''
  form.endDate = ''
  form.startClock = DEFAULT_START_CLOCK
  form.endClock = DEFAULT_END_CLOCK
  form.quantity = 1
  form.remark = ''
  rangeHasUnavailable.value = false
  descriptionExpanded.value = false
  try {
    if (!Object.keys(categoryNames.value).length) {
      loadCategoryNames()
    }
    const res = await getEquipmentDetail(id)
    equipment.value = res.data || {}
  } catch (error) {
    loadError.value = error
  } finally {
    loading.value = false
  }
}

async function loadCategoryNames() {
  try {
    const response = await getCategoryList()
    categoryNames.value = Object.fromEntries(
      (response?.data || []).map(category => [category.id, category.name])
    )
  } catch {
    categoryNames.value = {}
  }
}

watch(() => route.params.id, loadDetail, { immediate: true })
watch([startTime, endTime], ([nextStart, nextEnd]) => {
  bookingRequestId = createRequestId()
  if (nextStart && nextEnd && nextStart < nextEnd) {
    loadAvailability()
  }
})
watch(() => form.quantity, () => {
  bookingRequestId = createRequestId()
})
watch(() => form.remark, () => {
  bookingRequestId = createRequestId()
})
</script>

<style scoped>
.back-button {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: 44px;
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--color-muted);
  font-size: 13px;
  letter-spacing: 0.08em;
  cursor: pointer;
  transition: color 300ms var(--ease);
}

.back-button:hover {
  color: var(--color-ink);
}

.detail-layout {
  display: grid;
  grid-template-columns: minmax(0, 5fr) minmax(0, 6fr);
  gap: clamp(32px, 4vw, 72px);
  align-items: start;
}

.gallery-panel--state {
  min-width: 0;
  overflow: hidden;
  background-color: #ffffff;
}

.gallery-state {
  width: 100%;
  aspect-ratio: 4 / 5;
  background-color: #ffffff;
}

.detail-info {
  min-width: 0;
}

.info-skeleton {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  width: 100%;
  max-width: 560px;
  padding: var(--space-2) 0;
}

.skeleton-bar {
  background: var(--color-surface-deep);
}

.skeleton-eyebrow {
  width: 32%;
  height: 10px;
}

.skeleton-title {
  width: 78%;
  height: 34px;
}

.skeleton-price {
  width: 44%;
  height: 28px;
}

.skeleton-line {
  width: 100%;
  height: 12px;
}

.skeleton-line.short {
  width: 62%;
}

.skeleton-block {
  width: 100%;
  height: 280px;
  margin-top: var(--space-4);
}

.info-panel {
  min-width: 0;
}

.eyebrow {
  margin: 0;
}

.title-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-4);
}

.title-favorite {
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  min-height: 32px;
  margin-top: var(--space-3);
}

.equipment-title {
  margin: var(--space-3) 0 0;
  color: var(--color-ink);
  font-size: clamp(26px, 3.2vw, 38px);
  font-weight: 400;
  line-height: var(--leading-tight);
}

.price-row {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: var(--space-4);
  margin-top: var(--space-5);
}

.deposit-note {
  color: var(--color-muted);
  font-size: 13px;
  letter-spacing: 0.02em;
}

.description-block {
  margin-top: var(--space-5);
}

.description {
  margin: 0;
  color: var(--color-ink-soft);
  font-size: 15px;
  line-height: 1.9;
  white-space: pre-line;
  overflow-wrap: anywhere;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.description.is-expanded {
  display: block;
  -webkit-line-clamp: unset;
  overflow: visible;
}

.text-toggle {
  margin-top: var(--space-2);
  padding: 4px 0 2px;
  border: 0;
  border-bottom: 1px solid var(--color-line);
  background: transparent;
  color: var(--color-ink);
  font-size: 12px;
  letter-spacing: 0.08em;
  cursor: pointer;
  transition: border-color 240ms var(--ease);
}

.text-toggle:hover {
  border-color: var(--color-ink);
}

.booking-section {
  margin-top: var(--space-8);
  padding-top: var(--space-6);
  border-top: 1px solid var(--color-line);
}

.booking-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-4);
  margin-bottom: var(--space-4);
}

.block-title {
  margin: 0;
  color: var(--color-ink);
  font-size: 16px;
  font-weight: 500;
  letter-spacing: 0.04em;
}

.booking-mode {
  color: var(--color-muted);
  font-size: 11px;
  letter-spacing: var(--tracking-wide);
}

.rental-summary {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--space-4) var(--space-6);
  padding-bottom: var(--space-4);
  border-bottom: 1px solid var(--color-line);
}

.summary-main {
  min-width: 0;
}

.summary-days {
  margin: 0;
  color: var(--color-muted);
  font-size: 12px;
  letter-spacing: 0.04em;
}

.summary-rent {
  margin: var(--space-1) 0 0;
  color: var(--color-ink);
  font-size: clamp(26px, 2.6vw, 34px);
  font-weight: 500;
  line-height: 1.1;
}

.summary-caption {
  margin: var(--space-1) 0 0;
  color: var(--color-muted);
  font-size: 11px;
  letter-spacing: var(--tracking-wide);
}

.summary-breakdown {
  min-width: 200px;
  margin: 0;
}

.summary-row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-4);
  padding: 2px 0;
  font-size: 12px;
}

.summary-row dt {
  color: var(--color-muted);
}

.summary-row dd {
  margin: 0;
  color: var(--color-ink-soft);
}

.summary-row--total {
  margin-top: var(--space-1);
  padding-top: var(--space-2);
  border-top: 1px solid var(--color-line);
}

.summary-row--total dt {
  color: var(--color-ink);
}

.summary-row--total dd {
  color: var(--color-ink);
  font-size: 14px;
  font-weight: 500;
}

.summary-empty {
  margin: 0;
  color: var(--color-muted);
  font-size: 13px;
  line-height: 1.8;
}

.quantity-row {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin-top: var(--space-5);
}

.quantity-label {
  color: var(--color-muted);
  font-size: 11px;
  letter-spacing: var(--tracking-wide);
}

.quantity-stepper {
  display: inline-flex;
  align-items: stretch;
  border: 1px solid var(--color-line);
  background: var(--color-paper);
}

.stepper-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 36px;
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--color-ink);
  font-size: 16px;
  cursor: pointer;
  transition:
    background-color 240ms var(--ease),
    color 240ms var(--ease);
}

.stepper-button:hover:not(:disabled) {
  background: var(--color-ink);
  color: var(--color-paper);
}

.stepper-button:disabled {
  color: var(--color-muted);
  opacity: 0.4;
  cursor: not-allowed;
}

.quantity-value {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 42px;
  height: 36px;
  border-left: 1px solid var(--color-line);
  border-right: 1px solid var(--color-line);
  color: var(--color-ink);
  font-size: 14px;
}

.quantity-hint {
  margin-left: auto;
  color: var(--color-muted);
  font-size: 12px;
}

.calendar-wrap {
  margin-top: var(--space-5);
}

.remark-field {
  margin-top: var(--space-5);
}

.submit-button {
  width: 100%;
  min-width: 220px;
  margin-top: var(--space-4);
}

.booking-hint {
  margin: var(--space-3) 0 0;
  color: var(--color-muted);
  font-size: 13px;
}

.booking-reset {
  margin-left: var(--space-2);
  vertical-align: baseline;
}

.specs-section {
  margin-top: clamp(56px, 8vw, 96px);
  padding-top: clamp(32px, 4vw, 56px);
  border-top: 1px solid var(--color-line);
}

.specs-head {
  margin-bottom: var(--space-6);
}

.specs-title {
  margin: var(--space-2) 0 0;
  color: var(--color-ink);
  font-size: 16px;
  font-weight: 500;
  letter-spacing: 0.04em;
}

.specs-grid {
  display: grid;
  grid-template-columns: minmax(0, 7fr) minmax(0, 5fr);
  gap: clamp(32px, 5vw, 72px);
  align-items: start;
}

.specs-grid--single {
  grid-template-columns: minmax(0, 1fr);
}

.spec-list {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  margin: 0;
  padding: 0;
  list-style: none;
}

.spec-item {
  position: relative;
  padding-left: var(--space-4);
  color: var(--color-ink-soft);
  font-size: 15px;
  line-height: 1.9;
  overflow-wrap: anywhere;
}

.spec-item::before {
  content: "";
  position: absolute;
  left: 0;
  top: 0.86em;
  width: 6px;
  height: 1px;
  background: var(--color-ink);
}

.spec-image {
  min-width: 0;
  background-color: #ffffff;
}

.specs-compact {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  margin: 0;
  border-top: 1px solid var(--color-line);
  border-bottom: 1px solid var(--color-line);
}

.specs-compact-item {
  min-width: 0;
  padding: var(--space-4) var(--space-4) var(--space-4) 0;
  border-right: 1px solid var(--color-line);
}

.specs-compact-item + .specs-compact-item {
  padding-left: var(--space-4);
}

.specs-compact-item:last-child {
  border-right: 0;
}

.specs-compact-item dt {
  color: var(--color-muted);
  font-size: 11px;
  letter-spacing: var(--tracking-wide);
}

.specs-compact-item dd {
  margin: var(--space-1) 0 0;
  color: var(--color-ink);
  font-size: 14px;
  overflow-wrap: anywhere;
}
</style>
