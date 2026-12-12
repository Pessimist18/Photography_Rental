<template>
  <div class="equipment-page" data-testid="equipment-page">
    <div class="container">
      <nav class="breadcrumb" aria-label="面包屑导航">
        <router-link to="/home" class="breadcrumb-link">首页</router-link>
        <span class="breadcrumb-separator" aria-hidden="true">/</span>
        <span class="breadcrumb-current" aria-current="page">摄影器材</span>
      </nav>

      <header class="page-head">
        <div class="page-heading">
          <p class="eyebrow">Equipment Rental</p>
          <h1 class="page-title">摄影器材</h1>
          <p class="page-subtitle">按品牌、分类与价格筛选专业器材。租金按天计费，库存为未来 7 天最低可用量。</p>
        </div>
        <div class="page-search">
          <el-input
            v-model="keywordInput"
            placeholder="搜索器材名称"
            clearable
            :prefix-icon="Search"
            class="search-input"
            aria-label="搜索器材名称"
            @keyup.enter="commitSearch"
            @clear="commitSearch"
          />
          <el-button type="primary" data-testid="search-submit" @click="commitSearch">搜索</el-button>
        </div>
      </header>

      <div class="shop-shell">
        <aside class="filter-sidebar" aria-label="器材筛选">
          <EquipmentFilterPanel
            :filters="filters"
            :categories="categoryOptions"
            :brand-options="brandOptions"
            :price-bounds="priceBounds"
            :all-count="allCount"
            @select-category="selectCategory"
            @toggle-brand="toggleBrand"
            @apply-price="applyPrice"
          />
          <button
            v-if="hasActiveFilters"
            type="button"
            class="filter-reset"
            data-testid="filter-reset"
            @click="resetFilters"
          >
            重置筛选
          </button>
        </aside>

        <section class="shop-main">
          <div class="shop-toolbar">
            <button
              type="button"
              class="filter-toggle"
              data-testid="filter-toggle"
              @click="drawerOpen = true"
            >
              筛选
            </button>
            <p v-if="!initialLoading" class="result-count" data-testid="result-count">
              共 {{ total }} 件器材
            </p>
            <div class="toolbar-controls">
              <label class="select-field">
                <span class="select-label">排序</span>
                <select v-model="sortModel" class="sort-select" data-testid="sort-select" aria-label="排序方式">
                  <option v-for="option in SORT_OPTIONS" :key="option.value" :value="option.value">
                    {{ option.label }}
                  </option>
                </select>
              </label>
            </div>
          </div>

          <div v-if="activeChips.length" class="active-chips" aria-label="已选筛选条件">
            <button
              v-for="chip in activeChips"
              :key="chip.key"
              type="button"
              class="chip"
              @click="removeChip(chip)"
            >
              {{ chip.label }}<span class="chip-remove" aria-hidden="true">×</span>
            </button>
          </div>

          <AsyncSection
            :loading="initialLoading"
            :error="loadError"
            :empty="showEmpty"
            loading-label="正在加载器材"
            empty-label="暂无符合条件的器材"
            @retry="retryLoad"
          >
            <template #loading>
              <div class="skeleton-grid" aria-hidden="true">
                <div v-for="index in SKELETON_COUNT" :key="index" class="skeleton-card">
                  <div class="skeleton-media"></div>
                  <div class="skeleton-line wide"></div>
                  <div class="skeleton-line"></div>
                  <div class="skeleton-line short"></div>
                </div>
              </div>
            </template>
            <template #empty>
              <div class="equipment-empty">
                <img
                  :src="emptyEquipmentFallback.src"
                  :srcset="emptyEquipmentFallback.srcset"
                  :sizes="emptyEquipmentFallback.sizes"
                  :width="emptyEquipmentFallback.width"
                  :height="emptyEquipmentFallback.height"
                  alt="暂无器材时的占位图"
                  loading="lazy"
                  decoding="async"
                />
                <p>暂无符合条件的器材</p>
                <el-button text data-testid="empty-clear" @click="resetFilters">清除筛选</el-button>
              </div>
            </template>
            <div class="equipment-grid" data-testid="equipment-grid">
              <EquipmentCard v-for="item in pagedList" :key="item.id" :item="item" />
            </div>
          </AsyncSection>

          <div v-if="!initialLoading && totalPages > 1" class="pagination-row">
            <nav class="pagination" aria-label="分页导航" data-testid="pagination">
              <button
                type="button"
                class="page-button"
                :disabled="filters.page === 1"
                data-testid="pagination-prev"
                @click="goToPage(filters.page - 1)"
              >
                上一页
              </button>
              <template v-for="(entry, index) in pageEntries" :key="`${entry.label || entry.page}-${index}`">
                <span v-if="entry.ellipsis" class="page-ellipsis" aria-hidden="true">…</span>
                <button
                  v-else
                  type="button"
                  class="page-button"
                  :class="{ active: entry.page === filters.page }"
                  :aria-current="entry.page === filters.page ? 'page' : undefined"
                  :data-testid="`pagination-page-${entry.page}`"
                  @click="goToPage(entry.page)"
                >
                  {{ entry.page }}
                </button>
              </template>
              <button
                type="button"
                class="page-button"
                :disabled="filters.page === totalPages"
                data-testid="pagination-next"
                @click="goToPage(filters.page + 1)"
              >
                下一页
              </button>
            </nav>
            <label class="select-field page-size-field">
              <span class="select-label">每页</span>
              <select
                :value="filters.pageSize"
                class="sort-select"
                data-testid="page-size-select"
                aria-label="每页数量"
                @change="setPageSize($event.target.value)"
              >
                <option v-for="size in PAGE_SIZE_OPTIONS" :key="size" :value="size">{{ size }} 件</option>
              </select>
            </label>
          </div>
        </section>
      </div>
    </div>

    <transition name="drawer-fade">
      <div v-if="drawerOpen" class="filter-drawer" role="dialog" aria-label="器材筛选" data-testid="filter-drawer">
        <div class="drawer-header">
          <span class="drawer-title">筛选</span>
          <button type="button" class="text-link plain" data-testid="drawer-close" @click="drawerOpen = false">
            关闭
          </button>
        </div>
        <div class="drawer-body">
          <EquipmentFilterPanel
            :filters="filters"
            :categories="categoryOptions"
            :brand-options="brandOptions"
            :price-bounds="priceBounds"
            :all-count="allCount"
            @select-category="selectCategory"
            @toggle-brand="toggleBrand"
            @apply-price="applyPrice"
          />
        </div>
        <div class="drawer-footer">
          <button
            v-if="hasActiveFilters"
            type="button"
            class="drawer-reset"
            data-testid="drawer-reset"
            @click="resetFilters"
          >
            重置筛选
          </button>
          <button
            type="button"
            class="drawer-apply"
            data-testid="drawer-apply"
            @click="drawerOpen = false"
          >
            查看 {{ total }} 件器材
          </button>
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { useRoute, useRouter } from 'vue-router'
import { getEquipmentList, getCategoryList } from '@/api'
import AsyncSection from '@/components/AsyncSection.vue'
import EquipmentCard from '@/components/EquipmentCard.vue'
import EquipmentFilterPanel from '@/components/EquipmentFilterPanel.vue'
import { getEquipmentFallback } from '@/assets/images'

