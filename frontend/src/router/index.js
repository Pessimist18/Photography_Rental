import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/store/user'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/',
    component: () => import('@/views/Layout.vue'),
    redirect: '/home',
    children: [
      {
        path: 'home',
        name: 'Home',
        component: () => import('@/views/Home.vue'),
        meta: { title: '首页' }
      },
      {
        path: 'equipment',
        name: 'Equipment',
        component: () => import('@/views/Equipment.vue'),
        meta: { title: '器材浏览' }
      },
      {
        path: 'equipment/:id',
        name: 'EquipmentDetail',
        component: () => import('@/views/EquipmentDetail.vue'),
        meta: { title: '器材详情' }
      },
      {
        path: 'orders',
        name: 'Orders',
        component: () => import('@/views/Orders.vue'),
        meta: { title: '我的订单' }
      },
      {
        path: 'admin',
        name: 'Admin',
        component: () => import('@/views/admin/Dashboard.vue'),
        meta: { title: '数据看板', requiresAdmin: true }
      },
      {
        path: 'admin/equipment',
        name: 'AdminEquipment',
        component: () => import('@/views/admin/EquipmentManage.vue'),
        meta: { title: '器材管理', requiresAdmin: true }
      },
      {
        path: 'admin/orders',
        name: 'AdminOrders',
        component: () => import('@/views/admin/OrderManage.vue'),
        meta: { title: '订单管理', requiresAdmin: true }
      },
      {
        path: 'admin/charts',
        name: 'AdminCharts',
        component: () => import('@/views/admin/Charts.vue'),
        meta: { title: '数据图表', requiresAdmin: true }
      },
      {
        path: 'admin/maintenance',
        name: 'AdminMaintenance',
        component: () => import('@/views/admin/MaintenanceManage.vue'),
        meta: { title: '维保管理', requiresAdmin: true }
      },
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫：未登录跳转登录页，管理员页面校验角色
router.beforeEach((to, from, next) => {
  document.title = to.meta.title ? `${to.meta.title} - 摄影装备租赁` : '摄影装备租赁'
  const userStore = useUserStore()

  if (to.path !== '/login' && !userStore.token) {
    // 未登录用户：允许浏览首页和器材，但拦截需要交互的页面
    const publicPaths = ['/home', '/equipment', '/equipment/:id']
    const isPublicPage = publicPaths.some(p => to.path.startsWith(p.replace(':id', '')))
    if (!isPublicPage) {
      next('/login')
      return
    }
  }
  // 管理员页面仍然只允许登录用户访问
  if (to.meta.requiresAdmin && !userStore.isLogin) {
    next('/login')
    return
  }
  next()
})

export default router