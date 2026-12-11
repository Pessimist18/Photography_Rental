<template>
  <AppPage>
    <template #toolbar>
      <button class="back-button" type="button" @click="router.back()">
        <span aria-hidden="true">←</span>
        返回
      </button>
    </template>

    <AsyncSection
      :loading="loading"
      :error="loadError"
      loading-label="正在加载服务详情"
      @retry="loadData"
    >
      <div class="detail-layout">
        <section class="portrait-panel">
          <div class="portrait-frame">
            <ResourceImage
              :images="person.avatar"
              :alt="`${config.label} ${person.name}`"
              :variant="config.resourceType === 'MAKEUP_ARTIST' ? 'makeup' : 'photographer'"
              :resource="{ resourceType: config.resourceType, id: person.id }"
              ratio="4 / 5"
              priority
            />
          </div>
          <p class="portrait-role">{{ config.label }}</p>
        </section>

        <section class="info-panel">
          <p class="eyebrow">专业服务</p>
          <h1 class="person-name">{{ person.name }}</h1>
          <p class="description">{{ person.description || `专业${config.label}服务` }}</p>

          <dl class="service-facts">
            <div class="fact-row">
              <dt>日服务费</dt>
              <dd><PriceDisplay :value="person.dailyPrice" unit="/天" size="md" /></dd>
            </div>
            <div class="fact-row">
              <dt>服务押金</dt>
              <dd><PriceDisplay :value="person.deposit" size="md" /></dd>
            </div>
            <div class="fact-row">
              <dt>预约状态</dt>
              <dd><StatusTag :status="person.status" /></dd>
            </div>
            <div class="fact-row">
              <dt>预约规则</dt>
              <dd>单一档期</dd>
            </div>
          </dl>

          <section class="work-section" aria-label="服务现场">
            <div class="section-heading">
              <h2>服务现场</h2>
            </div>
            <div class="work-grid">
              <ResourceImage
                v-for="(work, index) in workImages"
                :key="work.src || index"
                :images="work.src"
                :alt="work.alt"
                :variant="config.resourceType === 'MAKEUP_ARTIST' ? 'makeup' : 'photographer'"
                :resource="{ resourceType: config.resourceType, id: person.id }"
                ratio="4 / 5"
              />
            </div>
          </section>

          <div class="booking-section">
            <div class="section-heading">
              <h2>预约档期</h2>
              <span v-if="estimatedAmount !== null" class="estimate numeric">
                预计 ¥{{ formatPrice(estimatedAmount) }}
              </span>
            </div>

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
              <el-form-item label="备注">
                <el-input
                  v-model="form.remark"
                  type="textarea"
                  placeholder="选填"
                  :rows="3"
                />
              </el-form-item>
              <el-button
                type="primary"
                size="large"
                :loading="submitting"
                :disabled="person.status !== 'AVAILABLE'"
                class="submit-button"
                @click="handleCreateOrder"
              >
                提交预约
              </el-button>
            </el-form>
          </div>
        </section>
      </div>
    </AsyncSection>
  </AppPage>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { createOrder } from '@/api'
import { getResponseMessage, shouldShowError } from '@/api/requestError'
import { useUserStore } from '@/store/user'
import { getPersonnelConfig } from '@/utils/personnel'
import { ElMessage } from 'element-plus'
import AppPage from '@/components/AppPage.vue'
import AsyncSection from '@/components/AsyncSection.vue'
import ResourceImage from '@/components/ResourceImage.vue'
import { getPersonnelFallback, parseImageList } from '@/assets/images'
import PriceDisplay from '@/components/PriceDisplay.vue'
import StatusTag from '@/components/StatusTag.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const config = computed(() => getPersonnelConfig(route.meta.resourceType))
const loading = ref(true)
const submitting = ref(false)
const person = ref({})
const loadError = ref(null)

const workImages = computed(() => {
  const uploadedWorks = parseImageList(person.value.works)
  if (uploadedWorks.length) {
    return uploadedWorks.slice(0, 2).map((src, index) => ({
      src,
      alt: `${person.value.name}的服务现场 ${index + 1}`
    }))
  }
  const fallback = getPersonnelFallback(config.value.resourceType, 'work', person.value.id)
  return [{
    ...fallback,
    alt: config.value.resourceType === 'MAKEUP_ARTIST'
      ? '化妆师为模特上妆的黑白工作照'
      : `${config.label}现场工作照`
  }]
})

