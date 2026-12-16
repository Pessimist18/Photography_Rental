<template>
  <div class="account-panel">
    <!-- 统计卡与筛选共用同一个 activeStatus，点击即筛选下方列表 -->
    <section class="stat-grid" aria-label="订单概览">
      <button
        v-for="card in statCards"
        :key="card.key"
        type="button"
        class="stat-card"
        :class="[`stat-card--${card.tone}`, { 'is-active': activeStatus === card.status }]"
        :aria-pressed="activeStatus === card.status"
        @click="selectStatus(card.status)"
      >
        <span class="stat-label">{{ card.label }}</span>
        <span class="stat-value numeric">{{ statsReady ? stats[card.statKey] : '—' }}</span>
        <span class="stat-hint">{{ card.hint }}</span>
      </button>
    </section>

    <div class="account-body">
      <div class="orders-main">
        <div class="orders-panel-head">
          <div>
            <h2 class="panel-title">订单列表</h2>
            <p class="panel-meta">{{ panelMeta }}</p>
          </div>
        </div>

        <div class="filter-chips" aria-label="按状态筛选订单">
          <button
            type="button"
            class="filter-chip"
            :class="{ active: activeStatus === null }"
            :aria-pressed="activeStatus === null"
            @click="selectStatus(null)"
          >
            全部
            <span v-if="statsReady" class="chip-count numeric">{{ stats.total }}</span>
          </button>
          <button
            v-for="s in statusOptions"
            :key="s.value"
            type="button"
            class="filter-chip"
            :class="{ active: activeStatus === s.value }"
            :aria-pressed="activeStatus === s.value"
            @click="selectStatus(s.value)"
          >
            {{ s.label }}
            <span v-if="statsReady" class="chip-count numeric">{{ stats[s.value] }}</span>
          </button>
        </div>

        <AsyncSection
          :loading="loading"
          :error="loadError"
          :empty="!loading && !loadError && list.length === 0"
          loading-label="正在加载订单"
          empty-label="暂无订单"
          @retry="loadData"
        >
          <template #empty>
            <div class="orders-empty">
              <img
                :src="images.ordersEmpty.src"
                :srcset="images.ordersEmpty.srcset"
                :sizes="images.ordersEmpty.sizes"
                :width="images.ordersEmpty.width"
                :height="images.ordersEmpty.height"
                alt="暂无订单时的镜头静物"
                loading="lazy"
                decoding="async"
              />
              <p>暂无订单</p>
              <el-button text @click="loadData">重试</el-button>
            </div>
          </template>

          <div class="table-card">
            <el-table :data="list" class="orders-table">
              <el-table-column label="类型" min-width="96">
                <template #default="{ row }">
                  <span class="resource-type">{{ getOrderResourceTypesText(row) }}</span>
                </template>
              </el-table-column>
              <el-table-column label="名称" min-width="148">
                <template #default="{ row }">
                  <div class="resource-cell">
                    <span class="resource-name">{{ getOrderResourceNamesText(row) }}</span>
                    <span class="order-created numeric">下单 {{ formatTime(row.createdAt) }}</span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="租赁时段" min-width="146">
                <template #default="{ row }">
                  <div class="period-cell numeric">
                    <span>{{ formatTime(row.startTime) }}</span>
                    <span class="period-end">至 {{ formatTime(row.endTime) }}</span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="含押金应付" min-width="136" align="right">
                <template #default="{ row }">
                  <div class="amount-cell">
                    <PriceDisplay :value="row.actualAmount" size="sm" />
                    <span class="amount-breakdown numeric">
                      租金 ¥{{ row.totalAmount }} · 押金 ¥{{ row.depositAmount }}
                    </span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="状态" min-width="84">
                <template #default="{ row }">
                  <StatusTag :status="row.status" pill />
                </template>
              </el-table-column>
              <el-table-column label="操作" min-width="136" fixed="right">
                <template #default="{ row }">
                  <el-button
                    size="small"
                    type="primary"
                    @click="router.push(`/orders/${row.id}`)"
                  >详情</el-button>
                  <el-button
                    v-if="canCancelOrder(row)"
                    size="small"
                    type="danger"
                    @click="handleCancel(row.id)"
                  >取消</el-button>
                  <el-button
                    v-if="canCompleteOrder(row)"
                    size="small"
                    type="success"
                    @click="handleComplete(row.id)"
                  >归还</el-button>
                  <span
                    v-if="!canCancelOrder(row) && !canCompleteOrder(row)"
                    class="empty-action"
                  >—</span>
                </template>
              </el-table-column>
            </el-table>
          </div>

          <el-pagination
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :total="total"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next"
            class="pagination-bar"
            @current-change="loadData"
            @size-change="handleSizeChange"
          />
        </AsyncSection>
      </div>

      <aside class="flow-panel" aria-label="订单流程说明">
        <p class="eyebrow">Status Guide</p>
        <h2 class="panel-title">订单流程</h2>
        <ol class="flow-list">
          <li v-for="step in flowSteps" :key="step.label" class="flow-item">
            <span class="flow-dot" :class="`flow-dot--${step.tone}`" aria-hidden="true"></span>
            <div class="flow-body">
              <p class="flow-name">{{ step.label }}</p>
              <p class="flow-desc">{{ step.desc }}</p>
            </div>
          </li>
        </ol>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getMyOrders, cancelOrder, completeOrder } from '@/api'
