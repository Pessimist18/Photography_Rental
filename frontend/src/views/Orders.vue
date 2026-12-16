<template>
  <section class="account-page" aria-labelledby="account-center-title">
    <header class="account-head">
      <div class="account-heading">
        <p class="eyebrow">My Account</p>
        <h1 id="account-center-title" class="account-title">账户中心</h1>
        <p class="account-subtitle">{{ welcomeText }}</p>
      </div>
      <el-button type="primary" @click="router.push('/equipment')">预约器材</el-button>
    </header>

    <div class="account-shell">
      <aside class="account-side" aria-label="账户导航">
        <nav class="account-nav">
          <router-link
            v-for="item in accountNav"
            :key="item.key"
            :to="tabLink(item.key)"
            class="account-nav-item"
            :class="{ 'is-active': activeTab === item.key }"
            :aria-current="activeTab === item.key ? 'page' : undefined"
          >
            {{ item.label }}
          </router-link>
          <button
            type="button"
            class="account-nav-item account-nav-item--logout"
            @click="handleLogout"
          >
            退出登录
          </button>
        </nav>
      </aside>

      <div class="account-main">
        <OrdersPanel v-if="activeTab === 'orders'" />
        <FavoritesPanel v-else-if="activeTab === 'favorites'" />
        <AddressPanel v-else-if="activeTab === 'addresses'" />
        <ProfilePanel v-else-if="activeTab === 'profile'" />
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'
import OrdersPanel from '@/components/account/OrdersPanel.vue'
import FavoritesPanel from '@/components/account/FavoritesPanel.vue'
import AddressPanel from '@/components/account/AddressPanel.vue'
import ProfilePanel from '@/components/account/ProfilePanel.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const accountNav = [
  { key: 'orders', label: '我的订单' },
  { key: 'favorites', label: '我的收藏' },
  { key: 'addresses', label: '收货地址' },
  { key: 'profile', label: '账户资料' }
]
const tabKeys = accountNav.map(item => item.key)

// 内容面板由地址栏 ?tab= 决定，直接访问 /orders 固定回到“我的订单”
const activeTab = computed(() => {
  const tab = typeof route.query.tab === 'string' ? route.query.tab : ''
  return tabKeys.includes(tab) ? tab : 'orders'
})

const displayName = computed(() => userStore.realName || userStore.username || '')
const welcomeText = computed(() =>
  displayName.value
    ? `欢迎回来，${displayName.value}。管理你的订单、收藏、收货地址与账户资料。`
    : '管理你的订单、收藏、收货地址与账户资料。'
)

function tabLink(key) {
  return key === 'orders' ? { path: '/orders' } : { path: '/orders', query: { tab: key } }
}

function handleLogout() {
  ElMessageBox.confirm('确定要退出登录吗？', '提示', { type: 'warning' })
    .then(() => {
      userStore.logout()
      router.push('/login')
    })
    .catch(() => {})
}

onMounted(() => {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录后进入账户中心')
    router.push('/login')
  }
})
</script>

<style scoped>
.account-page {
  width: 100%;
  min-width: 0;
  max-width: var(--container);
  margin-inline: auto;
  padding: clamp(32px, 5vw, 56px) var(--gutter) clamp(64px, 8vw, 112px);
}

/* ---------- 页头（沿用全站 page-head 规范） ---------- */
.account-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--space-6);
  padding-bottom: var(--space-6);
  margin-bottom: var(--space-8);
  border-bottom: 1px solid var(--color-line);
}

.account-heading {
  min-width: 0;
}

.account-title {
  margin: var(--space-2) 0 0;
  color: var(--color-ink);
  font-size: clamp(26px, 3.4vw, 40px);
  font-weight: 400;
  line-height: var(--leading-tight);
  letter-spacing: 0.01em;
}

.account-subtitle {
  margin: var(--space-3) 0 0;
  color: var(--color-muted);
  font-size: 14px;
  line-height: 1.8;
}

/* ---------- 主体两栏：账户导航 + 内容面板 ---------- */
.account-shell {
  display: grid;
  grid-template-columns: 168px minmax(0, 1fr);
  gap: var(--space-6);
  align-items: start;
}

.account-side {
  position: sticky;
  top: calc(var(--header-height) + var(--space-6));
  min-width: 0;
}

.account-nav {
  display: flex;
  flex-direction: column;
  border-left: 1px solid var(--color-line);
}

.account-nav-item {
  display: inline-flex;
  align-items: center;
  min-height: 40px;
  margin-left: -1px;
  padding: 0 0 0 var(--space-4);
  border: 0;
  border-left: 1px solid transparent;
  background: transparent;
  color: var(--color-muted);
  font-family: inherit;
  font-size: 13px;
  letter-spacing: 0.08em;
  text-align: left;
  text-decoration: none;
  cursor: pointer;
  transition: color 260ms var(--ease), border-color 260ms var(--ease);
}

.account-nav-item:hover {
  color: var(--color-ink);
}

.account-nav-item.is-active {
  border-left-color: var(--color-ink);
  color: var(--color-ink);
}

.account-nav-item--logout {
  margin-top: var(--space-3);
}

.account-nav-item--logout:hover {
  color: var(--color-danger);
}

.account-main {
  min-width: 0;
}

@media (max-width: 1024px) {
  .account-shell {
    grid-template-columns: minmax(0, 1fr);
    gap: var(--space-5);
  }

  .account-side {
    position: static;
  }

  .account-nav {
    flex-direction: row;
    flex-wrap: wrap;
    gap: 0 var(--space-5);
    border-left: 0;
    border-bottom: 1px solid var(--color-line);
  }

  .account-nav-item {
    min-height: 36px;
    margin-left: 0;
    margin-bottom: -1px;
    padding: 0 0 var(--space-2);
    border-left: 0;
    border-bottom: 1px solid transparent;
  }

  .account-nav-item.is-active {
    border-left-color: transparent;
    border-bottom-color: var(--color-ink);
  }

  .account-nav-item--logout {
    margin-top: 0;
  }
}

@media (max-width: 720px) {
  .account-head {
    flex-direction: column;
    align-items: flex-start;
    gap: var(--space-4);
  }
}
</style>
