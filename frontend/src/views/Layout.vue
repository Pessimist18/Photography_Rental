<template>
  <div class="layout">
    <!-- ===== 顶部导航栏 ===== -->
    <header class="header">
      <div class="header-left">
        <div class="logo" @click="$router.push('/home')">
          <span class="logo-icon">📷</span>
          <span class="logo-text">Spring摄影租赁</span>
        </div>
        <nav class="nav-links">
          <router-link to="/home" class="nav-item">首页</router-link>
          <router-link to="/equipment" class="nav-item">器材浏览</router-link>
          <router-link to="/photographers" class="nav-item">摄影师</router-link>
          <router-link to="/makeup-artists" class="nav-item">化妆师</router-link>
          <router-link v-if="userStore.isLogin" to="/orders" class="nav-item">我的订单</router-link>
        </nav>
      </div>
      <div class="header-right">
        <template v-if="userStore.isAdmin">
          <router-link to="/admin" class="nav-item admin-link">管理后台</router-link>
          <router-link to="/admin/maintenance" class="nav-item admin-link">维保管理</router-link>
          <router-link to="/admin/charts" class="nav-item admin-link">数据图表</router-link>
          <el-dropdown trigger="click" @command="handleAdminPersonnelCommand">
            <span class="nav-item admin-link personnel-menu">
              人员管理
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="/admin/photographers">摄影师管理</el-dropdown-item>
                <el-dropdown-item command="/admin/makeup-artists">化妆师管理</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
        <span v-if="userStore.isLogin" class="user-name">
          你好，{{ userStore.realName || userStore.username }}
        </span>
        <el-button v-if="userStore.isLogin" type="danger" size="small" @click="handleLogout">
          退出
        </el-button>
        <el-button v-else type="primary" size="small" @click="$router.push('/login')">
          登录
        </el-button>
      </div>
    </header>

    <!-- ===== 页面内容区 ===== -->
    <main class="main-content">
      <router-view />
    </main>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { ArrowDown } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'
import { ElMessageBox } from 'element-plus'

const router = useRouter()
const userStore = useUserStore()

function handleAdminPersonnelCommand(path) {
  router.push(path)
}

function handleLogout() {
  ElMessageBox.confirm('确定要退出登录吗？', '提示', { type: 'warning' })
    .then(() => {
      userStore.logout()
      router.push('/login')
    })
    .catch(() => {})
}
</script>

<style scoped>
/* 顶部导航栏 */
.header {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  height: 64px;
  background: rgba(15, 23, 42, 0.95);
  backdrop-filter: blur(10px);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 40px;
  z-index: 1000;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 40px;
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  text-decoration: none;
}

.logo-icon {
  font-size: 28px;
}

.logo-text {
  font-size: 20px;
  font-weight: bold;
  color: #fff;
  letter-spacing: 1px;
}

.nav-links {
  display: flex;
  gap: 8px;
}

.nav-item {
  color: rgba(255, 255, 255, 0.7);
  text-decoration: none;
  padding: 8px 16px;
  border-radius: 8px;
  font-size: 15px;
  transition: all 0.2s;
}

.nav-item:hover,
.nav-item.router-link-active {
  color: #fff;
  background: rgba(59, 130, 246, 0.2);
}

.admin-link {
  background: rgba(59, 130, 246, 0.15) !important;
  color: #60a5fa !important;
}

.personnel-menu {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  cursor: pointer;
  outline: none;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.user-name {
  color: rgba(255, 255, 255, 0.8);
  font-size: 14px;
}

/* 页面内容区 */
.layout {
  height: 100vh;
  display: flex;
  flex-direction: column;
}

.main-content {
  margin-top: 64px;
  flex: 1;
  overflow-y: auto;
  background: #0f172a;
  padding-bottom: 24px;
}
</style>