import { getResponseMessage, shouldShowError } from '@/api/requestError'
import {
  canCancelOrder,
  canCompleteOrder,
  getOrderResourceNamesText,
  getOrderResourceTypesText
} from '@/utils/orderRules'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'
import AsyncSection from '@/components/AsyncSection.vue'
import PriceDisplay from '@/components/PriceDisplay.vue'
import StatusTag from '@/components/StatusTag.vue'
import { EDITORIAL_IMAGES } from '@/assets/images'

const images = EDITORIAL_IMAGES

const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const list = ref([])
const activeStatus = ref(null)
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const loadError = ref(null)

const statusOptions = [
  { label: '待审核', value: 'PENDING' },
  { label: '已支付', value: 'PAID' },
  { label: '租赁中', value: 'RENTING' },
  { label: '已完成', value: 'COMPLETED' },
  { label: '已取消', value: 'CANCELLED' },
  { label: '已逾期', value: 'OVERDUE' }
]
const statusValues = statusOptions.map(s => s.value)

// 卡片只映射真实存在的状态：点击卡片等价于点击同名筛选项，不引入第二套筛选条件
const statCards = [
  { key: 'ALL', label: '全部订单', hint: '全部状态合计', tone: 'ink', statKey: 'total', status: null },
  { key: 'PENDING', label: '待审核', hint: '等待审核，可取消', tone: 'warning', statKey: 'PENDING', status: 'PENDING' },
  { key: 'RENTING', label: '租赁中', hint: '服务进行中', tone: 'info', statKey: 'RENTING', status: 'RENTING' },
  { key: 'COMPLETED', label: '已完成', hint: '已归还结单', tone: 'success', statKey: 'COMPLETED', status: 'COMPLETED' }
]

// 与后端状态机 / orderRules 保持一致，不虚构“动态日志”
const flowSteps = [
  { label: '待审核', tone: 'warning', desc: '提交预约后等待管理员审核；此阶段可在列表中自行取消。' },
  { label: '已支付', tone: 'primary', desc: '管理员审核通过即为已支付；已审批订单不支持自行取消。' },
  { label: '租赁中', tone: 'info', desc: '到达预约开始时间后进入租赁；逾期未归还标记为已逾期。' },
  { label: '已完成', tone: 'success', desc: '确认归还后结单，关联档期同步释放。' }
]

// 统计口径来自与列表相同的分页接口（size=1 仅取 total），未加载时保持 null 显示“—”
const stats = ref({
  total: null,
  PENDING: null,
  PAID: null,
  RENTING: null,
  COMPLETED: null,
  CANCELLED: null,
  OVERDUE: null
})
const statsReady = computed(() => stats.value.total !== null)

const activeStatusLabel = computed(
  () => statusOptions.find(s => s.value === activeStatus.value)?.label || ''
)
const panelMeta = computed(() => {
  if (loadError.value) return '订单加载失败，请重试'
  if (loading.value) return '正在加载订单…'
  if (activeStatus.value) return `当前筛选「${activeStatusLabel.value}」，共 ${total.value} 笔`
  return `共 ${total.value} 笔订单`
})

