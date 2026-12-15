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
      <template #loading>
        <div class="detail-skeleton" aria-hidden="true">
          <div class="skeleton-masthead">
            <div class="skeleton-bar skeleton-eyebrow"></div>
            <div class="skeleton-bar skeleton-name"></div>
            <div class="skeleton-bar skeleton-line skeleton-line--wide"></div>
            <div class="skeleton-bar skeleton-line skeleton-line--narrow"></div>
          </div>
          <div class="skeleton-portfolio-label"></div>
          <PersonnelPortfolio skeleton />
        </div>
      </template>

      <div class="personnel-detail">
        <header class="masthead">
          <p class="eyebrow masthead-eyebrow">{{ mastheadEyebrow }}</p>
          <h1 class="person-name" :class="nameClasses">{{ displayName }}</h1>
          <p class="description">{{ descriptionText }}</p>
          <div class="masthead-meta">
            <span v-if="showDailyPrice" class="meta-price">
              <PriceDisplay :value="person.dailyPrice" unit="/天" size="sm" />
            </span>
            <span v-if="depositValue > 0" class="meta-deposit numeric">
              服务押金 ¥{{ formatAmount(person.deposit) }}
            </span>
            <StatusTag :status="person.status" />
          </div>
        </header>

        <section class="portfolio-section" aria-label="作品选辑">
          <p class="eyebrow portfolio-eyebrow">PORTFOLIO · 作品选辑</p>
          <PersonnelPortfolio :person="person" :resource-type="config.resourceType" />
        </section>

        <section class="service-section">
          <div class="service-grid">
            <div class="service-info">
              <p class="eyebrow">SERVICE</p>
              <h2 class="block-title">服务信息</h2>
              <dl class="service-facts">
                <div class="fact-row">
                  <dt>日服务费</dt>
                  <dd><PriceDisplay :value="person.dailyPrice" unit="/天" size="md" /></dd>
                </div>
                <div class="fact-row">
                  <dt>服务押金</dt>
                  <dd>
                    <PriceDisplay v-if="depositValue > 0" :value="person.deposit" size="md" />
                    <span v-else>免押金</span>
                  </dd>
                </div>
                <div class="fact-row">
                  <dt>预约规则</dt>
                  <dd>单一档期</dd>
                </div>
                <div class="fact-row">
                  <dt>预约状态</dt>
                  <dd><StatusTag :status="person.status" /></dd>
                </div>
              </dl>
              <p class="service-note">按自然日计费，单一档期独占；提交后由管理员审核。</p>
            </div>

            <div class="booking-panel">
              <div class="booking-head">
                <h2 class="block-title">预约档期</h2>
                <span class="booking-mode">单一档期</span>
              </div>

              <div class="booking-summary">
                <template v-if="summary">
                  <div class="summary-main">
                    <p class="summary-days">共 {{ summary.days }} 天</p>
                    <p class="summary-total numeric">¥{{ formatAmount(summary.total) }}</p>
                    <p class="summary-caption">预计费用（含押金）</p>
                  </div>
                  <dl class="summary-breakdown">
                    <div class="summary-row">
                      <dt>服务费</dt>
                      <dd class="numeric">¥{{ formatAmount(summary.serviceFee) }}</dd>
                    </div>
                    <div class="summary-row">
                      <dt>押金</dt>
                      <dd class="numeric">¥{{ formatAmount(summary.deposit) }}</dd>
                    </div>
                    <div class="summary-row summary-row--total">
                      <dt>合计（含押金）</dt>
                      <dd class="numeric">¥{{ formatAmount(summary.total) }}</dd>
                    </div>
                  </dl>
                </template>
                <p v-else class="summary-empty">{{ summaryHint }}</p>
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
                    maxlength="200"
                    show-word-limit
                  />
                </el-form-item>
                <el-button
                  type="primary"
                  size="large"
                  :loading="submitting"
                  :disabled="!isAvailable"
                  class="submit-button"
                  @click="handleCreateOrder"
                >
                  提交预约
                </el-button>
              </el-form>
              <p v-if="!isAvailable" class="booking-hint">该{{ config.label }}当前不可预约</p>
            </div>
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
import { formatAmount, roundMoney } from '@/utils/rentalCalendar'
import { ElMessage } from 'element-plus'
import AppPage from '@/components/AppPage.vue'
import AsyncSection from '@/components/AsyncSection.vue'
import PriceDisplay from '@/components/PriceDisplay.vue'
import StatusTag from '@/components/StatusTag.vue'
import PersonnelPortfolio from '@/components/PersonnelPortfolio.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const config = computed(() => getPersonnelConfig(route.meta.resourceType))
const loading = ref(true)
const submitting = ref(false)
const person = ref({})
const loadError = ref(null)

const isMakeup = computed(() => config.value.resourceType === 'MAKEUP_ARTIST')
const mastheadEyebrow = computed(() => (
  `${config.value.label} · ${isMakeup.value ? 'MAKEUP ARTIST' : 'PHOTOGRAPHER'}`
))

const personName = computed(() => String(person.value.name || '').trim())
const displayName = computed(() => personName.value || config.value.label)
const isLatinName = computed(() => /^[\x20-\x7E]+$/.test(personName.value))
const nameClasses = computed(() => ({
  'person-name--latin': isLatinName.value,
  'person-name--cjk': !isLatinName.value,
  'is-long': personName.value.length > 8
}))

const descriptionText = computed(() => (
  String(person.value.description || '').trim() || `专业${config.value.label}服务`
))

