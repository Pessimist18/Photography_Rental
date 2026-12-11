<template>
  <div class="layout">
    <header class="shell-header" :class="{ scrolled }">
      <div class="header-inner">
        <nav class="nav-group nav-left" aria-label="主导航">
          <router-link
            v-for="item in primaryNavigation"
            :key="item.path"
            :to="item.path"
            class="nav-link"
            :class="{ active: isActive(item.path) }"
          >
            {{ item.label }}
          </router-link>
        </nav>

        <router-link to="/home" class="wordmark">
          SPRING
          <span class="wordmark-sub">摄影器材与影像服务</span>
        </router-link>

        <nav class="nav-group nav-right" aria-label="账户与服务">
          <router-link
            v-if="userStore.isLogin"
            to="/orders"
            class="nav-link"
            :class="{ active: isActive('/orders') }"
          >
            我的订单
          </router-link>

          <el-dropdown
            v-if="userStore.isAdmin"
            class="admin-menu"
            trigger="click"
            popper-class="editorial-popper"
            @command="navigateTo"
          >
            <button type="button" class="nav-link dropdown-trigger">
              管理后台 <span aria-hidden="true">+</span>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item
                  v-for="item in adminNavigation"
                  :key="item.path"
                  :command="item.path"
                >
                  {{ item.label }}
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>

          <el-dropdown
            v-if="userStore.isLogin"
            class="user-menu"
            trigger="click"
            popper-class="editorial-popper"
            @command="handleUserCommand"
          >
            <button type="button" class="nav-link dropdown-trigger">
              你好，{{ userStore.realName || userStore.username }}
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>

          <router-link v-else to="/login" class="nav-link">登录</router-link>

          <button
            type="button"
            class="menu-toggle"
            aria-label="打开导航菜单"
            :aria-expanded="mobileOpen ? 'true' : 'false'"
            @click="mobileOpen = true"
          >
            菜单
          </button>
        </nav>
      </div>
    </header>

    <transition name="menu-fade">
      <div v-if="mobileOpen" class="mobile-menu" role="dialog" aria-label="导航菜单">
        <div class="mobile-menu-header">
          <span class="wordmark small">SPRING</span>
          <button type="button" class="text-link plain" @click="mobileOpen = false">
            关闭
          </button>
        </div>

        <nav class="mobile-nav" aria-label="移动端导航">
          <router-link
            v-for="item in primaryNavigation"
            :key="item.path"
            :to="item.path"
            class="mobile-link"
            :class="{ active: isActive(item.path) }"
          >
            {{ item.label }}
          </router-link>
          <router-link
            v-if="userStore.isLogin"
            to="/orders"
            class="mobile-link"
            :class="{ active: isActive('/orders') }"
          >
            我的订单
          </router-link>
        </nav>

        <template v-if="userStore.isAdmin">
          <p class="mobile-group-label">管理后台</p>
          <nav class="mobile-nav compact" aria-label="管理后台导航">
            <router-link
              v-for="item in adminNavigation"
              :key="item.path"
              :to="item.path"
              class="mobile-link compact"
            >
              {{ item.label }}
            </router-link>
          </nav>
        </template>

        <div class="mobile-menu-footer">
          <template v-if="userStore.isLogin">
            <button type="button" class="text-link" @click="handleLogout">退出登录</button>
          </template>
          <router-link v-else to="/login" class="text-link">登录</router-link>
          <p class="contact-line">hello@springphoto.cn</p>
          <p class="contact-line">周一至周日 09:00 - 19:00</p>
        </div>
      </div>
    </transition>

    <main id="main-content" class="main-content">
      <router-view v-slot="{ Component }">
        <transition name="route-fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>

    <footer class="site-footer">
      <div class="footer-inner">
        <div class="footer-grid">
          <div class="footer-brand">
            <span class="wordmark footer">SPRING</span>
            <p class="footer-statement">安静、专业、可靠。为每一次认真拍摄，提供从容而体面的器材与服务。</p>
          </div>

          <nav class="footer-column" aria-label="服务">
            <p class="footer-label">服务</p>
            <router-link to="/equipment" class="footer-link">器材租赁</router-link>
            <router-link to="/photographers" class="footer-link">摄影师预约</router-link>
            <router-link to="/makeup-artists" class="footer-link">化妆师预约</router-link>
          </nav>

          <nav class="footer-column" aria-label="信息">
            <p class="footer-label">信息</p>
            <router-link to="/home" class="footer-link">首页</router-link>
            <router-link v-if="userStore.isLogin" to="/orders" class="footer-link">我的订单</router-link>
            <router-link v-else to="/login" class="footer-link">登录 / 注册</router-link>
          </nav>

          <div class="footer-column" aria-label="联系">
            <p class="footer-label">联系</p>
            <p class="footer-text">hello@springphoto.cn</p>
            <p class="footer-text">+86 10 8888 0000</p>
            <p class="footer-text">周一至周日 09:00 - 19:00</p>
          </div>
        </div>

        <p class="footer-fineprint">© {{ year }} Spring Photography Rental</p>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const mobileOpen = ref(false)