function formatTime(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 16)
}

async function loadData() {
  if (!userStore.isLogin) return
  loading.value = true
  loadError.value = null
  try {
    const res = await getMyOrders({
      page: currentPage.value,
      size: pageSize.value,
      status: activeStatus.value || undefined
    })
    const pageData = res.data || {}
    list.value = pageData.records || []
    total.value = pageData.total || 0
  } catch (error) {
    loadError.value = error
  } finally {
    loading.value = false
  }
}

async function loadStats() {
  if (!userStore.isLogin) return
  try {
    const [allRes, ...statusRes] = await Promise.all([
      getMyOrders({ page: 1, size: 1 }),
      ...statusValues.map(status => getMyOrders({ page: 1, size: 1, status }))
    ])
    const next = { total: allRes.data?.total ?? null }
    statusValues.forEach((status, index) => {
      next[status] = statusRes[index].data?.total ?? null
    })
    stats.value = next
  } catch (error) {
    // 统计失败不阻断列表；保留“—”，避免展示错误的 0
  }
}

function refreshAll() {
  return Promise.all([loadData(), loadStats()])
}

function selectStatus(val) {
  activeStatus.value = val
  currentPage.value = 1
  loadData()
}

function handleSizeChange() {
  currentPage.value = 1
  loadData()
}

async function handleCancel(id) {
  try {
    await ElMessageBox.confirm('确定取消该订单？', '提示', { type: 'warning' })
    await cancelOrder(id)
    ElMessage.success('已取消')
  } catch (e) {
    if (e === 'cancel' || e === 'close') return
    if (shouldShowError(e)) {
      ElMessage.error(getResponseMessage(e, '取消失败'))
    }
    return
  }
  refreshAll()
}

async function handleComplete(id) {
  try {
    await ElMessageBox.confirm('确认完成该预约？', '提示', { type: 'warning' })
    await completeOrder(id)
    ElMessage.success('预约已完成')
  } catch (e) {
    if (e === 'cancel' || e === 'close') return
    if (shouldShowError(e)) {
      ElMessage.error(getResponseMessage(e, '归还失败'))
    }
    return
  }
  refreshAll()
}

onMounted(() => {
  refreshAll()
})
</script>

<style scoped>
.account-panel {
  min-width: 0;
}

/* ---------- 统计卡 ---------- */
.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--space-4);
  margin-bottom: var(--space-8);
}

.stat-card {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: var(--space-1);
  width: 100%;
  padding: var(--space-5);
  border: 1px solid var(--color-line);
  border-left: 2px solid var(--color-line);
  border-radius: 0;
  background: var(--color-paper);
  color: var(--color-ink);
  font-family: inherit;
  text-align: left;
  cursor: pointer;
  transition: border-color 260ms var(--ease);
}

.stat-card--ink {
  border-left-color: var(--color-ink);
}

.stat-card--warning {
  border-left-color: var(--color-warning);
}

.stat-card--info {
  border-left-color: var(--color-info);
}

.stat-card--success {
  border-left-color: var(--color-success);
}

.stat-card:hover {
  border-top-color: var(--color-ink-soft);
  border-right-color: var(--color-ink-soft);
  border-bottom-color: var(--color-ink-soft);
}

.stat-card.is-active {
  border-top-color: var(--color-ink);
  border-right-color: var(--color-ink);
  border-bottom-color: var(--color-ink);
}

.stat-label {
  color: var(--color-ink-soft);
  font-size: 12px;
  letter-spacing: 0.1em;
}

.stat-card.is-active .stat-label {
  color: var(--color-ink);
}

.stat-value {
  color: var(--color-ink);
  font-size: clamp(28px, 3vw, 36px);
  font-weight: 500;
  line-height: 1.2;
}

.stat-hint {
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.6;
}

/* ---------- 内容两栏：订单列表 + 流程说明 ---------- */
.account-body {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 216px;
  gap: var(--space-5);
  align-items: start;
}

.orders-main {
  min-width: 0;
}

