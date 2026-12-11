<template>
  <AppPage
    title="我的订单"
    subtitle="查看全部预约与租赁订单，跟进审核、归还与完成状态。"
  >
    <template #toolbar>
      <div class="filter-chips">
        <span
          v-for="s in statusOptions"
          :key="s.value"
          :class="['filter-chip', activeStatus === s.value ? 'active' : '']"
          @click="selectStatus(s.value)"
        >
          {{ s.label }}
        </span>
        <span :class="['filter-chip', activeStatus === null ? 'active' : '']" @click="selectStatus(null)">
          全部
        </span>
      </div>
    </template>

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
        <el-table :data="list" border>
          <el-table-column prop="orderNo" label="订单号" min-width="200" />
          <el-table-column label="总金额" min-width="100">
            <template #default="{ row }">
              <PriceDisplay :value="row.totalAmount" size="sm" />
            </template>
          </el-table-column>
          <el-table-column label="押金" min-width="100">
            <template #default="{ row }">
              <span class="money numeric">¥{{ row.depositAmount }}</span>
            </template>
          </el-table-column>
          <el-table-column label="含押金应付" min-width="120">
            <template #default="{ row }">
              <span class="money numeric">¥{{ row.actualAmount }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" min-width="100">
            <template #default="{ row }">
              <StatusTag :status="row.status" />
            </template>
          </el-table-column>
          <el-table-column label="开始时间" min-width="155">
            <template #default="{ row }">{{ row.startTime?.slice(0,16) }}</template>
          </el-table-column>
          <el-table-column label="结束时间" min-width="155">
            <template #default="{ row }">{{ row.endTime?.slice(0,16) }}</template>
          </el-table-column>
          <el-table-column label="操作" min-width="210" fixed="right">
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
  </AppPage>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getMyOrders, cancelOrder, completeOrder } from '@/api'
import { getResponseMessage, shouldShowError } from '@/api/requestError'
import { canCancelOrder, canCompleteOrder } from '@/utils/orderRules'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'
import AppPage from '@/components/AppPage.vue'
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
  loadData()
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
  loadData()
}

onMounted(() => {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录后查看订单')
    router.push('/login')
    return
  }
  loadData()
})
</script>

<style scoped>
.table-card {
  background: transparent;
  border-top: 1px solid var(--color-line);
  border-bottom: 1px solid var(--color-line);
  border-left: 0;
  border-right: 0;
  border-radius: 0;
}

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

.filter-chips {
  border-top: 1px solid var(--color-line);
  border-bottom: 1px solid var(--color-line);
  padding-block: var(--space-2);
}

.filter-chip {
  min-height: 44px;
  padding: 0;
  border: 0;
  border-bottom: 1px solid transparent;
  background: transparent;
  color: var(--color-muted);
  font-size: 13px;
  letter-spacing: 0.08em;
}

.filter-chip:hover {
  color: var(--color-ink);
}

.filter-chip.active {
  background: transparent;
  border-bottom-color: var(--color-ink);
  color: var(--color-ink);
}

.money {
  color: var(--color-ink);
}
</style>
