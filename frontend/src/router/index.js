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
        path: 'photographers',
        name: 'Photographers',
        component: () => import('@/views/PersonnelList.vue'),
        meta: { title: '摄影师预约', resourceType: 'PHOTOGRAPHER' }
      },
      {
        path: 'photographers/:id',
        name: 'PhotographerDetail',
        component: () => import('@/views/PersonnelDetail.vue'),
        meta: { title: '摄影师详情', resourceType: 'PHOTOGRAPHER' }
      },
      {
        path: 'makeup-artists',
        name: 'MakeupArtists',
        component: () => import('@/views/PersonnelList.vue'),
        meta: { title: '化妆师预约', resourceType: 'MAKEUP_ARTIST' }
      },
      {
        path: 'makeup-artists/:id',
        name: 'MakeupArtistDetail',
        component: () => import('@/views/PersonnelDetail.vue'),
        meta: { title: '化妆师详情', resourceType: 'MAKEUP_ARTIST' }
      },
      {
        path: 'orders',
        name: 'Orders',
        component: () => import('@/views/Orders.vue'),
        meta: { title: '我的订单', requiresAuth: true }
      },
      {
        path: 'orders/:id',
        name: 'OrderDetail',
        component: () => import('@/views/OrderDetail.vue'),
        meta: { title: '订单详情', requiresAuth: true }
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
        path: 'admin/categories',
        name: 'AdminCategories',
        component: () => import('@/views/admin/CategoryManage.vue'),
        meta: { title: '分类管理', requiresAdmin: true }
      },
      {
        path: 'admin/photographers',
        name: 'AdminPhotographers',
        component: () => import('@/views/admin/PersonnelManage.vue'),
        meta: { title: '摄影师管理', requiresAdmin: true, resourceType: 'PHOTOGRAPHER' }
      },
      {
        path: 'admin/makeup-artists',
        name: 'AdminMakeupArtists',
        component: () => import('@/views/admin/PersonnelManage.vue'),
        meta: { title: '化妆师管理', requiresAdmin: true, resourceType: 'MAKEUP_ARTIST' }
      },
      {
        path: 'admin/orders',
        name: 'AdminOrders',
        component: () => import('@/views/admin/OrderManage.vue'),
        meta: { title: '订单管理', requiresAdmin: true }
      },
      {
        path: 'admin/orders/:id',
        name: 'AdminOrderDetail',
        component: () => import('@/views/OrderDetail.vue'),
        meta: { title: '订单详情', requiresAdmin: true, adminOrder: true }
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
router.beforeEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} - 摄影装备租赁` : '摄影装备租赁'
  const userStore = useUserStore()

  // 管理员页面需要登录且具备 ADMIN 角色；越权后端接口仍会拒绝
  if (to.meta.requiresAdmin) {
    if (!userStore.isLogin) {
      return '/login'
    }
    if (!userStore.isAdmin) {
      return '/home'
    }
  }
  if (to.meta.requiresAuth && !userStore.isLogin) {
    return '/login'
  }
})

export default router