.panel-title {
  margin: 0;
  color: var(--color-ink);
  font-size: 16px;
  font-weight: 500;
  line-height: 1.4;
  letter-spacing: 0.04em;
}

.orders-panel-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--space-4);
  margin-bottom: var(--space-3);
}

.panel-meta {
  margin: 4px 0 0;
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.6;
  letter-spacing: 0.04em;
}

/* ---------- 状态筛选 ---------- */
.filter-chips {
  gap: var(--space-2) var(--space-5);
  margin-bottom: var(--space-4);
}

.filter-chip {
  display: inline-flex;
  align-items: baseline;
  gap: 6px;
  min-height: 36px;
  font-family: inherit;
  cursor: pointer;
}

.chip-count {
  color: var(--color-muted);
  font-size: 11px;
  letter-spacing: 0;
}

.filter-chip.active .chip-count {
  color: var(--color-ink-soft);
}

/* ---------- 表格 ---------- */
.table-card {
  min-width: 0;
  background: var(--color-paper);
  border: 1px solid var(--color-line);
}

.orders-table {
  --el-table-bg-color: var(--color-paper);
  --el-table-tr-bg-color: var(--color-paper);
  --el-table-header-bg-color: var(--color-surface);
  --el-table-row-hover-bg-color: var(--color-surface);
  --el-table-border-color: var(--color-line);
  width: 100%;
}

.orders-table :deep(th.el-table__cell) {
  color: var(--color-muted);
  font-size: 12px;
  font-weight: 500;
  letter-spacing: 0.08em;
}

.orders-table :deep(td.el-table__cell) {
  padding-block: var(--space-3);
}

.resource-cell,
.period-cell,
.amount-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;
  line-height: 1.5;
}

.amount-cell {
  align-items: flex-end;
  text-align: right;
}

.resource-type {
  color: var(--color-ink-soft);
  font-size: 11px;
  letter-spacing: 0.04em;
  white-space: normal;
}

.resource-name {
  color: var(--color-ink);
  font-size: 13px;
  letter-spacing: 0.02em;
  line-height: 1.5;
  word-break: break-word;
}

.order-created {
  color: var(--color-muted);
  font-size: 11px;
  white-space: nowrap;
}

.period-cell {
  color: var(--color-ink-soft);
  font-size: 13px;
  white-space: nowrap;
}

.period-end {
  color: var(--color-muted);
  font-size: 12px;
}

.amount-breakdown {
  color: var(--color-muted);
  font-size: 11px;
  white-space: nowrap;
}

/* ---------- 空状态 ---------- */
.orders-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-4);
  max-width: 520px;
  margin: 0 auto;
  text-align: center;
}

.orders-empty img {
  width: min(420px, 100%);
  height: auto;
  aspect-ratio: 4 / 3;
  object-fit: cover;
  filter: grayscale(0.82);
}

/* ---------- 流程说明 ---------- */
.flow-panel {
  padding: var(--space-5);
  border: 1px solid var(--color-line);
  background: var(--color-paper);
}

.flow-panel .eyebrow {
  margin-bottom: var(--space-1);
}

.flow-list {
  list-style: none;
  margin: var(--space-4) 0 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.flow-item {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
}

.flow-dot {
  flex-shrink: 0;
  width: 7px;
  height: 7px;
  margin-top: 6px;
  background: var(--color-muted);
}

.flow-dot--warning {
  background: var(--color-warning);
}

.flow-dot--primary {
  background: var(--color-ink);
}

.flow-dot--info {
  background: var(--color-info);
}

.flow-dot--success {
  background: var(--color-success);
}

.flow-name {
  margin: 0;
  color: var(--color-ink);
  font-size: 13px;
  font-weight: 500;
  letter-spacing: 0.04em;
}

.flow-desc {
  margin: 2px 0 0;
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.7;
}

/* ---------- 响应式 ---------- */
@media (max-width: 1239px) {
  .account-body {
    grid-template-columns: minmax(0, 1fr);
  }

  .flow-list {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: var(--space-4) var(--space-6);
  }
}

@media (max-width: 720px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: var(--space-3);
    margin-bottom: var(--space-6);
  }

  .flow-list {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
