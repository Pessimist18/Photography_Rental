<template>
  <div class="page-container">
    <!-- 顶部操作栏 -->
    <div class="toolbar">
      <el-button type="primary" @click="openCreateDialog">
        + 新建维保记录
      </el-button>
      <div class="filter-group">
        <span
          v-for="s in statusOptions"
          :key="s.value"
          :class="['status-tag-filter', activeStatus === s.value ? 'active' : '']"
          @click="selectStatus(s.value)"
        >{{ s.label }}</span>
        <span
          :class="['status-tag-filter', activeStatus === null ? 'active' : '']"
          @click="selectStatus(null)"
        >全部</span>
      </div>
    </div>

    <!-- 表格 -->
    <div class="table-wrapper">
      <el-table :data="list" border>
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column label="器材ID" min-width="100">
          <template #default="{ row }">#{{ row.equipmentId }}</template>
        </el-table-column>
        <el-table-column label="类型" min-width="100">
          <template #default="{ row }">
            <el-tag :type="typeTagType(row.type)">
              {{ typeText(row.type) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
        <el-table-column label="费用" min-width="100">
          <template #default="{ row }">¥{{ row.cost || 0 }}</template>
        </el-table-column>
        <el-table-column label="状态" min-width="100">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)">
              {{ statusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdBy" label="创建人ID" min-width="100" />
        <el-table-column prop="createdAt" label="创建时间" min-width="170">
          <template #default="{ row }">{{ row.createdAt?.slice(0, 16) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'PENDING'"
              size="small"
              type="warning"
              @click="handleAction(row.id, 'IN_PROGRESS')"
            >开始处理</el-button>
            <el-button
              v-if="row.status === 'IN_PROGRESS'"
              size="small"
              type="success"
              @click="handleAction(row.id, 'COMPLETED')"
            >完成</el-button>
            <span v-if="row.status === 'COMPLETED'" style="color:rgba(255,255,255,0.3);font-size:13px">已完成</span>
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

    <el-empty v-if="!loading && list.length === 0" description="暂无维保记录" />

    <!-- 新建弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      title="新建维保记录"
      width="480px"
      :close-on-click-modal="false"
    >
      <el-form :model="form" label-width="90px">
        <el-form-item label="器材ID" required>
          <el-input v-model.number="form.equipmentId" placeholder="输入器材ID" />
        </el-form-item>
        <el-form-item label="类型" required>
          <el-select v-model="form.type" style="width:100%">
            <el-option label="损坏（DAMAGE）" value="DAMAGE" />
            <el-option label="维修（REPAIR）" value="REPAIR" />
            <el-option label="巡检（INSPECTION）" value="INSPECTION" />
          </el-select>
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="填写维保描述" />
        </el-form-item>
        <el-form-item label="费用（元）">
          <el-input-number v-model="form.cost" :min="0" :precision="2" style="width:100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleCreate">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getMaintenanceList, createMaintenanceRecord, updateMaintenanceStatus } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'

const loading = ref(false)
const submitting = ref(false)
const list = ref([])
const activeStatus = ref(null)
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const dialogVisible = ref(false)

const form = ref({
  equipmentId: null,
  type: 'REPAIR',
  description: '',
  cost: 0
})

const statusOptions = [
  { label: '待处理', value: 'PENDING' },
  { label: '进行中', value: 'IN_PROGRESS' },
  { label: '已完成', value: 'COMPLETED' }
]

function statusText(s) {
  const m = { PENDING: '待处理', IN_PROGRESS: '进行中', COMPLETED: '已完成' }
  return m[s] || s
}

function statusTagType(s) {
  const m = { PENDING: 'warning', IN_PROGRESS: 'primary', COMPLETED: 'success' }
  return m[s] || ''
}

function typeText(s) {
  const m = { DAMAGE: '损坏', REPAIR: '维修', INSPECTION: '巡检' }
  return m[s] || s
}

function typeTagType(s) {
  const m = { DAMAGE: 'danger', REPAIR: 'warning', INSPECTION: 'info' }
  return m[s] || ''
}

async function loadData() {
  loading.value = true
  try {
    const res = await getMaintenanceList({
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

function openCreateDialog() {
  form.value = { equipmentId: null, type: 'REPAIR', description: '', cost: 0 }
  dialogVisible.value = true
}

async function handleCreate() {
  if (!form.value.equipmentId) {
    ElMessage.warning('请填写器材ID')
    return
  }
  submitting.value = true
  try {
    await createMaintenanceRecord(form.value)
    ElMessage.success('创建成功')
    dialogVisible.value = false
    currentPage.value = 1
    loadData()
  } finally {
    submitting.value = false
  }
}

async function handleAction(id, newStatus) {
  const label = newStatus === 'IN_PROGRESS' ? '开始处理' : '确认完成'
  await ElMessageBox.confirm(`确定${label}该记录？`, '提示', { type: 'warning' })
  await updateMaintenanceStatus(id, newStatus)
  ElMessage.success('操作成功')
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

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
  flex-wrap: wrap;
  gap: 12px;
}

.filter-group {
  display: flex;
  gap: 10px;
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
</style>