const SORT_OPTIONS = [
  { value: 'default', label: '默认排序' },
  { value: 'price-asc', label: '价格从低到高' },
  { value: 'price-desc', label: '价格从高到低' },
  { value: 'newest', label: '最新上架' }
]
const SORT_VALUES = new Set(SORT_OPTIONS.map(option => option.value))
const PAGE_SIZE_OPTIONS = [12, 24, 36]
const SKELETON_COUNT = 8
const emptyEquipmentFallback = getEquipmentFallback({ name: '镜头' }, '1 / 1')

const route = useRoute()
const router = useRouter()

const initialLoading = ref(true)
const loadError = ref(null)
const categories = ref([])
const equipment = ref([])
const keywordInput = ref('')
const drawerOpen = ref(false)

const filters = reactive({
  categoryId: null,
  brands: [],
  priceMin: null,
  priceMax: null,
  keyword: '',
  sort: 'default',
  page: 1,
  pageSize: 12
})

const sortModel = computed({
  get: () => filters.sort,
  set: value => {
    filters.sort = value
    filters.page = 1
  }
})

const baseList = computed(() => {
  const categoryMap = new Map(categories.value.map(category => [category.id, category.name]))
  return equipment.value.map(item => ({
    ...item,
    categoryName: categoryMap.get(item.categoryId) || ''
  }))
})

const priceBounds = computed(() => {
  const prices = baseList.value
    .map(item => Number(item.dailyPrice))
    .filter(price => Number.isFinite(price))
  if (!prices.length) return { min: 0, max: 0 }
  return { min: Math.min(...prices), max: Math.max(...prices) }
})

