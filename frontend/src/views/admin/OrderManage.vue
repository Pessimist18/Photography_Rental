<template>
  <div class="page-container">
    <!-- 状态筛选 -->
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

    <!-- 表格 -->
    <div class="table-wrapper">
      <el-table :data="list" border>
        <el-table-column prop="orderNo" label="订单号" min-width="200" />
        <el-table-column prop="userId" label="用户ID" min-width="80" />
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
              type="success"
              @click="handleApprove(row.id)"
            >通过</el-button>
            <el-button
              v-if="row.status === 'PENDING'"
              size="small"
              type="danger"
              @click="handleReject(row.id)"
            >拒绝</el-button>
            <span v-if="row.status !== 'PENDING'" style="color:rgba(255,255,255,0.3);font-size:13px">—</span>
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
import { getAdminOrderList, approveOrder, rejectOrder } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'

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
  const m = {
    PENDING:'待审核',
    PAID:'已支付',
    RENTING:'租赁中',
    COMPLETED:'已完成',
    CANCELLED:'已取消',
    OVERDUE:'已逾期'
  }
  return m[s] || s
}

function statusTagType(s) {
  const m = {
    PENDING:'warning',
    PAID:'primary',
    RENTING:'info',
    COMPLETED:'success',
    CANCELLED:'danger',
    OVERDUE:'danger'
  }
  return m[s] || ''
}

async function loadData() {
  loading.value = true
  try {
    const res = await getAdminOrderList({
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

async function handleApprove(id) {
  await approveOrder(id)
  ElMessage.success('审批通过')
  loadData()
}

async function handleReject(id) {
  await ElMessageBox.confirm('确定拒绝该订单？', '提示', { type: 'warning' })
  await rejectOrder(id)
  ElMessage.success('已拒绝')
  loadData()
}

onMounted(loadData)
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
  border-color: rgba(255,255,255,0.1) !important;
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
</style>
