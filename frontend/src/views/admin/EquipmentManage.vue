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
    </div>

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

    <el-empty v-if="!loading && list.length === 0" description="暂无器材" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getAdminEquipmentList, updateEquipmentStatus } from '@/api'
import { ElMessage } from 'element-plus'

const loading = ref(false)
const keyword = ref('')
const list = ref([])

function getImageUrl(images) {
  if (!images) return ''
  try {
    const urls = JSON.parse(images)
    return urls && urls[0] ? urls[0] : ''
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
    const res = await getAdminEquipmentList({ keyword: keyword.value.trim() || undefined })
    list.value = res.data || []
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

.search-bar {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
}

.search-input { width: 280px; }

.table-wrapper {
  background: rgba(255,255,255,0.05);
  border: 1px solid rgba(255,255,255,0.08);
  border-radius: 12px;
  overflow: hidden;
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
</style>