const dailyPriceValue = computed(() => {
  const value = Number(person.value.dailyPrice)
  return Number.isFinite(value) && value > 0 ? value : 0
})
const showDailyPrice = computed(() => dailyPriceValue.value > 0)
const depositValue = computed(() => {
  const value = Number(person.value.deposit)
  return Number.isFinite(value) && value > 0 ? value : 0
})
const isAvailable = computed(() => person.value.status === 'AVAILABLE')

const form = reactive({
  startTime: null,
  endTime: null,
  remark: ''
})

// 天数口径与后端一致：结束与开始的自然日差 + 1。
const estimatedDays = computed(() => {
  if (!form.startTime || !form.endTime) return 0
  const start = new Date(form.startTime)
  const end = new Date(form.endTime)
  if (start >= end) return 0
  return Math.floor((end - start) / 86400000) + 1
})

const summary = computed(() => {
  const days = estimatedDays.value
  if (!days || !showDailyPrice.value) return null
  const serviceFee = roundMoney(dailyPriceValue.value * days)
  const deposit = roundMoney(depositValue.value)
  return {
    days,
    serviceFee,
    deposit,
    total: roundMoney(serviceFee + deposit)
  }
})
const summaryHint = '选择起止时间后显示预计费用'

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

.personnel-detail {
  min-width: 0;
}

.masthead {
  max-width: 1120px;
  margin-inline: auto;
  padding-top: clamp(16px, 3vw, 40px);
  text-align: center;
}

.masthead-eyebrow {
  text-align: center;
}

.person-name {
  margin: var(--space-5) 0 0;
  color: var(--color-ink);
  font-family: var(--font-display);
  font-weight: 500;
  line-height: 0.95;
  text-align: center;
  overflow-wrap: anywhere;
}

.person-name--latin {
  font-size: clamp(56px, 8.6vw, 116px);
  text-transform: uppercase;
  letter-spacing: 0.02em;
}

.person-name--cjk {
  font-family: var(--font-display), "Noto Serif SC", "Songti SC", "SimSun", serif;
  font-size: clamp(44px, 6.8vw, 92px);
  letter-spacing: 0.12em;
}

.person-name.is-long.person-name--latin {
  font-size: clamp(40px, 6vw, 84px);
}

.person-name.is-long.person-name--cjk {
  font-size: clamp(32px, 4.8vw, 68px);
}

.description {
  max-width: 56ch;
  margin: var(--space-5) auto 0;
  color: var(--color-ink-soft);
  font-size: 15px;
  line-height: 1.9;
  overflow-wrap: anywhere;
}

.masthead-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  justify-content: center;
  gap: var(--space-4);
  margin-top: var(--space-5);
  color: var(--color-muted);
  font-size: 13px;
  line-height: 1.6;
}

.meta-deposit {
  letter-spacing: 0.02em;
}

.portfolio-section {
  margin-top: clamp(40px, 5.5vw, 72px);
}

.portfolio-eyebrow {
  max-width: 1120px;
  margin: 0 auto var(--space-4);
  text-align: left;
}

.skeleton-portfolio-label {
  max-width: 1120px;
  margin: 0 auto var(--space-4);
}

.skeleton-portfolio-label::before {
  content: "";
  display: block;
  width: 132px;
  height: 10px;
  background: var(--color-surface-deep);
}

.service-section {
  margin-top: clamp(64px, 8vw, 112px);
  padding-top: clamp(32px, 4vw, 56px);
  border-top: 1px solid var(--color-line);
}

.service-grid {
  display: grid;
  grid-template-columns: minmax(0, 5fr) minmax(0, 7fr);
  gap: clamp(32px, 5vw, 72px);
  align-items: start;
}

.service-info,
.booking-panel {
  min-width: 0;
}

.block-title {
  margin: var(--space-2) 0 0;
  color: var(--color-ink);
  font-size: 16px;
  font-weight: 500;
  line-height: 1.5;
  letter-spacing: 0.04em;
}

.service-facts {
  margin: var(--space-6) 0 0;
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

.service-note {
  margin: var(--space-5) 0 0;
  color: var(--color-muted);
  font-size: 13px;
  line-height: 1.8;
}

.booking-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-4);
  margin-bottom: var(--space-4);
}

.booking-head .block-title {
  margin: 0;
}

.booking-mode {
  color: var(--color-muted);
  font-size: 11px;
  letter-spacing: var(--tracking-wide);
}

.booking-summary {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--space-4) var(--space-6);
  margin-bottom: var(--space-5);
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

.summary-total {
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

.date-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
}

.full-width {
  width: 100%;
}

.submit-button {
  width: 100%;
  min-width: 220px;
}

.booking-hint {
  margin: var(--space-3) 0 0;
  color: var(--color-muted);
  font-size: 13px;
}

.detail-skeleton {
  width: 100%;
  min-width: 0;
}

.skeleton-masthead {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-4);
  padding-top: clamp(16px, 3vw, 40px);
  margin-bottom: clamp(40px, 5.5vw, 72px);
}

.skeleton-bar {
  background: var(--color-surface-deep);
}

.skeleton-eyebrow {
  width: 80px;
  height: 10px;
}

.skeleton-name {
  width: min(520px, 60%);
  height: clamp(56px, 8vw, 96px);
}

.skeleton-line {
  height: 12px;
}

.skeleton-line--wide {
  width: 50%;
}

.skeleton-line--narrow {
  width: 36%;
}
</style>
