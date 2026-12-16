<template>
  <div class="account-panel">
    <div class="panel-head">
      <div>
        <h2 class="panel-title">我的收藏</h2>
        <p class="panel-meta">{{ panelMeta }}</p>
      </div>
      <router-link to="/equipment" class="panel-link">去器材商城</router-link>
    </div>

    <AsyncSection
      :loading="loading"
      :error="loadError"
      :empty="!loading && !loadError && visibleItems.length === 0"
      loading-label="正在加载收藏的器材"
      empty-label="暂无收藏的器材"
      @retry="loadFavorites"
    >
      <template #empty>
        <div class="favorites-empty">
          <p>还没有收藏的器材。在器材列表或详情页点爱心图标，之后可以在这里快速找到它们。</p>
          <el-button type="primary" @click="router.push('/equipment')">去器材商城看看</el-button>
        </div>
      </template>

      <div class="favorites-grid">
        <EquipmentCard v-for="item in visibleItems" :key="item.id" :item="item" />
      </div>
    </AsyncSection>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getEquipmentDetail } from '@/api'
import AsyncSection from '@/components/AsyncSection.vue'
import EquipmentCard from '@/components/EquipmentCard.vue'
import { useFavoritesStore } from '@/store/favorites'

const router = useRouter()
const favoritesStore = useFavoritesStore()

const loading = ref(false)
const loadError = ref(null)
const items = ref([])

// 以收藏 store 的 id 顺序为准，取消收藏后卡片立即消失，无需重新请求
const visibleItems = computed(() => {
  const byId = new Map(items.value.map(item => [Number(item.id), item]))
  return favoritesStore.ids.map(id => byId.get(id)).filter(Boolean)
})

const panelMeta = computed(() => (
  favoritesStore.ids.length ? `共 ${favoritesStore.ids.length} 件已收藏器材` : '还没有收藏的器材'
))

async function loadFavorites() {
  const ids = favoritesStore.ids
  if (!ids.length) {
    items.value = []
    loadError.value = null
    loading.value = false
    return
  }
  loading.value = true
  loadError.value = null
  try {
    const results = await Promise.allSettled(ids.map(id => getEquipmentDetail(id)))
    const loaded = results
      .filter(result => result.status === 'fulfilled' && result.value?.data?.id != null)
      .map(result => result.value.data)
    items.value = loaded
    // 有收藏记录却一条都取不到时，按加载失败处理，避免误显示为空
    if (loaded.length === 0) {
      loadError.value = new Error('收藏的器材加载失败，请稍后重试')
    }
  } finally {
    loading.value = false
  }
}

onMounted(loadFavorites)
</script>

<style scoped>
.account-panel {
  min-width: 0;
}

.panel-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--space-4);
  padding-bottom: var(--space-4);
  margin-bottom: var(--space-5);
  border-bottom: 1px solid var(--color-line);
}

.panel-title {
  margin: 0;
  color: var(--color-ink);
  font-size: 16px;
  font-weight: 500;
  line-height: 1.4;
  letter-spacing: 0.04em;
}

.panel-meta {
  margin: 4px 0 0;
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.6;
  letter-spacing: 0.04em;
}

.panel-link {
  display: inline-flex;
  align-items: center;
  min-height: 32px;
  color: var(--color-ink);
  font-size: 12px;
  letter-spacing: 0.12em;
  text-decoration: none;
  border-bottom: 1px solid var(--color-ink);
  white-space: nowrap;
}

.favorites-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: var(--space-6) var(--space-5);
}

.favorites-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-4);
  max-width: 460px;
  margin: 0 auto;
  text-align: center;
}

.favorites-empty p {
  margin: 0;
  color: var(--color-ink-soft);
  font-size: 14px;
  line-height: 1.8;
}
</style>
