<template>
  <div v-loading="loading" class="page-container">
    <button class="back-button" type="button" @click="router.back()">
      <el-icon><ArrowLeft /></el-icon>
      返回
    </button>

    <div class="detail-layout">
      <section class="portrait-panel">
        <el-image
          v-if="person.avatar"
          :src="person.avatar"
          fit="cover"
          class="portrait-image"
        >
          <template #error>
            <div class="portrait-fallback">
              <el-icon><component :is="config.icon" /></el-icon>
            </div>
          </template>
        </el-image>
        <div v-else class="portrait-fallback">
          <el-icon><component :is="config.icon" /></el-icon>
        </div>
        <div class="portrait-meta">
          <span class="role">{{ config.label }}</span>
          <span class="availability" :class="{ unavailable: person.status !== 'AVAILABLE' }">
            {{ person.status === 'AVAILABLE' ? '可预约' : '暂不可约' }}
          </span>
        </div>
      </section>

      <section class="info-panel">
        <p class="eyebrow">专业服务</p>
        <h1 class="person-name">{{ person.name }}</h1>
        <p class="description">{{ person.description || `专业${config.label}服务` }}</p>

        <div class="service-facts">
          <div class="fact">
            <span class="fact-label">日服务费</span>
            <strong>¥{{ formatPrice(person.dailyPrice) }}</strong>
          </div>
          <div class="fact">
            <span class="fact-label">服务押金</span>
            <strong>¥{{ formatPrice(person.deposit) }}</strong>
          </div>
          <div class="fact">
            <span class="fact-label">预约规则</span>
            <strong>单一档期</strong>
          </div>
        </div>

        <div class="booking-section">
          <div class="section-heading">
            <h2>预约档期</h2>
            <span v-if="estimatedAmount !== null" class="estimate">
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
              class="submit-button"
              type="primary"
              size="large"
              :loading="submitting"
              :disabled="person.status !== 'AVAILABLE'"
              @click="handleCreateOrder"
            >
              提交预约
            </el-button>
          </el-form>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft } from '@element-plus/icons-vue'
import { createOrder } from '@/api'
import { useUserStore } from '@/store/user'
import { getPersonnelConfig } from '@/utils/personnel'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const config = computed(() => getPersonnelConfig(route.meta.resourceType))
const loading = ref(true)
const submitting = ref(false)
const person = ref({})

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
    + Number(person.value.deposit || 0)
})

function formatPrice(value) {
  return Number(value || 0).toFixed(2)
}

function disablePastDate(date) {
  return date.getTime() < Date.now() - 86400000
}

async function loadData() {
  loading.value = true
  try {
    const res = await config.value.getDetail(route.params.id)
    person.value = res.data || {}
  } catch (error) {
    ElMessage.error(error.response?.data?.message || `${config.value.label}信息加载失败`)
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
    ElMessage.error(error.response?.data?.message || '预约失败，请重试')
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
.page-container {
  padding: 28px 40px 64px;
  max-width: 1180px;
  margin: 0 auto;
}

.back-button {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 22px;
  padding: 0;
  border: 0;
  background: transparent;
  color: rgba(255, 255, 255, 0.6);
  font: inherit;
  cursor: pointer;
}

.back-button:hover {
  color: #fff;
}

.detail-layout {
  display: grid;
  grid-template-columns: minmax(280px, 380px) minmax(0, 1fr);
  gap: 48px;
  align-items: start;
}

.portrait-panel {
  overflow: hidden;
  background: rgba(255, 255, 255, 0.045);
  border: 1px solid rgba(255, 255, 255, 0.09);
  border-radius: 10px;
}

.portrait-image,
.portrait-fallback {
  width: 100%;
  aspect-ratio: 4 / 5;
}

.portrait-fallback {
  display: flex;
  align-items: center;
  justify-content: center;
  background:
    linear-gradient(145deg, rgba(59, 130, 246, 0.2), rgba(15, 23, 42, 0.18)),
    rgba(255, 255, 255, 0.035);
  color: rgba(255, 255, 255, 0.72);
  font-size: 92px;
}

.portrait-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 16px 18px;
}

.role {
  color: rgba(255, 255, 255, 0.82);
  font-size: 14px;
  font-weight: 600;
}

.availability {
  padding: 5px 10px;
  border-radius: 999px;
  background: rgba(16, 185, 129, 0.18);
  color: #6ee7b7;
  font-size: 12px;
}

.availability.unavailable {
  background: rgba(239, 68, 68, 0.16);
  color: #fca5a5;
}

.info-panel {
  min-width: 0;
}

.eyebrow {
  margin: 0 0 10px;
  color: #60a5fa;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.08em;
}

.person-name {
  margin: 0;
  color: #fff;
  font-size: 38px;
  font-weight: 750;
  line-height: 1.15;
}

.description {
  margin: 16px 0 0;
  color: rgba(255, 255, 255, 0.56);
  font-size: 15px;
  line-height: 1.8;
}

.service-facts {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 1px;
  margin: 28px 0;
  overflow: hidden;
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 8px;
}

.fact {
  min-width: 0;
  padding: 18px;
  background: #111c31;
}

.fact-label {
  display: block;
  margin-bottom: 8px;
  color: rgba(255, 255, 255, 0.42);
  font-size: 12px;
}

.fact strong {
  color: #fff;
  font-size: 17px;
  font-weight: 650;
}

.booking-section {
  padding-top: 26px;
  border-top: 1px solid rgba(255, 255, 255, 0.09);
}

.section-heading {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 22px;
}

.section-heading h2 {
  margin: 0;
  color: #fff;
  font-size: 20px;
  font-weight: 650;
}

.estimate {
  color: #fbbf24;
  font-size: 14px;
  font-weight: 600;
}

.booking-form {
  max-width: 680px;
}

.date-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.full-width {
  width: 100%;
}

.submit-button {
  width: 100%;
  max-width: 260px;
  margin-top: 6px;
}

:deep(.el-form-item__label) {
  color: rgba(255, 255, 255, 0.68);
}

:deep(.el-input__wrapper),
:deep(.el-textarea__inner),
:deep(.el-select__wrapper) {
  background: rgba(255, 255, 255, 0.055);
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.1) inset;
}

:deep(.el-input__inner),
:deep(.el-textarea__inner) {
  color: rgba(255, 255, 255, 0.9);
}

@media (max-width: 900px) {
  .detail-layout {
    grid-template-columns: 1fr;
    gap: 30px;
  }

  .portrait-panel {
    max-width: 420px;
  }
}

@media (max-width: 680px) {
  .page-container {
    padding: 22px 18px 48px;
  }

  .person-name {
    font-size: 30px;
  }

  .service-facts {
    grid-template-columns: 1fr;
  }

  .date-grid {
    grid-template-columns: 1fr;
  }
}
</style>