const form = reactive({
  startTime: null,
  endTime: null,
  remark: ''
})

const estimatedDays = computed(() => {
  if (!form.startTime || !form.endTime) return 0
  const start = new Date(form.startTime)
  const end = new Date(form.endTime)
  if (start >= end) return 0
  return Math.floor((end - start) / 86400000) + 1
})

const estimatedAmount = computed(() => {
  if (!estimatedDays.value) return null
  return estimatedDays.value * Number(person.value.dailyPrice || 0)
})

function formatPrice(value) {
  return Number(value || 0).toFixed(2)
}

function disablePastDate(date) {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  return date.getTime() < today.getTime()
}

async function loadData() {
  const id = route.params.id
  if (!id) return
  loading.value = true
  loadError.value = null
  try {
    const res = await config.value.getDetail(id)
    person.value = res.data || {}
  } catch (error) {
    loadError.value = error
  } finally {
    loading.value = false
  }
}

async function handleCreateOrder() {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录后再预约')
    router.push('/login')
    return
  }
  if (!form.startTime || !form.endTime) {
    ElMessage.warning('请选择预约时间')
    return
  }
  if (new Date(form.startTime) >= new Date(form.endTime)) {
    ElMessage.warning('开始时间必须早于结束时间')
    return
  }

  submitting.value = true
  try {
    await createOrder({
      startTime: form.startTime,
      endTime: form.endTime,
      remark: form.remark,
      items: [{
        resourceType: config.value.resourceType,
        resourceId: person.value.id,
        quantity: 1
      }]
    })
    ElMessage.success('预约成功')
    router.push('/orders')
  } catch (error) {
    if (shouldShowError(error)) {
      ElMessage.error(getResponseMessage(error, '预约失败，请重试'))
    }
  } finally {
    submitting.value = false
  }
}

watch(() => route.fullPath, () => {
  loadData()
})

onMounted(loadData)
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
  grid-template-columns: minmax(280px, 420px) minmax(0, 1fr);
  gap: clamp(40px, 6vw, 96px);
  align-items: start;
}

.portrait-panel {
  min-width: 0;
}

.portrait-frame {
  overflow: hidden;
  border-radius: 999px 999px 0 0;
  background: var(--color-surface-deep);
}

.portrait-frame :deep(img) {
  filter: grayscale(0.85);
}

.portrait-role {
  margin: var(--space-3) 0 0;
  color: var(--color-muted);
  font-size: 11px;
  letter-spacing: var(--tracking-wide);
  text-transform: uppercase;
  text-align: center;
}

.info-panel {
  min-width: 0;
}

.eyebrow {
  margin: 0;
}

.person-name {
  margin: var(--space-3) 0 0;
  color: var(--color-ink);
  font-size: clamp(26px, 3.2vw, 38px);
  font-weight: 400;
  line-height: var(--leading-tight);
}

.description {
  margin: var(--space-4) 0 0;
  color: var(--color-ink-soft);
  font-size: 15px;
  line-height: 1.9;
}

.service-facts {
  margin: var(--space-8) 0;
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

.booking-section {
  padding-top: var(--space-5);
  border-top: 1px solid var(--color-line);
}

.work-section {
  margin-top: var(--space-8);
  padding-top: var(--space-5);
  border-top: 1px solid var(--color-line);
}

.work-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.section-heading {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-4);
  margin-bottom: var(--space-5);
}

.section-heading h2 {
  margin: 0;
  color: var(--color-ink);
  font-size: 16px;
  font-weight: 500;
  letter-spacing: 0.04em;
}

.estimate {
  color: var(--color-ink);
  font-size: 14px;
}

.booking-form {
  max-width: 680px;
}

@media (max-width: 680px) {
  .work-grid {
    grid-template-columns: 1fr;
  }
}

.date-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
}

.full-width {
  width: 100%;
}

.submit-button {
  min-width: 220px;
}

@media (max-width: 900px) {
  .detail-layout {
    grid-template-columns: 1fr;
    gap: var(--space-8);
  }

  .portrait-panel {
    max-width: 420px;
  }
}

@media (max-width: 680px) {
  .date-grid {
    grid-template-columns: 1fr;
  }

  .submit-button {
    width: 100%;
  }
}
</style>
