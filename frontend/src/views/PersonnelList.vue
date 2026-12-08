<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <p class="eyebrow">专业服务</p>
        <h1 class="page-title">{{ config.label }}预约</h1>
      </div>
      <div class="search-box">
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
      </div>
    </div>

    <div v-loading="loading" class="personnel-grid">
      <article
        v-for="person in list"
        :key="person.id"
        class="personnel-card"
        tabindex="0"
        @click="openDetail(person.id)"
        @keyup.enter="openDetail(person.id)"
      >
        <div class="avatar-wrap">
          <el-image
            v-if="person.avatar"
            :src="person.avatar"
            fit="cover"
            class="avatar-image"
          >
            <template #error>
              <div class="avatar-fallback">
                <el-icon><component :is="config.icon" /></el-icon>
              </div>
            </template>
          </el-image>
          <div v-else class="avatar-fallback">
            <el-icon><component :is="config.icon" /></el-icon>
          </div>
          <span class="availability" :class="{ unavailable: person.status !== 'AVAILABLE' }">
            {{ person.status === 'AVAILABLE' ? '可预约' : '暂不可约' }}
          </span>
        </div>

        <div class="personnel-body">
          <div class="name-row">
            <h2>{{ person.name }}</h2>
          </div>
          <p class="description">{{ person.description || `专业${config.label}服务` }}</p>
          <div class="card-footer">
            <div class="price">
              <span class="currency">¥</span>{{ formatPrice(person.dailyPrice) }}
              <span class="unit">/天</span>
            </div>
            <el-button text type="primary">
              查看详情
              <el-icon class="button-icon"><ArrowRight /></el-icon>
            </el-button>
          </div>
        </div>
      </article>
    </div>

    <el-empty v-if="!loading && list.length === 0" :description="`暂无${config.label}`" />
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowRight, Search } from '@element-plus/icons-vue'
import { getPersonnelConfig } from '@/utils/personnel'

const route = useRoute()
const router = useRouter()
const config = computed(() => getPersonnelConfig(route.meta.resourceType))
const loading = ref(false)
const keyword = ref('')
const list = ref([])

function formatPrice(value) {
  return Number(value || 0).toFixed(2)
}

async function loadData() {
  loading.value = true
  try {
    const res = await config.value.getList({
      keyword: keyword.value.trim() || undefined
    })
    list.value = res.data || []
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  loadData()
}

function openDetail(id) {
  router.push(`${config.value.routePath}/${id}`)
}

watch(() => route.meta.resourceType, () => {
  keyword.value = ''
  loadData()
})

onMounted(loadData)
</script>

<style scoped>
.page-container {
  padding: 32px 40px 64px;
  max-width: 1400px;
  margin: 0 auto;
}

.page-header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 32px;
}

.eyebrow {
  margin: 0 0 8px;
  color: #60a5fa;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.08em;
}

.page-title {
  margin: 0;
  color: #fff;
  font-size: 30px;
  font-weight: 700;
}

.search-box {
  display: flex;
  gap: 10px;
}

.search-input {
  width: 280px;
}

.personnel-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 22px;
}

.personnel-card {
  overflow: hidden;
  background: rgba(255, 255, 255, 0.045);
  border: 1px solid rgba(255, 255, 255, 0.09);
  border-radius: 10px;
  cursor: pointer;
  transition: transform 0.2s ease, border-color 0.2s ease, box-shadow 0.2s ease;
}

.personnel-card:hover,
.personnel-card:focus-visible {
  transform: translateY(-4px);
  border-color: rgba(59, 130, 246, 0.65);
  box-shadow: 0 12px 32px rgba(15, 23, 42, 0.38);
  outline: none;
}

.avatar-wrap {
  position: relative;
  height: 220px;
}

.avatar-image,
.avatar-fallback {
  width: 100%;
  height: 100%;
}

.avatar-fallback {
  display: flex;
  align-items: center;
  justify-content: center;
  background:
    linear-gradient(145deg, rgba(59, 130, 246, 0.18), rgba(15, 23, 42, 0.15)),
    rgba(255, 255, 255, 0.035);
  color: rgba(255, 255, 255, 0.72);
  font-size: 68px;
}

.availability {
  position: absolute;
  top: 12px;
  right: 12px;
  padding: 5px 10px;
  border-radius: 999px;
  background: rgba(16, 185, 129, 0.18);
  color: #6ee7b7;
  font-size: 12px;
}

.availability.unavailable {
  background: rgba(239, 68, 68, 0.16);
  color: #fca5a5;
}

.personnel-body {
  padding: 18px;
}

.name-row h2 {
  margin: 0;
  color: #fff;
  font-size: 20px;
  font-weight: 650;
}

.description {
  min-height: 42px;
  margin: 10px 0 18px;
  overflow: hidden;
  color: rgba(255, 255, 255, 0.52);
  font-size: 13px;
  line-height: 1.65;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-top: 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.price {
  color: #fbbf24;
  font-size: 22px;
  font-weight: 700;
}

.currency {
  margin-right: 2px;
  font-size: 14px;
}

.unit {
  color: rgba(255, 255, 255, 0.4);
  font-size: 12px;
  font-weight: 400;
}

.button-icon {
  margin-left: 4px;
}

@media (max-width: 760px) {
  .page-container {
    padding: 24px 18px 48px;
  }

  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .search-box,
  .search-input {
    width: 100%;
  }

  .search-box {
    box-sizing: border-box;
  }

  .personnel-grid {
    grid-template-columns: 1fr;
  }
}
</style>