function matchesKeyword(item, keyword) {
  return String(item.name || '').toLowerCase().includes(keyword.toLowerCase())
}

function matchesPrice(item) {
  const price = Number(item.dailyPrice)
  if (!Number.isFinite(price)) return false
  if (filters.priceMin !== null && price < filters.priceMin) return false
  if (filters.priceMax !== null && price > filters.priceMax) return false
  return true
}

function brandOf(item) {
  return String(item.brand || '').trim()
}

function poolExcluding(exclude) {
  let items = baseList.value
  if (filters.keyword && exclude !== 'keyword') {
    items = items.filter(item => matchesKeyword(item, filters.keyword))
  }
  if (filters.categoryId !== null && exclude !== 'category') {
    items = items.filter(item => item.categoryId === filters.categoryId)
  }
  if (filters.brands.length && exclude !== 'brand') {
    items = items.filter(item => filters.brands.includes(brandOf(item)))
  }
  if ((filters.priceMin !== null || filters.priceMax !== null) && exclude !== 'price') {
    items = items.filter(matchesPrice)
  }
  return items
}

const allCount = computed(() => poolExcluding('category').length)

const categoryOptions = computed(() => {
  const pool = poolExcluding('category')
  return categories.value.map(category => ({
    ...category,
    count: pool.filter(item => item.categoryId === category.id).length
  }))
})

const brandOptions = computed(() => {
  const pool = poolExcluding('brand')
  const counts = new Map()
  pool.forEach(item => {
    const brand = brandOf(item)
    if (!brand) return
    counts.set(brand, (counts.get(brand) || 0) + 1)
  })
  return [...counts.entries()]
    .map(([name, count]) => ({ name, count }))
    .sort((a, b) => a.name.localeCompare(b.name, 'zh-CN'))
})

const filteredList = computed(() => poolExcluding('none').slice())

const sortedList = computed(() => {
  const items = filteredList.value.slice()
  if (filters.sort === 'price-asc') {
    return items.sort((a, b) => Number(a.dailyPrice) - Number(b.dailyPrice))
  }
  if (filters.sort === 'price-desc') {
    return items.sort((a, b) => Number(b.dailyPrice) - Number(a.dailyPrice))
  }
  if (filters.sort === 'newest') {
    return items.sort((a, b) => new Date(b.createdAt || 0) - new Date(a.createdAt || 0))
  }
  return items
})

const total = computed(() => sortedList.value.length)
const totalPages = computed(() => Math.max(1, Math.ceil(total.value / filters.pageSize)))

const pagedList = computed(() => {
  const start = (filters.page - 1) * filters.pageSize
  return sortedList.value.slice(start, start + filters.pageSize)
})

const pageEntries = computed(() => {
  const pages = totalPages.value
  const current = filters.page
  if (pages <= 7) {
    return Array.from({ length: pages }, (_, index) => ({ page: index + 1 }))
  }
  const visible = new Set([1, pages, current - 1, current, current + 1])
  const ordered = [...visible].filter(page => page >= 1 && page <= pages).sort((a, b) => a - b)
  const entries = []
  ordered.forEach((page, index) => {
    if (index > 0 && page - ordered[index - 1] > 1) {
      entries.push({ ellipsis: true, label: 'ellipsis' })
    }
    entries.push({ page })
  })
  return entries
})

const hasActiveFilters = computed(() => (
  filters.categoryId !== null
    || filters.brands.length > 0
    || filters.priceMin !== null
    || filters.priceMax !== null
    || filters.keyword !== ''
))

const activeChips = computed(() => {
  const chips = []
  if (filters.keyword) {
    chips.push({ key: 'keyword', label: `搜索：${filters.keyword}` })
  }
  if (filters.categoryId !== null) {
    const category = categories.value.find(item => item.id === filters.categoryId)
    if (category) chips.push({ key: 'category', label: `分类：${category.name}` })
  }
  filters.brands.forEach(brand => {
    chips.push({ key: `brand-${brand}`, label: `品牌：${brand}` })
  })
  if (filters.priceMin !== null || filters.priceMax !== null) {
    const min = filters.priceMin !== null ? `¥${filters.priceMin}` : '不限'
    const max = filters.priceMax !== null ? `¥${filters.priceMax}` : '不限'
    chips.push({ key: 'price', label: `价格：${min} – ${max}` })
  }
  return chips
})

