<template>
  <AppPage>
    <template #toolbar>
      <button class="back-button" type="button" @click="router.back()">
        <span aria-hidden="true">←</span>
        返回
      </button>
    </template>

    <div class="detail-layout">
      <section class="gallery-panel">
        <div v-if="loading || loadError" class="gallery-state" aria-hidden="true"></div>
        <ResourceImage
          v-else
          :images="activeImage"
          :alt="equipmentAlt"
          variant="equipment"
          :resource="equipment"
          ratio="4 / 5"
          fit="contain"
          priority
        />
        <div v-if="!loading && !loadError && galleryImages.length > 1" class="thumbnail-grid">
          <button
            v-for="(image, index) in galleryImages"
            :key="image"
            type="button"
            class="thumbnail"
            :class="{ active: image === activeImage }"
            :aria-label="`查看${equipment.name}图片 ${index + 1}`"
            @click="activeImage = image"
          >
            <img
              :src="toWhiteEquipmentImage(image, true)"
              alt=""
              loading="lazy"
              decoding="async"
              width="240"
              height="300"
            />
          </button>
        </div>
      </section>

      <AsyncSection
        :loading="loading"
        :error="loadError"
        loading-label="正在加载器材详情"
        @retry="loadDetail"
      >
        <section class="info-panel">
          <p class="eyebrow">{{ equipment.brand || '器材租赁' }}<template v-if="equipment.model"> · {{ equipment.model }}</template></p>
          <h1 class="equipment-title">{{ equipment.name }}</h1>

          <div class="price-row">
            <PriceDisplay :value="equipment.dailyPrice" unit="/天" size="lg" />
            <StatusTag :status="equipment.status" />
          </div>

          <dl class="facts-list">
            <div class="fact-row">
              <dt>押金</dt>
              <dd class="numeric">¥{{ equipment.deposit ?? '-' }}</dd>
            </div>
            <div class="fact-row">
              <dt>可用库存</dt>
              <dd class="numeric">{{ equipment.availableStock ?? '-' }} 台</dd>
            </div>
            <div class="fact-row">
              <dt>统计租期</dt>
              <dd>{{ stockPeriodText }}</dd>
            </div>
            <div class="fact-row">
              <dt>租赁方式</dt>
              <dd>按天计费</dd>
            </div>
          </dl>

          <div v-if="equipment.description" class="description-block">
            <h2 class="block-title">器材描述</h2>
            <p class="description">{{ equipment.description }}</p>
          </div>

          <div class="booking-section">
            <h2 class="block-title">预约租赁</h2>
            <el-form :model="form" label-position="top" class="booking-form">
              <div class="date-grid">
                <el-form-item label="开始时间">
                  <el-date-picker
                    v-model="form.startTime"
                    type="datetime"
                    placeholder="选择开始时间"
                    format="YYYY-MM-DD HH:mm"
                    value-format="YYYY-MM-DD HH:mm:ss"
                    :disabled-date="disablePastDate"
                    class="full-width"
                  />
                </el-form-item>
                <el-form-item label="结束时间">
                  <el-date-picker
                    v-model="form.endTime"
                    type="datetime"
                    placeholder="选择结束时间"
                    format="YYYY-MM-DD HH:mm"
                    value-format="YYYY-MM-DD HH:mm:ss"
                    :disabled-date="disablePastDate"
                    class="full-width"
                  />
                </el-form-item>
              </div>
              <div class="field-grid">
                <el-form-item label="数量">
                  <el-input-number
                    v-model="form.quantity"
                    :min="1"
                    :max="equipment.availableStock || 1"
                  />
                </el-form-item>
                <el-form-item label="备注">
                  <el-input
                    v-model="form.remark"
                    type="textarea"
                    placeholder="选填"
                    :rows="2"
                  />
                </el-form-item>
              </div>
              <el-button
                type="primary"
                size="large"
                :loading="submitting"
                :disabled="!canBook"
                class="submit-button"
                @click="handleCreateOrder"
              >
                立即预约
              </el-button>
              <p v-if="!canBook" class="booking-hint">该器材当前不可预约</p>
            </el-form>
          </div>
        </section>
      </AsyncSection>
    </div>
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
import { parseImageList } from '@/assets/images'
import { toWhiteEquipmentImage } from '@/utils/equipmentImages'
import PriceDisplay from '@/components/PriceDisplay.vue'
import StatusTag from '@/components/StatusTag.vue'

const userStore = useUserStore()
const router = useRouter()
const route = useRoute()
const loading = ref(true)
const submitting = ref(false)
const equipment = ref({})
const categoryNames = ref({})
const loadError = ref(null)
const activeImage = ref('')
let bookingRequestId = createRequestId()

const galleryImages = computed(() => parseImageList(equipment.value.images))
const equipmentAlt = computed(() => {
  const category = categoryNames.value[equipment.value.categoryId] || ''
  return [equipment.value.name, category].filter(Boolean).join(' · ')
})

const form = reactive({
  startTime: null,
  endTime: null,
  quantity: 1,
  remark: ''
})

