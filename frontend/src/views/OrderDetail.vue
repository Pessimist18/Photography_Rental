<template>
  <AppPage>
    <template #toolbar>
      <div class="detail-toolbar">
        <el-button plain @click="goBack">
          <el-icon><ArrowLeft /></el-icon>
          返回
        </el-button>
        <div v-if="detail" class="toolbar-status">
          <StatusTag :status="detail.status" />
          <el-button
            v-if="isAdminOrder && canAdminCompleteOrder(detail)"
            type="warning"
            @click="handleAdminComplete"
          >完成归还</el-button>
        </div>
      </div>
    </template>

    <div v-if="loading" class="loading-panel">
      <el-skeleton :rows="8" animated />
    </div>

    <el-result
      v-else-if="errorMessage"
      icon="warning"
      :title="notFound ? '订单不存在' : '订单加载失败'"
      :sub-title="errorMessage"
    >
      <template #extra>
        <el-button type="primary" @click="loadDetail">重新加载</el-button>
      </template>
    </el-result>

    <template v-else-if="detail">
      <header class="detail-heading">
        <div class="heading-text">
          <span class="eyebrow">订单编号</span>
          <h1>{{ detail.orderNo }}</h1>
          <p>创建于 {{ formatDateTime(detail.createdAt) }}</p>
        </div>
        <div class="amount-panel">
          <span>下单应付（含押金）</span>
          <strong class="numeric">{{ formatMoney(detail.actualAmount) }}</strong>
          <small class="numeric">租金 {{ formatMoney(detail.totalAmount) }} / 押金 {{ formatMoney(detail.depositAmount) }}</small>
        </div>
      </header>

      <section class="detail-section">
        <div class="section-heading">
          <h2>订单信息</h2>
        </div>
        <el-descriptions :column="3" border>
          <el-descriptions-item label="订单状态">
            <StatusTag :status="detail.status" />
          </el-descriptions-item>
          <el-descriptions-item label="支付状态">
            {{ paymentStatusText(detail.paymentStatus) }}
          </el-descriptions-item>
          <el-descriptions-item label="归还状态">
            {{ returnStatusText(detail.returnStatus) }}
          </el-descriptions-item>
          <el-descriptions-item label="租金及服务费">
            {{ formatMoney(detail.totalAmount) }}
          </el-descriptions-item>
          <el-descriptions-item label="押金金额">
            {{ formatMoney(detail.depositAmount) }}
          </el-descriptions-item>
          <el-descriptions-item label="优惠金额">
            {{ formatMoney(detail.discountAmount) }}
          </el-descriptions-item>
          <el-descriptions-item label="备注" :span="3">
            {{ detail.remark || '无' }}
          </el-descriptions-item>
        </el-descriptions>
      </section>

      <section v-if="isAdminOrder && detail.user" class="detail-section">
        <div class="section-heading">
          <h2>用户信息</h2>
        </div>
        <el-descriptions :column="3" border>
          <el-descriptions-item label="用户名">{{ detail.user.username }}</el-descriptions-item>
          <el-descriptions-item label="真实姓名">{{ detail.user.realName || '未填写' }}</el-descriptions-item>
          <el-descriptions-item label="角色">{{ detail.user.role }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ detail.user.phone || '未填写' }}</el-descriptions-item>
          <el-descriptions-item label="邮箱">{{ detail.user.email || '未填写' }}</el-descriptions-item>
          <el-descriptions-item label="账号状态">
            {{ detail.user.status === 1 ? '正常' : '已禁用' }}
          </el-descriptions-item>
        </el-descriptions>
      </section>

      <section class="detail-section">
        <div class="section-heading">
          <h2>租赁信息</h2>
        </div>
        <el-descriptions :column="3" border>
          <el-descriptions-item label="开始时间">{{ formatDateTime(detail.startTime) }}</el-descriptions-item>
          <el-descriptions-item label="结束时间">{{ formatDateTime(detail.endTime) }}</el-descriptions-item>
          <el-descriptions-item label="租赁天数">{{ detail.rentalDays ?? '-' }} 天</el-descriptions-item>
        </el-descriptions>
      </section>

      <section class="detail-section">
        <div class="section-heading">
          <h2>订单明细</h2>
          <span>{{ detail.items?.length || 0 }} 项</span>
        </div>
        <el-table v-if="detail.items?.length" :data="detail.items" border>
          <el-table-column prop="resourceType" label="资源类型" min-width="120">
            <template #default="{ row }">{{ resourceTypeText(row.resourceType) }}</template>
          </el-table-column>
          <el-table-column prop="resourceNameSnapshot" label="资源名称（下单快照）" min-width="200" />
          <el-table-column prop="resourceId" label="资源 ID" min-width="100" />
          <el-table-column label="日单价（快照）" min-width="135">
            <template #default="{ row }">{{ formatMoney(row.dailyPriceSnapshot) }}</template>
          </el-table-column>
          <el-table-column prop="quantity" label="数量" min-width="80" />
          <el-table-column label="押金（快照）" min-width="130">
            <template #default="{ row }">{{ formatMoney(row.depositSnapshot) }}</template>
          </el-table-column>
          <el-table-column label="小计" min-width="120">
            <template #default="{ row }">{{ formatMoney(row.subtotal) }}</template>
          </el-table-column>
        </el-table>
        <el-empty v-else description="暂无订单明细" />
      </section>
    </template>
  </AppPage>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminCompleteOrder, getAdminOrderDetail, getOrderDetail } from '@/api'