const showEmpty = computed(() => !initialLoading.value && !loadError.value && total.value === 0)

async function loadInitialData() {
  initialLoading.value = true
  loadError.value = null
  try {
    const [categoryResponse, equipmentResponse] = await Promise.all([
      getCategoryList(),
      getEquipmentList()
    ])
    categories.value = categoryResponse?.data || []
    equipment.value = equipmentResponse?.data || []
    if (filters.page > totalPages.value) {
      filters.page = totalPages.value
    }
  } catch (error) {
    loadError.value = error
  } finally {
    initialLoading.value = false
  }
}

function retryLoad() {
  loadInitialData()
}

function selectCategory(id) {
  if (filters.categoryId === id) return
  filters.categoryId = id
  filters.page = 1
}

function toggleBrand(brand) {
  const index = filters.brands.indexOf(brand)
  if (index === -1) {
    filters.brands.push(brand)
  } else {
    filters.brands.splice(index, 1)
  }
  filters.page = 1
}

function applyPrice({ min, max }) {
  const swapped = min !== null && max !== null && min > max
  filters.priceMin = swapped ? max : min
  filters.priceMax = swapped ? min : max
  filters.page = 1
}

function commitSearch() {
  const keyword = keywordInput.value.trim()
  if (filters.keyword === keyword) return
  filters.keyword = keyword
  filters.page = 1
}

function setPageSize(value) {
  const size = Number(value)
  if (!PAGE_SIZE_OPTIONS.includes(size) || filters.pageSize === size) return
  filters.pageSize = size
  filters.page = 1
}

function goToPage(page) {
  const target = Math.min(Math.max(1, page), totalPages.value)
  if (filters.page === target) return
  filters.page = target
}

function removeChip(chip) {
  if (chip.key === 'keyword') {
    filters.keyword = ''
    keywordInput.value = ''
  } else if (chip.key === 'category') {
    filters.categoryId = null
  } else if (chip.key === 'price') {
    filters.priceMin = null
    filters.priceMax = null
  } else if (chip.key.startsWith('brand-')) {
    const brand = chip.key.slice('brand-'.length)
    filters.brands = filters.brands.filter(item => item !== brand)
  }
  filters.page = 1
}

function resetFilters() {
  filters.categoryId = null
  filters.brands = []
  filters.priceMin = null
  filters.priceMax = null
  filters.keyword = ''
  keywordInput.value = ''
  filters.sort = 'default'
  filters.page = 1
}

function readQueryFilters() {
  const query = route.query
  const categoryId = toInteger(query.categoryId)
  if (categoryId !== null) filters.categoryId = categoryId
  const keyword = String(query.keyword ?? '').trim()
  if (keyword) {
    filters.keyword = keyword
    keywordInput.value = keyword
  }
  const brands = String(query.brands ?? '')
    .split(',')
    .map(brand => brand.trim())
    .filter(Boolean)
  if (brands.length) filters.brands = brands
  const priceMin = toNumber(query.priceMin)
  if (priceMin !== null) filters.priceMin = priceMin
  const priceMax = toNumber(query.priceMax)
  if (priceMax !== null) filters.priceMax = priceMax
  const sort = String(query.sort ?? '')
  if (SORT_VALUES.has(sort)) filters.sort = sort
  const pageSize = toInteger(query.pageSize)
  if (pageSize !== null && PAGE_SIZE_OPTIONS.includes(pageSize)) filters.pageSize = pageSize
  const page = toInteger(query.page)
  if (page !== null && page > 1) filters.page = page
}

function syncQuery() {
  const query = {}
  if (filters.categoryId !== null) query.categoryId = String(filters.categoryId)
  if (filters.keyword) query.keyword = filters.keyword
  if (filters.brands.length) query.brands = filters.brands.join(',')
  if (filters.priceMin !== null) query.priceMin = String(filters.priceMin)
  if (filters.priceMax !== null) query.priceMax = String(filters.priceMax)
  if (filters.sort !== 'default') query.sort = filters.sort
  if (filters.pageSize !== 12) query.pageSize = String(filters.pageSize)
  if (filters.page > 1) query.page = String(filters.page)
  router.replace({ query }).catch(() => {})
}

function toInteger(value) {
  if (value === null || value === undefined || value === '') return null
  const number = Number(value)
  return Number.isInteger(number) && number > 0 ? number : null
}

function toNumber(value) {
  if (value === null || value === undefined || value === '') return null
  const number = Number(value)
  return Number.isFinite(number) && number >= 0 ? number : null
}