const canBook = computed(() => (
  equipment.value.status === 'ON_SALE' && Number(equipment.value.availableStock) > 0
))

const stockPeriodText = computed(() => {
  if (!equipment.value.stockPeriodStart || !equipment.value.stockPeriodEnd) return '未来 7 天'
  return `${formatPeriod(equipment.value.stockPeriodStart)} 至 ${formatPeriod(equipment.value.stockPeriodEnd)}`
})

function disablePastDate(date) {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  return date.getTime() < today.getTime()
}

function createRequestId() {
  const uuid = globalThis.crypto?.randomUUID?.()
  if (uuid) return uuid.replaceAll('-', '')
  return `${Date.now().toString(16)}${Math.random().toString(16).slice(2)}`.padEnd(32, '0').slice(0, 32)
}

function formatPeriod(value) {
  return String(value).slice(0, 16).replace('T', ' ')
}

async function handleCreateOrder() {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录后再预约')
    router.push('/login')
    return
  }
  if (!form.startTime || !form.endTime) {
    ElMessage.warning('请选择租赁时间')
    return
  }
  if (form.startTime >= form.endTime) {
    ElMessage.warning('开始时间必须早于结束时间')
    return
  }
  submitting.value = true
  try {
    await createOrder({
      startTime: form.startTime,
      endTime: form.endTime,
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
  if (!id || !form.startTime || !form.endTime || form.startTime >= form.endTime) return
  try {
    const res = await getEquipmentDetail(id, {
      startTime: form.startTime,
      endTime: form.endTime
    })
    equipment.value = res.data || equipment.value
    if (form.quantity > Number(equipment.value.availableStock || 0)) {
      form.quantity = Math.max(1, Number(equipment.value.availableStock || 1))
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
  bookingRequestId = createRequestId()
  form.startTime = null
  form.endTime = null
  form.quantity = 1
  form.remark = ''
  try {
    if (!Object.keys(categoryNames.value).length) {
      loadCategoryNames()
    }
    const res = await getEquipmentDetail(id)
    equipment.value = res.data || {}
    activeImage.value = parseImageList(equipment.value.images)[0] || ''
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
watch([() => form.startTime, () => form.endTime], () => {
  bookingRequestId = createRequestId()
  loadAvailability()
})
watch(() => form.quantity, () => {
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
  grid-template-columns: minmax(320px, 460px) minmax(0, 1fr);
  gap: clamp(40px, 6vw, 96px);
  align-items: start;
}

.gallery-panel {
  min-width: 0;
  overflow: hidden;
  background-color: #ffffff;
}

.gallery-state {
  width: 100%;
  aspect-ratio: 4 / 5;
  background-color: #ffffff;
}

.thumbnail-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-top: 12px;
}

.thumbnail {
  padding: 0;
  border: 1px solid var(--color-line);
  background-color: #ffffff;
  cursor: pointer;
}

.thumbnail.active {
  border-color: var(--color-ink);
}

.thumbnail img {
  display: block;
  width: 100%;
  aspect-ratio: 4 / 5;
  object-fit: contain;
  object-position: center center;
  filter: none;
}

.info-panel {
  min-width: 0;
}

.eyebrow {
  margin: 0;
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
  align-items: baseline;
  gap: var(--space-4);
  margin-top: var(--space-5);
}

.facts-list {
  margin: var(--space-8) 0 0;
  border-top: 1px solid var(--color-line);
}

.fact-row {
  display: grid;
  grid-template-columns: 120px minmax(0, 1fr);
  gap: var(--space-4);
  padding-block: var(--space-3);
  border-bottom: 1px solid var(--color-line);
}

.fact-row dt {
  color: var(--color-muted);
  font-size: 13px;
}

.fact-row dd {
  margin: 0;
  color: var(--color-ink);
  font-size: 14px;
}

.fact-row dd {
  word-break: break-word;
}

.description-block {
  margin-top: var(--space-8);
}

.block-title {
  margin: 0 0 var(--space-4);
  color: var(--color-ink);
  font-size: 16px;
  font-weight: 500;
  letter-spacing: 0.04em;
}

.description {
  margin: 0;
  color: var(--color-ink-soft);
  font-size: 15px;
  line-height: 1.9;
}

.booking-section {
  margin-top: var(--space-8);
  padding-top: var(--space-6);
  border-top: 1px solid var(--color-line);
}

.booking-form {
  max-width: 640px;
}

.date-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
}

.field-grid {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr);
  gap: var(--space-4);
  align-items: start;
}

.full-width {
  width: 100%;
}

.submit-button {
  min-width: 220px;
}

.booking-hint {
  margin: var(--space-3) 0 0;
  color: var(--color-muted);
  font-size: 13px;
}

@media (max-width: 900px) {
  .detail-layout {
    grid-template-columns: 1fr;
    gap: var(--space-8);
  }
}

@media (max-width: 680px) {
  .date-grid,
  .field-grid {
    grid-template-columns: 1fr;
  }

  .submit-button {
    width: 100%;
  }
}
</style>
