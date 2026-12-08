<template>
  <div class="page-container">
    <!-- 搜索栏 -->
    <div class="search-bar">
      <el-input
        v-model="keyword"
        placeholder="搜索器材名称..."
        clearable
        class="search-input"
        @keyup.enter="handleSearch"
      />
      <el-button type="primary" @click="handleSearch">搜索</el-button>

      <!-- 上传图片按钮（打开选择弹窗） -->
      <el-button type="success" @click="showSelectDialog = true" :loading="uploading">
        <el-icon><Upload /></el-icon> 上传图片
      </el-button>
    </div>

    <!-- 器材选择弹窗 -->
    <el-dialog v-model="showSelectDialog" title="选择器材上传图片" width="500px" :before-close="closeDialog">
      <div class="select-form">
        <el-form label-width="80px">
          <el-form-item label="选择器材">
            <el-select
              v-model="selectedEquipmentId"
              placeholder="请选择器材"
              style="width:100%"
              filterable
            >
              <el-option
                v-for="eq in list"
                :key="eq.id"
                :label="eq.name"
                :value="eq.id"
              >
                <span>{{ eq.name }}</span>
                <span style="color:#888;font-size:12px;margin-left:8px">{{ eq.brand }} · {{ eq.model }}</span>
              </el-option>
            </el-select>
          </el-form-item>
          <el-form-item label="上传图片">
            <input
              ref="fileInput"
              type="file"
              accept="image/jpeg,image/png,image/gif"
              style="display:none"
              @change="onFileSelected"
            />
            <el-button @click="$refs.fileInput.click()" :disabled="!selectedEquipmentId">
              {{ selectedFile ? selectedFile.name : '选择文件' }}
            </el-button>
            <span v-if="selectedFile" class="file-name">{{ selectedFile.name }}</span>
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="closeDialog">取消</el-button>
        <el-button type="primary" :loading="uploading" :disabled="!selectedEquipmentId || !selectedFile" @click="doUpload">
          确认上传
        </el-button>
      </template>
    </el-dialog>

    <!-- 表格 -->
    <div class="table-wrapper">
      <el-table :data="list" border>
        <el-table-column prop="name" label="器材名称" min-width="160">
          <template #default="{ row }">
            <div class="name-cell">
              <div class="img-thumb">
                <img v-if="getImageUrl(row.images)" :src="getImageUrl(row.images)" alt="" />
                <span v-else>📷</span>
              </div>
              <span>{{ row.name }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="brand" label="品牌" min-width="120" />
        <el-table-column prop="model" label="型号" min-width="120" />
        <el-table-column label="日租金" min-width="100">
          <template #default="{ row }">¥{{ row.dailyPrice }}</template>
        </el-table-column>
        <el-table-column label="押金" min-width="100">
          <template #default="{ row }">¥{{ row.deposit }}</template>
        </el-table-column>
        <el-table-column label="库存" min-width="90">
          <template #default="{ row }">
            <span class="stock">{{ row.availableStock }}/{{ row.stock }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" min-width="100">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" class="status-tag">
              {{ statusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="100" fixed="right">
          <template #default="{ row }">
            <el-button
              size="small"
              :type="row.status === 'ON_SALE' ? 'danger' : 'success'"
              @click="handleStatus(row.id, row.status === 'ON_SALE' ? 'OFF_SALE' : 'ON_SALE')"
            >
              {{ row.status === 'ON_SALE' ? '下架' : '上架' }}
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

    <el-empty v-if="!loading && list.length === 0" description="暂无器材" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getAdminEquipmentList, updateEquipmentStatus, uploadImage } from '@/api'
import { ElMessage } from 'element-plus'
import { Upload } from '@element-plus/icons-vue'

const loading = ref(false)
const keyword = ref('')
const list = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const uploading = ref(false)
const showSelectDialog = ref(false)
const selectedEquipmentId = ref(null)
const selectedFile = ref(null)

function getImageUrl(images) {
  if (!images) return ''
  try {
    const urls = JSON.parse(images)
    return urls && urls.length > 0 ? urls[urls.length - 1] : ''
  } catch { return '' }
}

function statusText(s) {
  const m = { ON_SALE: '上架', OFF_SALE: '下架', MAINTENANCE: '维修中' }
  return m[s] || s
}

function statusTagType(s) {
  const m = { ON_SALE: 'success', OFF_SALE: 'danger', MAINTENANCE: 'warning' }
  return m[s] || ''
}

async function loadData() {
  loading.value = true
  try {
    const res = await getAdminEquipmentList({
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

async function handleStatus(id, newStatus) {
  await updateEquipmentStatus(id, newStatus)
  ElMessage.success(newStatus === 'ON_SALE' ? '上架成功' : '下架成功')
  loadData()
}

function handleSearch() {
  currentPage.value = 1
  loadData()
}

function handleSizeChange() {
  currentPage.value = 1
  loadData()
}

function onFileSelected(e) {
  const file = e.target.files[0]
  if (!file) return
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过 5MB')
    e.target.value = ''
    selectedFile.value = null
    return
  }
  selectedFile.value = file
}

function closeDialog() {
  showSelectDialog.value = false
  selectedEquipmentId.value = null
  selectedFile.value = null
}

async function doUpload() {
  if (!selectedEquipmentId.value || !selectedFile.value) return
  uploading.value = true
  try {
    const form = new FormData()
    form.append('file', selectedFile.value)
    form.append('equipmentId', selectedEquipmentId.value)
    await uploadImage(form)
    ElMessage.success('图片上传成功')
    closeDialog()
    loadData()
  } catch (err) {
    ElMessage.error(err.response?.data?.message || '上传失败，请重试')
  } finally {
    uploading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.page-container {
  padding: 24px;
  max-width: 1400px;
  margin: 0 auto;
}

.search-bar {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
  align-items: center;
}

.search-input { width: 280px; }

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

.name-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.img-thumb {
  width: 40px;
  height: 40px;
  border-radius: 6px;
  background: rgba(255,255,255,0.08);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  flex-shrink: 0;
  overflow: hidden;
}

.img-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.stock { color: rgba(255,255,255,0.5); font-size: 13px; }

.status-tag { font-size: 12px; }

.select-form { padding: 8px 0; }
.file-name { margin-left: 12px; color: rgba(255,255,255,0.6); font-size: 13px; }

:deep(.el-dialog) {
  background: rgba(15, 23, 42, 0.95) !important;
  border: 1px solid rgba(255,255,255,0.1) !important;
  backdrop-filter: blur(8px);
}

:deep(.el-dialog__header) {
  border-bottom: 1px solid rgba(255,255,255,0.08);
}

:deep(.el-dialog__title) {
  color: rgba(255,255,255,0.95) !important;
}

:deep(.el-dialog__body) {
  color: rgba(255,255,255,0.8);
}

:deep(.el-dialog__footer) {
  border-top: 1px solid rgba(255,255,255,0.08);
}

:deep(.el-form-item__label) {
  color: rgba(255,255,255,0.7) !important;
}

:deep(.el-input__wrapper), :deep(.el-select .el-input__wrapper) {
  background: rgba(255,255,255,0.06) !important;
  box-shadow: 0 0 0 1px rgba(255,255,255,0.1) !important;
}

:deep(.el-input__inner) {
  color: rgba(255,255,255,0.9) !important;
}

:deep(.el-select .el-input__inner) {
  color: rgba(255,255,255,0.9) !important;
}

:deep(.el-popper .el-select-dropdown__item) {
  color: rgba(255,255,255,0.8) !important;
}

:deep(.el-popper .el-select-dropdown__item.hover) {
  background: rgba(59,130,246,0.15) !important;
}

:deep(.el-divider) {
  border-color: rgba(255,255,255,0.08) !important;
}

:deep(.el-dialog__close) {
  color: rgba(255,255,255,0.5) !important;
}

:deep(.el-dialog__close:hover) {
  color: rgba(255,255,255,0.9) !important;
}

</style>