watch(filters, () => {
  syncQuery()
}, { deep: true })

watch(totalPages, () => {
  if (filters.page > totalPages.value) {
    filters.page = totalPages.value
  }
})

onMounted(() => {
  readQueryFilters()
  loadInitialData()
})
</script>

<style scoped>
.equipment-page {
  padding: clamp(32px, 5vw, 56px) 0 clamp(64px, 8vw, 112px);
}

.breadcrumb {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  margin-bottom: var(--space-6);
  color: var(--color-muted);
  font-size: 12px;
  letter-spacing: 0.06em;
}

.breadcrumb-link {
  color: var(--color-muted);
  text-decoration: none;
  transition: color 240ms var(--ease);
}

.breadcrumb-link:hover {
  color: var(--color-ink);
}

.breadcrumb-separator {
  color: var(--color-line);
}

.breadcrumb-current {
  color: var(--color-ink);
}

.page-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--space-6);
  padding-bottom: var(--space-6);
  margin-bottom: var(--space-8);
  border-bottom: 1px solid var(--color-line);
}

.page-heading {
  min-width: 0;
}

.page-title {
  margin: var(--space-2) 0 0;
  color: var(--color-ink);
  font-size: clamp(26px, 3.4vw, 40px);
  font-weight: 400;
  line-height: var(--leading-tight);
  letter-spacing: 0.01em;
}

.page-subtitle {
  margin: var(--space-3) 0 0;
  color: var(--color-muted);
  font-size: 14px;
  line-height: 1.8;
}

.page-search {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-shrink: 0;
}

.search-input {
  width: min(260px, 100%);
}

.shop-shell {
  display: grid;
  grid-template-columns: 248px minmax(0, 1fr);
  gap: var(--space-8);
  align-items: start;
}

.filter-sidebar {
  position: sticky;
  top: calc(var(--header-height) + var(--space-6));
}

.filter-reset {
  margin-top: var(--space-5);
  min-height: 40px;
  width: 100%;
  padding: 0 var(--space-4);
  border: 1px solid var(--color-line);
  background: transparent;
  color: var(--color-ink);
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  cursor: pointer;
  transition: background 240ms var(--ease), color 240ms var(--ease), border-color 240ms var(--ease);
}

.filter-reset:hover {
  border-color: var(--color-ink);
  background: var(--color-ink);
  color: var(--color-paper);
}

.shop-toolbar {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  padding-bottom: var(--space-4);
  border-bottom: 1px solid var(--color-line);
}

.filter-toggle {
  display: none;
  align-items: center;
  min-height: 40px;
  padding: 0 var(--space-4);
  border: 1px solid var(--color-line);
  background: transparent;
  color: var(--color-ink);
  font-size: 13px;
  letter-spacing: 0.08em;
  cursor: pointer;
}

.result-count {
  margin: 0;
  color: var(--color-ink-soft);
  font-size: 13px;
  letter-spacing: 0.04em;
}

.toolbar-controls {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin-left: auto;
}

.select-field {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
}

.select-label {
  color: var(--color-muted);
  font-size: 12px;
  letter-spacing: 0.06em;
}

.sort-select {
  min-height: 36px;
  padding: 0 var(--space-3);
  border: 1px solid var(--color-line);
  background: var(--color-paper);
  color: var(--color-ink);
  font-size: 13px;
  cursor: pointer;
}

.sort-select:focus {
  outline: none;
  border-color: var(--color-ink);
}

.active-chips {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--space-2);
  margin-top: var(--space-4);
}

.chip {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  min-height: 30px;
  padding: 0 var(--space-3);
  border: 1px solid var(--color-line);
  background: var(--color-surface);
  color: var(--color-ink-soft);
  font-size: 12px;
  cursor: pointer;
  transition: border-color 240ms var(--ease), color 240ms var(--ease);
}

.chip:hover {
  border-color: var(--color-border-strong);
  color: var(--color-ink);
}

.chip-remove {
  color: var(--color-muted);
  font-size: 14px;
  line-height: 1;
}

.equipment-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  column-gap: 24px;
  row-gap: var(--space-8);
  margin-top: var(--space-6);
}

.skeleton-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  column-gap: 24px;
  row-gap: var(--space-8);
  margin-top: var(--space-6);
}

.skeleton-card {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
  border: 1px solid var(--color-line);
  background: var(--color-paper);
  padding-bottom: var(--space-5);
}

