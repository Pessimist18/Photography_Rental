<template>
  <div class="page-container" data-testid="admin-equipment-page">
    <div class="toolbar">
      <div class="search-group">
        <el-input
          v-model="keyword"
          placeholder="搜索器材名称"
          clearable
          class="search-input"
          data-testid="equipment-search"
          @keyup.enter="handleSearch"
        />
        <el-button :icon="Search" @click="handleSearch">搜索</el-button>
      </div>
      <div class="action-group">
        <el-button :icon="FolderOpened" @click="router.push('/admin/categories')">
          分类管理
        </el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">
          新增器材
        </el-button>
      </div>
    </div>

    <div class="table-wrapper" v-loading="loading">
      <el-table :data="list" border class="admin-table">
        <el-table-column prop="name" label="器材" min-width="220">
          <template #default="{ row }">
            <div class="name-cell">
              <div class="img-thumb">
                <img v-if="getImageUrl(row.images)" :src="getImageUrl(row.images)" alt="" />
                <el-icon v-else><Picture /></el-icon>
              </div>
              <div>
                <div class="equipment-name">{{ row.name }}</div>
                <div class="equipment-meta">{{ row.brand || '-' }} · {{ row.model || '-' }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="分类" min-width="120">
          <template #default="{ row }">{{ categoryName(row.categoryId) }}</template>
        </el-table-column>
        <el-table-column label="日租金" min-width="100">
          <template #default="{ row }">¥{{ money(row.dailyPrice) }}</template>
        </el-table-column>
        <el-table-column label="押金" min-width="100">
          <template #default="{ row }">¥{{ money(row.deposit) }}</template>
        </el-table-column>
        <el-table-column label="可用/总库存" min-width="140">
          <template #default="{ row }">
            <div>
              <span class="stock">{{ row.availableStock }}/{{ row.stock }}</span>
            </div>
            <div class="stock-period">{{ stockPeriodText(row) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" min-width="100">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)">
              {{ statusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="300" fixed="right">
          <template #default="{ row }">
            <el-button size="small" :icon="Edit" @click="openEdit(row)">编辑</el-button>
            <el-button size="small" :icon="Refresh" @click="openStock(row)">库存</el-button>
            <el-button size="small" type="success" :icon="Upload" @click="openUpload(row)">
              图片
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

    <el-dialog
      v-model="formDialogVisible"
      :title="editingId ? '编辑器材' : '新增器材'"
      width="680px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="器材名称" prop="name">
              <el-input v-model="form.name" data-testid="equipment-name-input" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="分类" prop="categoryId">
              <el-select v-model="form.categoryId" placeholder="选择分类" style="width:100%">
                <el-option
                  v-for="item in categories"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="品牌" prop="brand">
              <el-input v-model="form.brand" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="型号" prop="model">
              <el-input v-model="form.model" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="日租金" prop="dailyPrice">
              <el-input-number
                v-model="form.dailyPrice"
                :min="0.01"
                :precision="2"
                :step="10"
                controls-position="right"
                style="width:100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="押金" prop="deposit">
              <el-input-number
                v-model="form.deposit"
                :min="0"
                :precision="2"
                :step="10"
                controls-position="right"
                style="width:100%"
              />
            </el-form-item>
          </el-col>
          <el-col v-if="!editingId" :span="12">
            <el-form-item label="初始库存" prop="stock">
              <el-input-number
                v-model="form.stock"
                :min="0"
                :precision="0"
                controls-position="right"
                style="width:100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-select v-model="form.status" style="width:100%">
                <el-option label="上架" value="ON_SALE" />
                <el-option label="下架" value="OFF_SALE" />
                <el-option label="维修中" value="MAINTENANCE" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="描述" prop="description">
              <el-input v-model="form.description" type="textarea" :rows="3" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="formDialogVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="saving"
          :disabled="saving"
          data-testid="equipment-form-submit"
          @click="submitForm"
        >
          保存
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="stockDialogVisible" title="调整库存容量" width="480px">
      <el-alert
        type="info"
        :closable="false"
        show-icon
        title="新库存不得低于 BOOKED / ACTIVE 档期的并发占用峰值"
        class="dialog-alert"
      />
      <el-form label-width="90px">
        <el-form-item label="器材">
          <span>{{ stockTarget.name }}</span>
        </el-form-item>
        <el-form-item label="新库存">
          <el-input-number
            v-model="stockValue"
            :min="0"
            :precision="0"
            controls-position="right"
            style="width:180px"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="stockDialogVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="stockSaving"
          :disabled="stockSaving"
          @click="submitStock"
        >
          保存库存
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="uploadDialogVisible" title="上传器材图片" width="500px">
      <el-form label-width="90px">
        <el-form-item label="器材">
          <span>{{ uploadTarget.name }}</span>
        </el-form-item>
        <el-form-item label="图片文件">
          <input
            ref="fileInput"
            type="file"
            accept="image/jpeg,image/png,image/gif"
            style="display:none"
            @change="onFileSelected"
          />
          <el-button :icon="Upload" @click="$refs.fileInput.click()">选择文件</el-button>
          <span v-if="selectedFile" class="file-name">{{ selectedFile.name }}</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="closeUpload">取消</el-button>
        <el-button
          type="primary"
          :loading="uploading"
          :disabled="!selectedFile || uploading"
          @click="doUpload"
        >
          上传
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  adjustEquipmentStock,
  createEquipment,
  getAdminCategoryList,
  getAdminEquipmentList,
  updateEquipment,
  uploadImage
} from '@/api'
import { getResponseMessage, shouldShowError } from '@/api/requestError'
import { ElMessage } from 'element-plus'
import { Edit, FolderOpened, Picture, Plus, Refresh, Search, Upload } from '@element-plus/icons-vue'
import { toWhiteEquipmentImage } from '@/utils/equipmentImages'

const router = useRouter()
const loading = ref(false)
const saving = ref(false)
const stockSaving = ref(false)
const uploading = ref(false)
const keyword = ref('')
const list = ref([])
const categories = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const formDialogVisible = ref(false)
const stockDialogVisible = ref(false)
const uploadDialogVisible = ref(false)
const editingId = ref(null)
const selectedFile = ref(null)
const fileInput = ref(null)
const stockValue = ref(0)
const stockTarget = ref({})
const uploadTarget = ref({})
const formRef = ref(null)

const emptyForm = () => ({
  categoryId: null,
  name: '',
  brand: '',
  model: '',
  description: '',
  dailyPrice: 100,
  deposit: 0,
  stock: 1,
  status: 'ON_SALE'
})
const form = reactive(emptyForm())

const rules = {
  name: [{ required: true, message: '请输入器材名称', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  dailyPrice: [{ required: true, type: 'number', message: '请输入日租金', trigger: 'change' }],
  deposit: [{ required: true, type: 'number', message: '请输入押金', trigger: 'change' }],
  stock: [{ required: true, type: 'number', message: '请输入库存', trigger: 'change' }]
}

function getImageUrl(images) {
  if (!images) return ''
  try {
    const urls = JSON.parse(images)
    return urls && urls.length > 0 ? toWhiteEquipmentImage(urls[0]) : ''
  } catch {
    return ''
  }
}

function categoryName(categoryId) {
  return categories.value.find(item => item.id === categoryId)?.name || '-'
}

function money(value) {
  const number = Number(value)
  return Number.isFinite(number) ? number.toFixed(2) : value
}

function statusText(status) {
  const map = { ON_SALE: '上架', OFF_SALE: '下架', MAINTENANCE: '维修中' }
  return map[status] || status
}

function statusTagType(status) {
  const map = { ON_SALE: 'success', OFF_SALE: 'info', MAINTENANCE: 'warning' }
  return map[status] || ''
}

function stockPeriodText(row) {
  if (!row.stockPeriodStart || !row.stockPeriodEnd) return '近7天最低可用'
  return `${formatPeriod(row.stockPeriodStart)} 至 ${formatPeriod(row.stockPeriodEnd)}`
}

function formatPeriod(value) {
  return String(value).slice(0, 16).replace('T', ' ')
}

async function loadCategories() {
  const res = await getAdminCategoryList()
  categories.value = res.data || []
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
  } catch (error) {
    if (shouldShowError(error)) {
      ElMessage.error(getResponseMessage(error, '器材列表加载失败'))
    }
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

function resetForm() {
  Object.assign(form, emptyForm())
  editingId.value = null
  formRef.value?.clearValidate()
}

function openCreate() {
  resetForm()
  form.categoryId = categories.value[0]?.id || null
  formDialogVisible.value = true
}

function openEdit(row) {
  resetForm()
  editingId.value = row.id
  Object.assign(form, {
    categoryId: row.categoryId,
    name: row.name,
    brand: row.brand || '',
    model: row.model || '',
    description: row.description || '',
    dailyPrice: Number(row.dailyPrice),
    deposit: Number(row.deposit),
    status: row.status
  })
  formDialogVisible.value = true
}

async function submitForm() {
  if (saving.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    const payload = {
      categoryId: form.categoryId,
      name: form.name,
      brand: form.brand,
      model: form.model,
      description: form.description,
      dailyPrice: form.dailyPrice,
      deposit: form.deposit,
      status: form.status
    }
    if (editingId.value) {
      await updateEquipment(editingId.value, payload)
      ElMessage.success('器材已更新')
    } else {
      await createEquipment({ ...payload, stock: form.stock })
      ElMessage.success('器材已新增')
    }
    formDialogVisible.value = false
    await loadData()
  } catch (error) {
    if (shouldShowError(error)) {
      ElMessage.error(getResponseMessage(error, '保存器材失败'))
    }
  } finally {
    saving.value = false
  }
}

function openStock(row) {
  stockTarget.value = row
  stockValue.value = row.capacityStock ?? row.stock
  stockDialogVisible.value = true
}

async function submitStock() {
  if (stockSaving.value) return
  stockSaving.value = true
  try {
    await adjustEquipmentStock(stockTarget.value.id, stockValue.value)
    ElMessage.success('库存已调整')
    stockDialogVisible.value = false
    await loadData()
  } catch (error) {
    if (shouldShowError(error)) {
      ElMessage.error(getResponseMessage(error, '库存调整失败'))
    }
  } finally {
    stockSaving.value = false
  }
}

function openUpload(row) {
  uploadTarget.value = row
  selectedFile.value = null
  if (fileInput.value) fileInput.value.value = ''
  uploadDialogVisible.value = true
}

function closeUpload() {
  uploadDialogVisible.value = false
  uploadTarget.value = {}
  selectedFile.value = null
  if (fileInput.value) fileInput.value.value = ''
}

function onFileSelected(event) {
  const file = event.target.files[0]
  if (!file) return
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过 5MB')
    event.target.value = ''
    selectedFile.value = null
    return
  }
  if (!['image/jpeg', 'image/png', 'image/gif'].includes(file.type)) {
    ElMessage.warning('只支持 jpg/png/gif 图片')
    event.target.value = ''
    selectedFile.value = null
    return
  }
  selectedFile.value = file
}

async function doUpload() {
  if (!selectedFile.value || !uploadTarget.value.id) return
  uploading.value = true
  try {
    const data = new FormData()
    data.append('file', selectedFile.value)
    data.append('equipmentId', uploadTarget.value.id)
    await uploadImage(data)
    ElMessage.success('图片上传成功')
    closeUpload()
    await loadData()
  } catch (error) {
    if (shouldShowError(error)) {
      ElMessage.error(getResponseMessage(error, '上传失败'))
    }
  } finally {
    uploading.value = false
  }
}

onMounted(async () => {
  await Promise.all([loadCategories(), loadData()])
})
</script>

<style scoped>
.page-container {
  padding: var(--page-padding);
  max-width: 1440px;
  margin: 0 auto;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  margin-bottom: var(--space-5);
  flex-wrap: wrap;
}

.search-group,
.action-group {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.search-input {
  width: 280px;
}

.table-wrapper {
  background: var(--color-surface);
  border: var(--border-width) solid var(--color-border);
  border-radius: var(--radius-md);
  overflow: hidden;
}

.pagination {
  margin-top: var(--space-5);
  justify-content: flex-end;
}

.name-cell {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.img-thumb {
  width: 42px;
  height: 42px;
  border-radius: var(--radius-sm);
  background-color: #ffffff;
  color: var(--color-text-secondary);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  overflow: hidden;
}

.img-thumb img {
  width: 100%;
  height: 100%;
  object-fit: contain;
  object-position: center center;
  filter: none;
}

.equipment-name {
  color: var(--color-text);
  font-weight: 600;
}

.equipment-meta,
.stock,
.stock-period,
.file-name {
  color: var(--color-text-secondary);
  font-size: var(--text-xs);
}

.stock-period {
  margin-top: 2px;
}

.file-name {
  margin-left: var(--space-3);
}

.dialog-alert {
  margin-bottom: var(--space-5);
}

@media (max-width: 768px) {
  .toolbar,
  .search-group,
  .action-group {
    align-items: stretch;
    flex-direction: column;
  }

  .search-input {
    width: 100%;
  }

  .pagination {
    justify-content: center;
  }
}
</style>
