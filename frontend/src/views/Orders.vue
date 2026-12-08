<template>
  <div class="page-container">
    <div class="filter-bar">
      <span
        v-for="s in statusOptions"
        :key="s.value"
        :class="['status-tag-filter', activeStatus === s.value ? 'active' : '']"
        @click="selectStatus(s.value)"
      >
        {{ s.label }}
      </span>
      <span :class="['status-tag-filter', activeStatus === null ? 'active' : '']" @click="selectStatus(null)">
        全部
      </span>
    </div>

    <div v-loading="loading" class="table-wrapper">
      <el-table :data="list" border>
        <el-table-column prop="orderNo" label="订单号" min-width="200" />
        <el-table-column label="总金额" min-width="100">
          <template #default="{ row }">¥{{ row.totalAmount }}</template>
        </el-table-column>
        <el-table-column label="押金" min-width="100">
          <template #default="{ row }">¥{{ row.depositAmount }}</template>
        </el-table-column>
        <el-table-column label="实付" min-width="100">
          <template #default="{ row }">¥{{ row.actualAmount }}</template>
        </el-table-column>
        <el-table-column label="状态" min-width="90">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" class="status-tag">
              {{ statusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="开始时间" min-width="155">
          <template #default="{ row }">{{ row.startTime?.slice(0,16) }}</template>
        </el-table-column>
        <el-table-column label="结束时间" min-width="155">
          <template #default="{ row }">{{ row.endTime?.slice(0,16) }}</template>
        </el-table-column>
        <el-table-column label="操作" min-width="140" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'PENDING'"
              size="small"
              type="danger"
              @click="handleCancel(row.id)"
            >取消</el-button>
            <el-button
              v-if="row.status === 'RENTING' || row.status === 'OVERDUE'"
              size="small"
              type="success"
              @click="handleComplete(row.id)"
            >归还</el-button>
            <span
              v-if="row.status !== 'PENDING' && row.status !== 'RENTING' && row.status !== 'OVERDUE'"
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
      class="pagination"
      @current-change="loadData"
      @size-change="handleSizeChange"
    />

    <el-empty v-if="!loading && list.length === 0" description="暂无订单" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getMyOrders, cancelOrder, completeOrder } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const list = ref([])
const activeStatus = ref(null)
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

const statusOptions = [
  { label: '待审核', value: 'PENDING' },
  { label: '已支付', value: 'PAID' },
  { label: '租赁中', value: 'RENTING' },
  { label: '已完成', value: 'COMPLETED' },
  { label: '已取消', value: 'CANCELLED' },
  { label: '已逾期', value: 'OVERDUE' }
]

function statusText(s) {
  const m = { PENDING:'待审核',PAID:'已支付',RENTING:'租赁中',COMPLETED:'已完成',CANCELLED:'已取消',OVERDUE:'已逾期' }
  return m[s] || s
}

function statusTagType(s) {
  const m = { PENDING:'warning',PAID:'primary',RENTING:'info',COMPLETED:'success',CANCELLED:'danger',OVERDUE:'danger' }
  return m[s] || ''
}

async function loadData() {
  if (!userStore.isLogin) return
  loading.value = true
  try {
    const res = await getMyOrders({
      page: currentPage.value,
      size: pageSize.value,
      status: activeStatus.value || undefined
    })
    const pageData = res.data || {}
    list.value = pageData.records || []
    total.value = pageData.total || 0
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
  await ElMessageBox.confirm('确定取消该订单？', '提示', { type: 'warning' })
  try {
    await cancelOrder(id)
    ElMessage.success('已取消')
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '取消失败')
    return
  }
  loadData()
}

async function handleComplete(id) {
  await ElMessageBox.confirm('确认完成该预约？', '提示', { type: 'warning' })
  try {
    await completeOrder(id)
    ElMessage.success('预约已完成')
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '归还失败')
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
.page-container {
  padding: 24px;
  max-width: 1400px;
  margin: 0 auto;
}

.filter-bar {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.status-tag-filter {
  padding: 6px 16px;
  background: rgba(255,255,255,0.06);
  border: 1px solid rgba(255,255,255,0.1);
  border-radius: 20px;
  color: rgba(255,255,255,0.6);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}

.status-tag-filter:hover { border-color: #3b82f6; color: #fff; }
.status-tag-filter.active { background: #3b82f6; border-color: #3b82f6; color: #fff; }

.table-wrapper {
  background: rgba(255,255,255,0.05);
  border: 1px solid rgba(255,255,255,0.08);
  border-radius: 12px;
  overflow: hidden;
}

.pagination {
  margin-top: 18px;
  justify-content: flex-end;
}

:deep(.el-table) {
  background: transparent !important;
  --el-table-border-color: rgba(255,255,255,0.08);
  --el-table-header-bg-color: rgba(255,255,255,0.05);
}

:deep(.el-table th.el-table__cell) {
  background: rgba(15, 23, 42, 0.6) !important;
  color: rgba(255, 255, 255, 0.95) !important;
  border-color: rgba(255, 255, 255, 0.1) !important;
}

:deep(.el-table td.el-table__cell) {
  background: transparent !important;
  color: rgba(255,255,255,0.8) !important;
  border-color: rgba(255,255,255,0.08) !important;
}

:deep(.el-table .el-table__row) {
  background: transparent !important;
}

:deep(.el-table--striped .el-table__row:nth-child(even)) {
  background: rgba(255,255,255,0.02) !important;
}

.status-tag { font-size: 12px; }
.empty-action { color: rgba(255,255,255,0.3); font-size: 13px; }
</style>
