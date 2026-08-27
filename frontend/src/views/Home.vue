<template>
  <!-- ===== Hero 大图区域 ===== -->
  <section class="hero">
    <div class="hero-bg"></div>
    <div class="hero-content">
      <h1 class="hero-title">Capture Every Detail</h1>
      <p class="hero-subtitle">用专业摄影器材，记录每一个精彩瞬间</p>
      <div class="hero-actions">
        <el-button type="primary" size="large" class="hero-btn" @click="$router.push('/equipment')">
          浏览器材
        </el-button>
        <el-button size="large" class="hero-btn-secondary" @click="$router.push('/equipment')">
          了解更多
        </el-button>
      </div>
    </div>
  </section>

  <!-- ===== 分类入口 ===== -->
  <section class="categories">
    <div class="content-wrap">
      <div class="section-title">热门器材分类</div>
      <div class="category-grid">
        <div
          v-for="cat in categories"
          :key="cat.id"
          class="category-card"
          @click="$router.push(`/equipment?categoryId=${cat.id}`)"
        >
          <div class="cat-icon">{{ cat.icon }}</div>
          <div class="cat-name">{{ cat.name }}</div>
        </div>
      </div>
    </div>
  </section>

  <!-- ===== 热门器材 ===== -->
  <section class="hot-equipment">
    <div class="content-wrap">
      <div class="section-title">热门器材</div>
      <div class="equip-grid">
        <div
          v-for="item in hotList"
          :key="item.id"
          class="equip-card"
          @click="$router.push(`/equipment/${item.id}`)"
        >
          <div class="equip-img">
            <el-image
              :src="getImageUrl(item.images)"
              fit="cover"
              style="width:100%;height:160px;border-radius:8px 8px 0 0"
            >
              <template #error>
                <div class="img-placeholder">📷</div>
              </template>
            </el-image>
          </div>
          <div class="equip-info">
            <div class="equip-name">{{ item.name }}</div>
            <div class="equip-desc">{{ item.brand }} · {{ item.model }}</div>
            <div class="equip-price">¥{{ item.dailyPrice }}<span>/天</span></div>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getEquipmentList, getCategoryList } from '@/api'

const categories = ref([])
const hotList = ref([])

function getImageUrl(images) {
  if (!images) return ''
  try {
    const urls = JSON.parse(images)
    return Array.isArray(urls) && urls[0] ? urls[0] : ''
  } catch {
    return ''
  }
}

onMounted(async () => {
  try {
    // 加载分类
    const catRes = await getCategoryList()
    if (catRes?.data) {
      categories.value = catRes.data.map(c => ({
        id: c.id,
        name: c.name,
        icon: c.name.includes('相机') ? '📸' : c.name.includes('镜头') ? '🔭' : c.name.includes('灯') ? '💡' : '🎥'
      }))
    }

    // 加载器材
    const eqRes = await getEquipmentList({})
    console.log("====原始器材数据====", eqRes.data)

    // 先注释状态过滤！测试是否能显示器材
    // const validData = eqRes.data.filter(item => item.status === 1)
    const validData = eqRes.data

    hotList.value = validData.slice(0, 8)
    console.log("====最终渲染hotList====", hotList.value)
  } catch (err) {
    console.error('首页数据加载失败', err)
  }
})

</script>

<style scoped>
/* ===== Hero ===== */
.hero {
  position: relative;
  height: 520px;
  display: flex;
  align-items: center;
  justify-content: center;
  text-align: center;
  overflow: hidden;
}

.hero-bg {
  position: absolute;
  inset: 0;
  background: linear-gradient(135deg, #0f172a 0%, #1e3a5f 50%, #0f172a 100%);
  z-index: 0;
}

.hero-content {
  position: relative;
  z-index: 1;
}

.hero-title {
  font-size: 52px;
  font-weight: 800;
  color: #fff;
  margin-bottom: 16px;
  letter-spacing: -1px;
  text-shadow: 0 2px 20px rgba(0,0,0,0.4);
}

.hero-subtitle {
  font-size: 18px;
  color: rgba(255,255,255,0.7);
  margin-bottom: 36px;
}

.hero-actions {
  display: flex;
  gap: 16px;
  justify-content: center;
}

:deep(.hero-btn) {
  background: #3b82f6 !important;
  border-color: #3b82f6 !important;
  font-size: 16px;
  padding: 12px 32px;
  border-radius: 8px;
}
:deep(.hero-btn:hover) {
  background: #2563eb !important;
  border-color: #2563eb !important;
}

:deep(.hero-btn-secondary) {
  background: transparent !important;
  border: 1px solid rgba(255,255,255,0.3) !important;
  color: #fff !important;
}

/* ===== 通用 ===== */
.content-wrap {
  max-width: 1400px;
  margin: 0 auto;
  padding: 0 20px;
}

.section-title {
  font-size: 24px;
  font-weight: 700;
  color: #fff;
  margin-bottom: 32px;
}

/* ===== 分类 ===== */
.categories {
  padding: 60px 0 40px;
  background: #0f172a;
}

.category-grid {
  display: flex;
  justify-content: center;
  gap: 24px;
  flex-wrap: wrap;
}

.category-card {
  width: 140px;
  height: 140px;
  background: rgba(255,255,255,0.05);
  border: 1px solid rgba(255,255,255,0.1);
  border-radius: 16px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.25s;
}

.category-card:hover {
  background: rgba(59,130,246,0.15);
  border-color: #3b82f6;
  transform: translateY(-4px);
}

.cat-icon {
  font-size: 40px;
  margin-bottom: 10px;
}

.cat-name {
  color: rgba(255,255,255,0.85);
  font-size: 14px;
  font-weight: 500;
}

/* ===== 热门器材 ===== */
.hot-equipment {
  padding: 40px 0 80px;
  background: #0f172a;
}

.equip-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 24px;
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

.img-placeholder {
  width: 100%;
  height: 160px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255,255,255,0.05);
  font-size: 40px;
  border-radius: 8px 8px 0 0;
  flex-shrink: 0;
}

.equip-info {
  padding: 16px;
  flex: 1;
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

.equip-desc {
  color: rgba(255,255,255,0.45);
  font-size: 12px;
  margin-bottom: 10px;
}

.equip-price {
  color: #f59e0b;
  font-size: 18px;
  font-weight: 700;
}

.equip-price span {
  font-size: 12px;
  color: rgba(255,255,255,0.45);
  font-weight: 400;
}
</style>