.skeleton-media {
  width: 100%;
  aspect-ratio: 4 / 3;
  background-color: #ffffff;
}

.skeleton-line {
  height: 12px;
  margin: 0 var(--space-4);
  background: var(--color-surface-deep);
  animation: skeleton-pulse 1.4s var(--ease) infinite;
}

.skeleton-line.wide {
  width: 60%;
  margin-top: var(--space-4);
}

.skeleton-line.short {
  width: 40%;
}

@keyframes skeleton-pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.55; }
}

.equipment-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-4);
  max-width: 480px;
  margin: 0 auto;
  padding: var(--space-8) 0;
  text-align: center;
}

.equipment-empty img {
  width: min(320px, 100%);
  height: auto;
  aspect-ratio: 1;
  object-fit: cover;
  filter: grayscale(0.82);
}

.pagination-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  margin-top: var(--space-10);
  padding-top: var(--space-5);
  border-top: 1px solid var(--color-line);
}

.pagination {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}

.page-button {
  min-width: 36px;
  min-height: 36px;
  padding: 0 var(--space-3);
  border: 1px solid var(--color-line);
  background: transparent;
  color: var(--color-ink-soft);
  font-size: 13px;
  cursor: pointer;
  transition: background 240ms var(--ease), color 240ms var(--ease), border-color 240ms var(--ease);
}

.page-button:hover:not(:disabled):not(.active) {
  border-color: var(--color-ink);
  color: var(--color-ink);
}

.page-button.active {
  border-color: var(--color-ink);
  background: var(--color-ink);
  color: var(--color-paper);
}

.page-button:disabled {
  color: var(--color-muted);
  cursor: not-allowed;
  opacity: 0.6;
}

.page-ellipsis {
  color: var(--color-muted);
  font-size: 13px;
}

.page-size-field {
  flex-shrink: 0;
}

.filter-drawer {
  position: fixed;
  inset: 0;
  z-index: 210;
  display: flex;
  flex-direction: column;
  background: var(--color-bg);
}

.drawer-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 64px;
  padding: 0 var(--gutter);
  border-bottom: 1px solid var(--color-line);
}

.drawer-title {
  color: var(--color-ink);
  font-size: 16px;
  font-weight: 500;
}

.drawer-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: var(--space-5) var(--gutter);
}

.drawer-footer {
  display: flex;
  gap: var(--space-3);
  padding: var(--space-4) var(--gutter);
  border-top: 1px solid var(--color-line);
  background: var(--color-bg);
}

.drawer-reset,
.drawer-apply {
  flex: 1;
  min-height: 48px;
  border: 1px solid var(--color-line);
  background: transparent;
  color: var(--color-ink);
  font-size: 13px;
  letter-spacing: 0.08em;
  cursor: pointer;
}

.drawer-reset:hover {
  border-color: var(--color-ink);
}

.drawer-apply {
  background: var(--color-ink);
  border-color: var(--color-ink);
  color: var(--color-paper);
}

.drawer-fade-enter-active,
.drawer-fade-leave-active {
  transition: opacity 200ms ease;
}

.drawer-fade-enter-from,
.drawer-fade-leave-to {
  opacity: 0;
}

.text-link.plain::after {
  transform: none;
}

@media (max-width: 1199px) {
  .shop-shell {
    grid-template-columns: 216px minmax(0, 1fr);
    gap: var(--space-6);
  }

  .equipment-grid,
  .skeleton-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 1023px) {
  .shop-shell {
    grid-template-columns: minmax(0, 1fr);
  }

  .filter-sidebar {
    display: none;
  }

  .filter-toggle {
    display: inline-flex;
  }

  .equipment-grid,
  .skeleton-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    column-gap: var(--space-4);
  }
}

@media (max-width: 767px) {
  .page-head {
    flex-direction: column;
    align-items: stretch;
  }

  .page-search {
    width: 100%;
  }

  .search-input {
    flex: 1;
    width: auto;
  }

  .shop-toolbar {
    flex-wrap: wrap;
  }

  .result-count {
    order: 3;
    width: 100%;
  }

  .toolbar-controls {
    margin-left: auto;
  }

  .pagination-row {
    flex-direction: column;
    align-items: stretch;
  }

  .pagination {
    justify-content: center;
  }

  .page-size-field {
    justify-content: center;
  }
}

@media (max-width: 359px) {
  .equipment-grid,
  .skeleton-grid {
    grid-template-columns: 1fr;
  }
}
</style>