import { getResponseMessage } from '@/api/requestError'
import { canAdminCompleteOrder } from '@/utils/orderRules'
import AppPage from '@/components/AppPage.vue'
import StatusTag from '@/components/StatusTag.vue'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const detail = ref(null)
const errorMessage = ref('')
const notFound = ref(false)

const isAdminOrder = computed(() => Boolean(route.meta.adminOrder))

const ORDER_STATUS = {
  PENDING: '待审核',
  PAID: '已支付',
  RENTING: '租赁中',
  COMPLETED: '已完成',
  CANCELLED: '已取消',
  OVERDUE: '已逾期'
}

const RESOURCE_TYPES = {
  EQUIPMENT: '器材',
  PHOTOGRAPHER: '摄影师',
  MAKEUP_ARTIST: '化妆师'
}

const PAYMENT_STATUS = {
  PAID: '已支付',
  UNPAID: '未支付',
  UNKNOWN: '未记录'
}

const RETURN_STATUS = {
  RETURNED: '已归还',
  NOT_RETURNED: '未归还',
  NOT_APPLICABLE: '不适用'
}

function statusText(status) {
  return ORDER_STATUS[status] || status || '-'
}

function resourceTypeText(type) {
  return RESOURCE_TYPES[type] || type || '-'
}

function paymentStatusText(status) {
  return PAYMENT_STATUS[status] || status || '-'
}

function returnStatusText(status) {
  return RETURN_STATUS[status] || status || '-'
}

function formatMoney(value) {
  if (value === null || value === undefined || value === '') return '-'
  const number = Number(value)
  return Number.isFinite(number) ? `¥${number.toFixed(2)}` : `¥${value}`
}

function formatDateTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 16)
}

async function loadDetail() {
  const id = route.params.id
  if (!id) return

  loading.value = true
  errorMessage.value = ''
  notFound.value = false
  detail.value = null
  try {
    const response = isAdminOrder.value
      ? await getAdminOrderDetail(id)
      : await getOrderDetail(id)
    detail.value = response.data
  } catch (error) {
    notFound.value = error?.response?.status === 404
    errorMessage.value = getResponseMessage(error, '订单加载失败')
  } finally {
    loading.value = false
  }
}

function goBack() {
  router.push(isAdminOrder.value ? '/admin/orders' : '/orders')
}

async function handleAdminComplete() {
  if (!detail.value) return
  try {
    await ElMessageBox.confirm(
      '确定将该订单标记为已完成归还？关联档期会同步释放。',
      '完成归还',
      { type: 'warning', confirmButtonText: '确认归还', cancelButtonText: '取消' }
    )
    await adminCompleteOrder(detail.value.id)
    ElMessage.success('已完成归还')
    await loadDetail()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(getResponseMessage(error, '归还失败'))
  }
}

watch(
  () => [route.params.id, route.meta.adminOrder],
  loadDetail,
  { immediate: true }
)
</script>

<style scoped>
.detail-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
}

.toolbar-status {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.loading-panel,
.detail-section,
.detail-heading {
  background: transparent;
  border: 0;
  border-radius: 0;
}

.loading-panel {
  padding: var(--space-6);
  border-bottom: 1px solid var(--color-line);
}

.detail-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--space-5);
  padding: 0 0 var(--space-6);
  margin-bottom: var(--space-8);
  border-bottom: 1px solid var(--color-line);
}

.heading-text {
  min-width: 0;
}

.eyebrow {
  color: var(--color-text-secondary);
  font-size: var(--text-xs);
}

.detail-heading h1 {
  margin: var(--space-2) 0;
  color: var(--color-ink);
  font-size: clamp(24px, 3vw, 32px);
  font-weight: 400;
  line-height: 1.3;
  word-break: break-all;
}

.detail-heading p {
  margin: 0;
  color: var(--color-text-secondary);
  font-size: var(--text-sm);
}

.amount-panel {
  min-width: 220px;
  text-align: right;
}

.amount-panel span {
  display: block;
  color: var(--color-text-secondary);
  font-size: var(--text-xs);
}

.amount-panel strong {
  display: block;
  margin: var(--space-2) 0;
  color: var(--color-ink);
  font-size: clamp(24px, 3vw, 32px);
  line-height: 1.2;
}

.amount-panel small {
  display: block;
  color: var(--color-text-secondary);
  font-size: var(--text-xs);
}

.detail-section {
  padding: var(--space-5) 0 var(--space-6);
  margin-bottom: var(--space-6);
  border-bottom: 1px solid var(--color-line);
}

.section-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  margin-bottom: var(--space-4);
}

.section-heading h2 {
  margin: 0;
  color: var(--color-ink);
  font-size: 16px;
  font-weight: 500;
  letter-spacing: 0.04em;
}

.section-heading span {
  color: var(--color-text-secondary);
  font-size: var(--text-sm);
}
</style>
