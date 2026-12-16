<template>
  <div class="admin-page">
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

    <div class="table-card" v-loading="loading">
      <el-table :data="list" border class="admin-table">
        <el-table-column label="类型" min-width="74">
          <template #default="{ row }">{{ getOrderResourceTypesText(row) }}</template>
        </el-table-column>
        <el-table-column label="名称" min-width="140">
          <template #default="{ row }">{{ getOrderResourceNamesText(row) }}</template>
        </el-table-column>
        <el-table-column prop="userId" label="用户ID" min-width="64" />
        <el-table-column label="总金额" min-width="84">
          <template #default="{ row }">¥{{ row.totalAmount }}</template>
        </el-table-column>
        <el-table-column label="押金" min-width="84">
          <template #default="{ row }">¥{{ row.depositAmount }}</template>
        </el-table-column>
        <el-table-column label="含押金应付" min-width="96">
          <template #default="{ row }">¥{{ row.actualAmount }}</template>
        </el-table-column>
        <el-table-column label="状态" min-width="84">
          <template #default="{ row }">
            <StatusTag :status="row.status" />
          </template>
        </el-table-column>
        <el-table-column label="开始时间" min-width="150">
          <template #default="{ row }">{{ row.startTime?.slice(0,16) }}</template>
        </el-table-column>
        <el-table-column label="结束时间" min-width="150">
          <template #default="{ row }">{{ row.endTime?.slice(0,16) }}</template>
        </el-table-column>
        <el-table-column label="操作" min-width="196" fixed="right">
          <template #default="{ row }">
            <el-button
              size="small"
              type="primary"
              @click="router.push(`/admin/orders/${row.id}`)"
            >详情</el-button>
            <el-button
              v-if="canReviewOrder(row)"
              size="small"
              type="success"
              @click="handleApprove(row.id)"
            >通过</el-button>
            <el-button
              v-if="canReviewOrder(row)"
              size="small"
              type="danger"
              @click="handleReject(row.id)"
            >拒绝</el-button>
            <el-button
              v-if="canAdminCompleteOrder(row)"
              size="small"
              type="warning"
              @click="handleComplete(row.id)"
            >完成归还</el-button>
            <span v-if="!canReviewOrder(row) && !canAdminCompleteOrder(row)" class="empty-action">—</span>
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

    <el-empty v-if="!loading && list.length === 0" description="暂无订单" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getAdminOrderList, approveOrder, rejectOrder, adminCompleteOrder } from '@/api'
import { getResponseMessage, shouldShowError } from '@/api/requestError'
import {
  canReviewOrder,
  canAdminCompleteOrder,
  getOrderResourceNamesText,
  getOrderResourceTypesText
} from '@/utils/orderRules'
import { ElMessage, ElMessageBox } from 'element-plus'
import StatusTag from '@/components/StatusTag.vue'

const router = useRouter()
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
  try {
    await approveOrder(id)
    ElMessage.success('审批通过')
    await loadData()
  } catch (e) {
    if (e === 'cancel' || e === 'close') return
    if (shouldShowError(e)) {
      ElMessage.error(getResponseMessage(e, '审批失败'))
    }
  }
}

async function handleReject(id) {
  try {
    await ElMessageBox.confirm('确定拒绝该订单？', '提示', { type: 'warning' })
    await rejectOrder(id)
    ElMessage.success('已拒绝')
    await loadData()
  } catch (e) {
    if (e === 'cancel' || e === 'close') return
    if (shouldShowError(e)) {
      ElMessage.error(getResponseMessage(e, '拒绝失败'))
    }
  }
}

async function handleComplete(id) {
  try {
    await ElMessageBox.confirm(
      '确定将该订单标记为已完成归还？关联档期会同步释放。',
      '完成归还',
      { type: 'warning', confirmButtonText: '确认归还', cancelButtonText: '取消' }
    )
    await adminCompleteOrder(id)
    ElMessage.success('已完成归还')
    await loadData()
  } catch (e) {
    if (e === 'cancel' || e === 'close') return
    if (shouldShowError(e)) {
      ElMessage.error(getResponseMessage(e, '归还失败'))
    }
  }
}

onMounted(loadData)
</script>