const scrolled = ref(false)

const primaryNavigation = [
  { path: '/home', label: '首页' },
  { path: '/equipment', label: '器材租赁' },
  { path: '/photographers', label: '摄影师' },
  { path: '/makeup-artists', label: '化妆师' }
]

const adminNavigation = [
  { path: '/admin', label: '数据看板' },
  { path: '/admin/equipment', label: '器材管理' },
  { path: '/admin/categories', label: '分类管理' },
  { path: '/admin/orders', label: '订单管理' },
  { path: '/admin/photographers', label: '摄影师管理' },
  { path: '/admin/makeup-artists', label: '化妆师管理' },
  { path: '/admin/charts', label: '数据图表' },
  { path: '/admin/maintenance', label: '维保管理' }
]

const year = new Date().getFullYear()

function isActive(path) {
  if (path === '/home') return route.path === '/home'
  return route.path === path || route.path.startsWith(`${path}/`)
}

function navigateTo(path) {
  router.push(path)
}

function handleUserCommand(command) {
  if (command === 'logout') {
    handleLogout()
  }
}

function handleLogout() {
  mobileOpen.value = false
  ElMessageBox.confirm('确定要退出登录吗？', '提示', { type: 'warning' })
    .then(() => {
      userStore.logout()
      router.push('/login')
    })
    .catch(() => {})
}

function handleScroll() {
  scrolled.value = window.scrollY > 24
}

watch(() => route.fullPath, () => {
  mobileOpen.value = false
})

watch(mobileOpen, (open) => {
  document.body.style.overflow = open ? 'hidden' : ''
})

onMounted(() => {
  window.addEventListener('scroll', handleScroll, { passive: true })
  handleScroll()
})

onBeforeUnmount(() => {
  window.removeEventListener('scroll', handleScroll)
  document.body.style.overflow = ''
})
</script>

<style scoped>
.layout {
  min-width: 0;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.shell-header {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 120;
  background: transparent;
  border-bottom: 1px solid transparent;
  transition: background-color 400ms var(--ease), border-color 400ms var(--ease);
}

.shell-header.scrolled {
  background: rgba(242, 240, 234, 0.92);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border-bottom-color: var(--color-line);
}

.header-inner {
  width: 100%;
  max-width: var(--container);
  margin-inline: auto;
  height: var(--header-height);
  padding-inline: var(--gutter);
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  gap: var(--space-6);
}

.nav-group {
  display: flex;
  align-items: center;
  gap: var(--space-5);
  min-width: 0;
}

.nav-left {
  justify-content: flex-start;
}

.nav-right {
  justify-content: flex-end;
}

.nav-link {
  position: relative;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  min-height: 44px;
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--color-ink-soft);
  font-size: 13px;
  font-weight: 400;
  letter-spacing: 0.12em;
  text-decoration: none;
  cursor: pointer;
  white-space: nowrap;
}

.nav-link::after {
  content: "";
  position: absolute;
  left: 0;
  bottom: 10px;
  width: 100%;
  height: 1px;
  background: var(--color-ink);
  transform: scaleX(0);
  transform-origin: left;
  transition: transform 400ms var(--ease);
}

.nav-link:hover,
.nav-link.active {
  color: var(--color-ink);
}

.nav-link:hover::after,
.nav-link.active::after {
  transform: scaleX(1);
}

.dropdown-trigger {
  font-family: inherit;
}

.wordmark {
  display: inline-flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  color: var(--color-ink);
  text-decoration: none;
  white-space: nowrap;
}

.wordmark,
.wordmark.small {
  font-family: var(--font-display);
  font-size: 26px;
  font-weight: 600;
  letter-spacing: 0.18em;
  text-indent: 0.18em;
  line-height: 1;
}

