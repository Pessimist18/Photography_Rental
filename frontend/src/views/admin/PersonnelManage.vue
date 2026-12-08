<template>
  <div class="page-container">
    <div class="toolbar">
      <div class="toolbar-title">
        <p class="eyebrow">人员资源</p>
        <h1>{{ config.label }}管理</h1>
      </div>
      <div class="toolbar-actions">
        <el-input
          v-model="keyword"
          :placeholder="`搜索${config.label}姓名...`"
          clearable
          class="search-input"
          @keyup.enter="handleSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-button type="primary" @click="handleSearch">搜索</el-button>
        <el-button type="success" @click="openCreateDialog">
          <el-icon><Plus /></el-icon>
          新增{{ config.label }}
        </el-button>
      </div>
    </div>

    <div v-loading="loading" class="table-wrapper">
      <el-table :data="list" border>
        <el-table-column :label="`${config.label}信息`" min-width="220">
          <template #default="{ row }">
            <div class="person-cell">
              <div class="avatar-thumb">
                <el-image v-if="row.avatar" :src="row.avatar" fit="cover">
                  <template #error>
                    <el-icon><component :is="config.icon" /></el-icon>
                  </template>
                </el-image>
                <el-icon v-else><component :is="config.icon" /></el-icon>
              </div>
              <div class="person-text">
                <strong>{{ row.name }}</strong>
                <span>{{ row.description || '暂无简介' }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="日服务费" min-width="110">
          <template #default="{ row }">¥{{ formatPrice(row.dailyPrice) }}</template>
        </el-table-column>
        <el-table-column label="押金" min-width="100">
          <template #default="{ row }">¥{{ formatPrice(row.deposit) }}</template>
        </el-table-column>
        <el-table-column label="状态" min-width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'AVAILABLE' ? 'success' : 'info'">
              {{ row.status === 'AVAILABLE' ? '可预约' : '不可预约' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" min-width="160">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" min-width="150" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" @click="openEditDialog(row)">
              <el-icon><Edit /></el-icon>
              编辑
            </el-button>
            <el-button text type="danger" @click="handleDelete(row)">
              <el-icon><Delete /></el-icon>
              删除
            </el-button>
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

    <el-empty v-if="!loading && list.length === 0" :description="`暂无${config.label}`" />

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? `编辑${config.label}` : `新增${config.label}`"
      width="560px"
      destroy-on-close
    >
      <el-form :model="form" label-position="top" class="personnel-form">
        <el-form-item label="姓名">
          <el-input v-model="form.name" maxlength="100" placeholder="请输入姓名" />
        </el-form-item>
        <el-form-item label="头像地址">
          <el-input v-model="form.avatar" placeholder="选填，支持完整图片 URL" />
        </el-form-item>
        <div class="form-grid">
          <el-form-item label="日服务费">
            <el-input-number
              v-model="form.dailyPrice"
              :min="0"
              :precision="2"
              :step="50"
              controls-position="right"
              class="full-width"
            />
          </el-form-item>
          <el-form-item label="服务押金">
            <el-input-number
              v-model="form.deposit"
              :min="0"
              :precision="2"
              :step="50"
              controls-position="right"
              class="full-width"
            />
          </el-form-item>
        </div>
        <el-form-item label="简介">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="4"
            placeholder="服务方向、经验或作品风格"
          />
        </el-form-item>
        <el-form-item label="预约状态">
          <el-switch
            v-model="form.status"
            active-value="AVAILABLE"
            inactive-value="UNAVAILABLE"
            active-text="可预约"
            inactive-text="不可预约"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">
          {{ editingId ? '保存修改' : '确认新增' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Delete, Edit, Plus, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getPersonnelConfig } from '@/utils/personnel'

const route = useRoute()
const config = computed(() => getPersonnelConfig(route.meta.resourceType))
const loading = ref(false)
const saving = ref(false)
const keyword = ref('')
const list = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const dialogVisible = ref(false)
const editingId = ref(null)

const form = reactive(defaultForm())

function defaultForm() {
  return {
    name: '',
    avatar: '',
    description: '',
    dailyPrice: 0,
    deposit: 0,
    status: 'AVAILABLE'
  }
}

function resetForm(values = {}) {
  Object.assign(form, defaultForm(), values)
}

function formatPrice(value) {
  return Number(value || 0).toFixed(2)
}

function formatDateTime(value) {
  if (!value) return '-'
  return String(value).slice(0, 16).replace('T', ' ')
}

async function loadData() {
  loading.value = true
  try {
    const res = await config.value.getAdminList({
      page: currentPage.value,
      size: pageSize.value,
      keyword: keyword.value.trim() || undefined
    })
    const pageData = res.data || {}
    list.value = pageData.records || []
    total.value = pageData.total || 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  currentPage.value = 1
  loadData()
}

function handleSizeChange() {
  currentPage.value = 1
  loadData()
}

function openCreateDialog() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEditDialog(row) {
  editingId.value = row.id
  resetForm({
    name: row.name,
    avatar: row.avatar || '',
    description: row.description || '',
    dailyPrice: Number(row.dailyPrice || 0),
    deposit: Number(row.deposit || 0),
    status: row.status || 'AVAILABLE'
  })
  dialogVisible.value = true
}

async function handleSave() {
  if (!form.name.trim()) {
    ElMessage.warning('请输入姓名')
    return
  }
  if (form.dailyPrice < 0 || form.deposit < 0) {
    ElMessage.warning('金额不能小于 0')
    return
  }

  saving.value = true
  const payload = {
    name: form.name.trim(),
    avatar: form.avatar.trim() || null,
    description: form.description.trim() || null,
    dailyPrice: form.dailyPrice,
    deposit: form.deposit,
    status: form.status
  }

  try {
    if (editingId.value) {
      await config.value.update(editingId.value, payload)
      ElMessage.success('修改已保存')
    } else {
      await config.value.create(payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    loadData()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '保存失败，请重试')
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除${config.value.label}“${row.name}”？`,
      '删除确认',
      { type: 'warning' }
    )
    await config.value.remove(row.id)
    ElMessage.success('已删除')
    if (list.value.length === 1 && currentPage.value > 1) {
      currentPage.value -= 1
    }
    loadData()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(error.response?.data?.message || '删除失败')
  }
}

watch(() => route.meta.resourceType, () => {
  keyword.value = ''
  currentPage.value = 1
  loadData()
})

onMounted(loadData)
</script>

<style scoped>
.page-container {
  padding: 26px 28px 56px;
  max-width: 1450px;
  margin: 0 auto;
}

.toolbar {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 22px;
}

.eyebrow {
  margin: 0 0 6px;
  color: #60a5fa;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.08em;
}

.toolbar-title h1 {
  margin: 0;
  color: #fff;
  font-size: 26px;
  font-weight: 700;
}

.toolbar-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.search-input {
  width: 260px;
}

.table-wrapper {
  overflow: hidden;
  background: rgba(255, 255, 255, 0.045);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 12px;
}

.person-cell {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.avatar-thumb {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  flex: 0 0 44px;
  overflow: hidden;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.07);
  color: rgba(255, 255, 255, 0.62);
  font-size: 20px;
}

.avatar-thumb :deep(.el-image) {
  width: 100%;
  height: 100%;
}

.person-text {
  min-width: 0;
}

.person-text strong,
.person-text span {
  display: block;
}

.person-text strong {
  color: #fff;
  font-size: 14px;
  font-weight: 600;
}

.person-text span {
  max-width: 240px;
  margin-top: 4px;
  overflow: hidden;
  color: rgba(255, 255, 255, 0.42);
  font-size: 12px;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.pagination {
  justify-content: flex-end;
  margin-top: 18px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.full-width {
  width: 100%;
}

:deep(.el-table) {
  background: transparent !important;
  --el-table-border-color: rgba(255, 255, 255, 0.08);
  --el-table-header-bg-color: rgba(255, 255, 255, 0.05);
  --el-table-tr-bg-color: transparent;
  --el-table-row-hover-bg-color: rgba(59, 130, 246, 0.1);
}

:deep(.el-table th.el-table__cell) {
  background: rgba(15, 23, 42, 0.6) !important;
  color: rgba(255, 255, 255, 0.92) !important;
  border-color: rgba(255, 255, 255, 0.1) !important;
}

:deep(.el-table td.el-table__cell) {
  background: transparent !important;
  color: rgba(255, 255, 255, 0.78) !important;
  border-color: rgba(255, 255, 255, 0.08) !important;
}

:deep(.el-table .el-table__row) {
  background: transparent !important;
}

:deep(.el-table .el-table__body tr:hover > td.el-table__cell) {
  background: rgba(59, 130, 246, 0.1) !important;
}

:deep(.el-table__inner-wrapper::before),
:deep(.el-table__border-left-patch) {
  display: none;
}

:deep(.el-dialog) {
  background: #111c31 !important;
  border: 1px solid rgba(255, 255, 255, 0.1);
}

:deep(.el-dialog__title),
:deep(.el-form-item__label) {
  color: rgba(255, 255, 255, 0.82) !important;
}

:deep(.el-input__wrapper),
:deep(.el-textarea__inner),
:deep(.el-input-number) {
  background: rgba(255, 255, 255, 0.055) !important;
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.1) inset !important;
}

:deep(.el-input__inner),
:deep(.el-textarea__inner) {
  color: rgba(255, 255, 255, 0.9) !important;
}

@media (max-width: 900px) {
  .toolbar {
    align-items: stretch;
    flex-direction: column;
  }

  .toolbar-actions {
    flex-wrap: wrap;
  }

  .search-input {
    width: min(100%, 300px);
  }
}

@media (max-width: 640px) {
  .page-container {
    padding: 22px 16px 48px;
  }

  .toolbar-actions {
    display: grid;
    grid-template-columns: 1fr 1fr;
  }

  .search-input {
    grid-column: 1 / -1;
    width: 100%;
  }

  .form-grid {
    grid-template-columns: 1fr;
    gap: 0;
  }
}
</style>
