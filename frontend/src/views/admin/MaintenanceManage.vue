<template>
  <div class="admin-page">
    <div class="admin-toolbar">
      <el-button type="primary" @click="openCreateDialog">
        新建维保记录
      </el-button>
      <div class="filter-chips maintenance-chips">
        <span
          v-for="s in statusOptions"
          :key="s.value"
          :class="['filter-chip', activeStatus === s.value ? 'active' : '']"
          @click="selectStatus(s.value)"
        >{{ s.label }}</span>
        <span
          :class="['filter-chip', activeStatus === null ? 'active' : '']"
          @click="selectStatus(null)"
        >全部</span>
      </div>
    </div>

    <div class="table-card" v-loading="loading">
      <el-table :data="list" border class="admin-table">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column label="器材ID" min-width="100">
          <template #default="{ row }">#{{ row.equipmentId }}</template>
        </el-table-column>
        <el-table-column label="类型" min-width="100">
          <template #default="{ row }">
            <StatusTag :status="row.type" />
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
        <el-table-column label="费用" min-width="100">
          <template #default="{ row }">¥{{ row.cost || 0 }}</template>
        </el-table-column>
        <el-table-column label="状态" min-width="100">
          <template #default="{ row }">
            <StatusTag :status="row.status" />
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
            <span v-if="row.status === 'COMPLETED'" class="empty-action">已完成</span>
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

    <el-empty v-if="!loading && list.length === 0" description="暂无维保记录" />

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
import StatusTag from '@/components/StatusTag.vue'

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
.maintenance-chips {
  margin-bottom: 0;
}
</style>