.wordmark-sub {
  font-family: var(--font-sans);
  font-size: 10px;
  font-weight: 400;
  letter-spacing: 0.3em;
  text-indent: 0.3em;
  color: var(--color-muted);
}

.menu-toggle {
  display: none;
  align-items: center;
  min-height: 44px;
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--color-ink);
  font-size: 13px;
  letter-spacing: 0.12em;
  cursor: pointer;
}

.main-content {
  flex: 1 1 auto;
  min-width: 0;
  padding-top: var(--header-height);
}

.mobile-menu {
  position: fixed;
  inset: 0;
  z-index: 200;
  display: flex;
  flex-direction: column;
  padding: var(--space-6) var(--gutter);
  background: var(--color-bg);
  overflow-y: auto;
}

.mobile-menu-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: var(--header-height);
}

.text-link.plain::after {
  transform: none;
}

.mobile-nav {
  display: flex;
  flex-direction: column;
  margin-top: var(--space-8);
}

.mobile-link {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 64px;
  padding: var(--space-4) 0;
  border-bottom: 1px solid var(--color-line);
  color: var(--color-ink);
  font-size: clamp(22px, 6vw, 32px);
  font-weight: 400;
  text-decoration: none;
  transition: padding-left 400ms var(--ease);
}

.mobile-link:hover,
.mobile-link.active {
  padding-left: var(--space-3);
}

.mobile-link.compact {
  min-height: 52px;
  font-size: 16px;
}

.mobile-group-label {
  margin: var(--space-8) 0 0;
  color: var(--color-muted);
  font-size: 11px;
  letter-spacing: var(--tracking-wide);
  text-transform: uppercase;
}

.mobile-nav.compact {
  margin-top: var(--space-3);
}

.mobile-menu-footer {
  margin-top: auto;
  padding-top: var(--space-8);
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}

.contact-line {
  color: var(--color-muted);
  font-size: 13px;
  letter-spacing: 0.04em;
}

.site-footer {
  background: var(--color-surface-deep);
  border-top: 1px solid var(--color-line);
}

.footer-inner {
  width: 100%;
  max-width: var(--container);
  margin-inline: auto;
  padding: var(--space-16) var(--gutter) var(--space-8);
}

.footer-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.6fr) repeat(3, minmax(0, 1fr));
  gap: var(--space-8);
}

.footer-brand .wordmark.footer {
  align-items: flex-start;
}

.footer-statement {
  max-width: 360px;
  margin-top: var(--space-4);
  color: var(--color-ink-soft);
  font-size: 14px;
  line-height: 1.8;
}

.footer-column {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}

.footer-label {
  margin-bottom: var(--space-2);
  color: var(--color-muted);
  font-size: 11px;
  font-weight: 500;
  letter-spacing: var(--tracking-wide);
  text-transform: uppercase;
}

.footer-link {
  width: fit-content;
  color: var(--color-ink-soft);
  font-size: 14px;
  text-decoration: none;
  transition: color 300ms var(--ease);
}

.footer-link:hover {
  color: var(--color-ink);
}

.footer-text {
  color: var(--color-ink-soft);
  font-size: 14px;
}

.footer-fineprint {
  margin-top: var(--space-12);
  padding-top: var(--space-5);
  border-top: 1px solid var(--color-line);
  color: var(--color-muted);
  font-size: 12px;
  letter-spacing: 0.06em;
}

.route-fade-enter-active,
.route-fade-leave-active {
  transition: opacity 200ms ease;
}

.route-fade-enter-from,
.route-fade-leave-to {
  opacity: 0;
}

.menu-fade-enter-active,
.menu-fade-leave-active {
  transition: opacity 200ms ease;
}

.menu-fade-enter-from,
.menu-fade-leave-to {
  opacity: 0;
}

@media (max-width: 1023px) {
  .nav-left {
    display: none;
  }

  .header-inner {
    grid-template-columns: auto 1fr auto;
  }

  .wordmark {
    justify-self: start;
  }
}

@media (max-width: 767px) {
  .admin-menu,
  .user-menu {
    display: none;
  }

  .menu-toggle {
    display: inline-flex;
  }

  .wordmark-sub {
    display: none;
  }

  .footer-grid {
    grid-template-columns: 1fr;
    gap: var(--space-8);
  }
}
</style>
