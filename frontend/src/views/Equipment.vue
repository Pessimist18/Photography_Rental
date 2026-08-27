<template>
  <div class="page-container">
    <!-- 顶部标题栏 -->
    <div class="page-header">
      <h1 class="page-title">器材浏览</h1>
      <div class="search-box">
        <el-input
          v-model="keyword"
          placeholder="搜索器材名称..."
          clearable
          prefix-icon="Search"
          class="search-input"
          @keyup.enter="handleSearch"
        />
        <el-button type="primary" @click="handleSearch">搜索</el-button>
      </div>
    </div>

    <!-- 分类筛选 -->
    <div class="category-filter">
      <span
        v-for="cat in categories"
        :key="cat.id"
        :class="['cat-tag', activeCategory === cat.id ? 'active' : '']"
        @click="selectCategory(cat.id)"
      >
        {{ cat.name }}
      </span>
      <span
        :class="['cat-tag', activeCategory === null ? 'active' : '']"
        @click="selectCategory(null)"
      >
        全部
      </span>
    </div>

    <!-- 器材网格 -->
    <div v-loading="loading" class="equip-grid">
      <div
        v-for="item in list"
        :key="item.id"
        class="equip-card"
        @click="$router.push(`/equipment/${item.id}`)"
      >
        <div class="equip-img">
          <el-image
            v-if="getImageUrl(item.images)"
            :src="getImageUrl(item.images)"
            fit="cover"
            style="width:100%;height:180px;border-radius:10px 10px 0 0"
          >
            <template #error>
              <div class="img-placeholder">📷</div>
            </template>
          </el-image>
          <div v-else class="img-placeholder">📷</div>
          <div class="status-tag" :class="item.status">
            {{ statusText(item.status) }}
          </div>
        </div>
        <div class="equip-info">
          <div class="equip-name">{{ item.name }}</div>
          <div class="equip-brand">{{ item.brand }} · {{ item.model }}</div>
          <div class="equip-meta">
            <span class="stock">库存：{{ item.availableStock }}</span>
            <span class="price">¥{{ item.dailyPrice }}<span>/天</span></span>
          </div>
        </div>
      </div>
    </div>

    <!-- 空状态 -->
    <el-empty v-if="!loading && list.length === 0" description="暂无器材" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getEquipmentList, getCategoryList } from '@/api'

const loading = ref(false)
const keyword = ref('')
const list = ref([])
const categories = ref([])
const activeCategory = ref(null)

function getImageUrl(images) {
  if (!images) return ''
  try {
    const urls = JSON.parse(images)
    return urls && urls[0] ? urls[0] : ''
  } catch {
    return ''
  }
}

function statusText(status) {
  const map = { ON_SALE: '可租', OFF_SALE: '不可租', MAINTENANCE: '维修中' }
  return map[status] || status
}

async function loadData() {
  loading.value = true
  try {
    const params = {}
    if (activeCategory.value !== null) params.categoryId = activeCategory.value
    if (keyword.value.trim()) params.keyword = keyword.value.trim()
    const res = await getEquipmentList(params)
    list.value = res.data || []
  } finally {
    loading.value = false
  }
}

function selectCategory(id) {
  activeCategory.value = id
  loadData()
}

function handleSearch() {
  loadData()
}

onMounted(async () => {
  const catRes = await getCategoryList()
  categories.value = catRes.data
  loadData()
})
</script>

<style scoped>
.page-container {
  padding: 30px 40px;
  max-width: 1400px;
  margin: 0 auto;
}

/* 顶部标题栏 */
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
}

.page-title {
  font-size: 28px;
  font-weight: 700;
  color: #fff;
  margin: 0;
}

.search-box {
  display: flex;
  gap: 10px;
}

.search-input {
  width: 280px;
}

/* 分类筛选 */
.category-filter {
  display: flex;
  gap: 12px;
  margin-bottom: 28px;
  flex-wrap: wrap;
}

.cat-tag {
  padding: 8px 20px;
  background: rgba(255,255,255,0.06);
  border: 1px solid rgba(255,255,255,0.1);
  border-radius: 20px;
  color: rgba(255,255,255,0.7);
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s;
}

.cat-tag:hover {
  border-color: #3b82f6;
  color: #fff;
}

.cat-tag.active {
  background: #3b82f6;
  border-color: #3b82f6;
  color: #fff;
}

/* 器材网格 */
.equip-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 280px));
  gap: 20px;
}

.equip-card {
  background: rgba(255,255,255,0.05);
  border: 1px solid rgba(255,255,255,0.08);
  border-radius: 12px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.25s;
  height: 260px;
  display: flex;
  flex-direction: column;
}

.equip-card:hover {
  transform: translateY(-4px);
  border-color: #3b82f6;
  box-shadow: 0 8px 30px rgba(59,130,246,0.15);
}

.equip-img {
  position: relative;
  overflow: hidden;
}

.img-placeholder {
  width: 100%;
  height: 140px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255,255,255,0.05);
  font-size: 40px;
  flex-shrink: 0;
}

.status-tag {
  position: absolute;
  top: 10px;
  right: 10px;
  padding: 4px 10px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;
}

.status-tag.ON_SALE {
  background: rgba(34,197,94,0.2);
  color: #22c55e;
}

.status-tag.OFF_SALE,
.status-tag.MAINTENANCE {
  background: rgba(239,68,68,0.2);
  color: #ef4444;
}

.equip-info {
  padding: 12px 14px;
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
}

.equip-name {
  color: #fff;
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.equip-brand {
  color: rgba(255,255,255,0.4);
  font-size: 12px;
  margin-bottom: 12px;
}

.equip-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.stock {
  color: rgba(255,255,255,0.5);
  font-size: 13px;
}

.price {
  color: #f59e0b;
  font-size: 18px;
  font-weight: 700;
}

.price span {
  font-size: 12px;
  color: rgba(255,255,255,0.4);
  font-weight: 400;
}
</style>