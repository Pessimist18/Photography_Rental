<template>
  <AppPage
    :title="config.label + '预约'"
    :subtitle="`选择合适的${config.label}，按档期完成拍摄或造型预约。`"
  >
    <template #actions>
      <div class="search-box">
        <el-input
          v-model="keyword"
          :placeholder="`搜索${config.label}姓名`"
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
    </template>

    <AsyncSection
      :loading="loading"
      :error="loadError"
      :empty="!loading && !loadError && list.length === 0"
      loading-label="正在加载服务人员"
      :empty-label="`暂无${config.label}`"
      @retry="loadData"
    >
      <template #empty>
        <div class="personnel-empty">
          <ResourceImage
            images=""
            :alt="`暂无${config.label}时的${config.label}现场影像`"
            :variant="config.resourceType === 'MAKEUP_ARTIST' ? 'makeup' : 'photographer'"
            :resource="{ resourceType: config.resourceType }"
            ratio="4 / 3"
          />
          <p>暂无{{ config.label }}</p>
          <el-button text @click="loadData">重试</el-button>
        </div>
      </template>
      <div class="personnel-grid">
        <article
          v-for="person in list"
          :key="person.id"
          class="personnel-card"
          tabindex="0"
          @click="openDetail(person.id)"
          @keyup.enter="openDetail(person.id)"
        >
          <div class="portrait-wrap">
            <ResourceImage
              :images="person.avatar"
              :alt="`${config.label} ${person.name}`"
              :variant="config.resourceType === 'MAKEUP_ARTIST' ? 'makeup' : 'photographer'"
              :resource="{ resourceType: config.resourceType, id: person.id }"
              ratio="3 / 4"
              class="portrait-image"
            />
          </div>

          <div class="personnel-body">
            <h2 class="person-name">{{ person.name }}</h2>
            <p class="person-role">{{ config.label }}</p>
            <p class="person-description">{{ person.description || `专业${config.label}服务` }}</p>
            <div class="person-footer">
              <PriceDisplay :value="person.dailyPrice" unit="/天" size="md" />
              <span class="person-status">
                <StatusTag :status="person.status" />
              </span>
              <span class="person-link">查看档期</span>
            </div>
          </div>
        </article>
      </div>
    </AsyncSection>
  </AppPage>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Search } from '@element-plus/icons-vue'
import { getPersonnelConfig } from '@/utils/personnel'
import AppPage from '@/components/AppPage.vue'
import AsyncSection from '@/components/AsyncSection.vue'
import ResourceImage from '@/components/ResourceImage.vue'
import PriceDisplay from '@/components/PriceDisplay.vue'
import StatusTag from '@/components/StatusTag.vue'

const route = useRoute()
const router = useRouter()
const config = computed(() => getPersonnelConfig(route.meta.resourceType))
const loading = ref(false)
const keyword = ref('')
const list = ref([])
const loadError = ref(null)

async function loadData() {
  loading.value = true
  loadError.value = null
  try {
    const res = await config.value.getList({
      keyword: keyword.value.trim() || undefined
    })
    list.value = res.data || []
  } catch (error) {
    loadError.value = error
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
.search-box {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  min-width: 0;
}

.search-input {
  width: min(260px, 100%);
}

.personnel-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  column-gap: 24px;
  row-gap: var(--space-12);
}

.personnel-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-4);
  max-width: 480px;
  margin: 0 auto;
  text-align: center;
}

.personnel-card {
  min-width: 0;
  display: flex;
  flex-direction: column;
  cursor: pointer;
}

.portrait-wrap {
  overflow: hidden;
  background: var(--color-surface-deep);
}

.portrait-wrap :deep(img) {
  filter: grayscale(0.6);
  transition: transform 700ms var(--ease);
}

.personnel-card:hover .portrait-wrap :deep(img),
.personnel-card:focus-visible .portrait-wrap :deep(img) {
  transform: scale(1.02);
}

.personnel-body {
  display: flex;
  flex: 1;
  flex-direction: column;
  padding-top: var(--space-4);
}

.person-name {
  margin: 0;
  color: var(--color-ink);
  font-size: 18px;
  font-weight: 500;
}

.person-role {
  margin: var(--space-1) 0 0;
  color: var(--color-muted);
  font-size: 11px;
  letter-spacing: var(--tracking-wide);
  text-transform: uppercase;
}

.person-description {
  flex: 1;
  min-height: 48px;
  margin: var(--space-3) 0 var(--space-4);
  overflow: hidden;
  color: var(--color-ink-soft);
  font-size: 14px;
  line-height: 1.7;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.person-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  padding-top: var(--space-3);
  border-top: 1px solid var(--color-line);
}

.person-status {
  flex: 1;
}

.person-link {
  color: var(--color-ink);
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  white-space: nowrap;
}

@media (max-width: 1023px) {
  .personnel-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 767px) {
  .search-box,
  .search-input {
    width: 100%;
  }

  .personnel-grid {
    grid-template-columns: 1fr;
    row-gap: var(--space-8);
  }
}
</style>
