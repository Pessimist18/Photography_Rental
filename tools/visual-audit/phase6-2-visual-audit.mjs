import { chromium } from '@playwright/test'
import { mkdirSync, writeFileSync } from 'node:fs'
import path from 'node:path'

const baseURL = process.env.VISUAL_AUDIT_URL || 'http://127.0.0.1:4173'
const outputDir = path.resolve('visual-audit/phase-6-2')

const viewports = {
  desktop: { width: 1440, height: 900 },
  narrowDesktop: { width: 900, height: 720 },
  tablet: { width: 768, height: 1024 },
  mobile: { width: 390, height: 844 }
}

const svgUriPrefix = 'data' + ':' + 'image/svg+xml' + ','

const sampleImage = svgUriPrefix + encodeURIComponent(
  '<svg xmlns="http://www.w3.org/2000/svg" width="800" height="600"><defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#a58d78"/><stop offset="1" stop-color="#6d5a48"/></linearGradient></defs><rect width="800" height="600" fill="url(#g)"/><circle cx="400" cy="300" r="120" fill="#f5f1ea" opacity="0.5"/></svg>'
)

const samplePortrait = svgUriPrefix + encodeURIComponent(
  '<svg xmlns="http://www.w3.org/2000/svg" width="640" height="800"><defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#c9b8a3"/><stop offset="1" stop-color="#777168"/></linearGradient></defs><rect width="640" height="800" fill="url(#g)"/><circle cx="320" cy="280" r="110" fill="#f5f1ea" opacity="0.6"/><ellipse cx="320" cy="620" rx="180" ry="150" fill="#f5f1ea" opacity="0.4"/></svg>'
)

const equipmentA = {
  id: 1,
  categoryId: 1,
  name: 'Sony A7 IV 套装',
  brand: 'Sony',
  model: 'ILCE-7M4',
  description: '全画幅微单机身，搭配 24-70mm 变焦镜头，适合商业人像与活动跟拍。',
  dailyPrice: 260,
  deposit: 3000,
  stock: 4,
  availableStock: 3,
  status: 'ON_SALE',
  images: JSON.stringify([sampleImage])
}

const equipmentB = {
  ...equipmentA,
  id: 2,
  categoryId: 2,
  name: 'Canon RF 50mm F1.2',
  brand: 'Canon',
  model: 'RF50',
  description: '大光圈定焦镜头，人像虚化表现出色。',
  dailyPrice: 180,
  deposit: 2200,
  stock: 2,
  availableStock: 2,
  images: '[]'
}

const photographerA = {
  id: 1,
  name: '林晓影像',
  avatar: samplePortrait,
  description: '十年商业拍摄经验，擅长自然光人像与编辑风格。',
  dailyPrice: 880,
  deposit: 500,
  status: 'AVAILABLE'
}

const photographerB = {
  ...photographerA,
  id: 2,
  name: '陈序工作室',
  avatar: '',
  description: '服务婚纱、品牌 Lookbook 与短途旅行拍摄。',
  dailyPrice: 680,
  deposit: 400
}

const makeupA = {
  ...photographerA,
  id: 3,
  name: '苏芮造型',
  avatar: samplePortrait,
  description: '专注新娘妆容与时尚造型，服务覆盖全流程。',
  dailyPrice: 620,
  deposit: 300
}

const makeupB = {
  ...photographerA,
  id: 4,
  name: '何叶美妆',
  avatar: '',
  description: '擅长日常妆容教学与活动跟妆。',
  dailyPrice: 480,
  deposit: 260
}

const userOrder = {
  id: 1001,
  orderNo: 'ORD-20261210-0001',
  userId: 2,
  totalAmount: 780,
  depositAmount: 3500,
  actualAmount: 4280,
  discountAmount: 0,
  status: 'PENDING',
  startTime: '2026-12-20 09:00:00',
  endTime: '2026-12-22 18:00:00',
  createdAt: '2026-12-10 10:00:00'
}

const orderDetail = {
  ...userOrder,
  remark: '需要提前一天自提',
  rentalDays: 3,
  paymentStatus: 'UNPAID',
  returnStatus: 'NOT_RETURNED',
  user: {
    username: 'visual-user',
    realName: '视觉用户',
    role: 'USER',
    phone: '13800000000',
    email: 'visual@example.test',
    status: 1
  },
  items: [{
    resourceType: 'EQUIPMENT',
    resourceId: 1,
    resourceNameSnapshot: 'Sony A7 IV 套装',
    dailyPriceSnapshot: 260,
    quantity: 1,
    depositSnapshot: 3000,
    subtotal: 780
  }]
}

function envelope(data) {
  return { code: 200, success: true, message: 'success', data }
}

function fulfillJson(route, data) {
  return route.fulfill({
    status: 200,
    contentType: 'application/json',
    body: JSON.stringify(envelope(data))
  })
}

async function installApiMocks(page) {
  await page.route('**/api/**', async (route) => {
    const request = route.request()
    const url = new URL(request.url())
    const pathName = url.pathname.replace(/^\/api/, '')

    if (!url.pathname.startsWith('/api/')) {
      return route.fallback()
    }

    if (request.method() !== 'GET') {
      return fulfillJson(route, null)
    }

    if (pathName === '/user/info') {
      return fulfillJson(route, { id: 2, username: 'visual-user', realName: '视觉用户', role: 'USER' })
    }
    if (pathName === '/categories/list') {
      return fulfillJson(route, [
        { id: 1, name: '相机机身', icon: 'Camera', sort: 1 },
        { id: 2, name: '镜头', icon: 'Lens', sort: 2 },
        { id: 3, name: '灯光', icon: 'Light', sort: 3 },
        { id: 4, name: '稳定器', icon: 'Stabilizer', sort: 4 }
      ])
    }
    if (pathName === '/equipment/list') {
      return fulfillJson(route, [equipmentA, equipmentB])
    }
    if (pathName === '/equipment/1') {
      return fulfillJson(route, equipmentA)
    }
    if (pathName === '/photographers/list') {
      return fulfillJson(route, [photographerA, photographerB])
    }
    if (pathName === '/photographers/1') {
      return fulfillJson(route, photographerA)
    }
    if (pathName === '/makeup-artists/list') {
      return fulfillJson(route, [makeupA, makeupB])
    }
    if (pathName === '/makeup-artists/3') {
      return fulfillJson(route, makeupA)
    }
    if (pathName === '/orders/my') {
      return fulfillJson(route, { records: [userOrder], total: 1, page: 1, size: 10 })
    }
    if (pathName === '/orders/1001') {
      return fulfillJson(route, orderDetail)
    }
    if (pathName === '/admin/dashboard') {
      return fulfillJson(route, {
        totalEquipment: 24,
        totalOrders: 128,
        totalUsers: 46,
        pendingOrders: 5,
        recentOrders: [userOrder]
      })
    }
    if (pathName === '/admin/equipment/list') {
      return fulfillJson(route, { records: [equipmentA, equipmentB], total: 2, page: 1, size: 10 })
    }
    if (pathName === '/admin/categories/list') {
      return fulfillJson(route, [
        { id: 1, name: '相机机身', icon: 'Camera', sort: 1 },
        { id: 2, name: '镜头', icon: 'Lens', sort: 2 }
      ])
    }
    if (pathName === '/admin/photographers/list') {
      return fulfillJson(route, { records: [photographerA, photographerB], total: 2, page: 1, size: 10 })
    }
    if (pathName === '/admin/makeup-artists/list') {
      return fulfillJson(route, { records: [makeupA, makeupB], total: 2, page: 1, size: 10 })
    }
    if (pathName === '/admin/orders/list') {
      return fulfillJson(route, { records: [userOrder], total: 1, page: 1, size: 10 })
    }
    if (pathName === '/admin/orders/1001') {
      return fulfillJson(route, orderDetail)
    }
    if (pathName === '/admin/charts') {
      return fulfillJson(route, {
        revenueTrend: [
          { date: '12-04', revenue: 1200 },
          { date: '12-05', revenue: 2400 },
          { date: '12-06', revenue: 1800 },
          { date: '12-07', revenue: 3200 },
          { date: '12-08', revenue: 2600 },
          { date: '12-09', revenue: 3600 },
          { date: '12-10', revenue: 2900 }
        ],
        orderStatus: [
          { status: 'PENDING', count: 5 },
          { status: 'PAID', count: 12 },
          { status: 'RENTING', count: 8 },
          { status: 'COMPLETED', count: 96 },
          { status: 'CANCELLED', count: 6 },
          { status: 'OVERDUE', count: 1 }
        ],
        hotEquipment: [
          { equipment_name: 'Sony A7 IV', total_rent: 42 },
          { equipment_name: 'Canon RF 50mm', total_rent: 31 },
          { equipment_name: 'LED 摄影灯', total_rent: 24 },
          { equipment_name: '稳定器', total_rent: 18 },
          { equipment_name: '三脚架', total_rent: 12 }
        ]
      })
    }
    if (pathName === '/admin/maintenance/list') {
      return fulfillJson(route, {
        records: [{
          id: 1,
          equipmentId: 2,
          type: 'REPAIR',
          description: '镜头对焦环阻尼异常，送修检测',
          cost: 260,
          status: 'IN_PROGRESS',
          createdBy: 1,
          createdAt: '2026-12-08 14:20:00'
        }],
        total: 1,
        page: 1,
        size: 10
      })
    }

    return fulfillJson(route, null)
  })
}

const user = { id: 2, username: 'visual-user', realName: '视觉用户', role: 'USER' }
const admin = { id: 1, username: 'visual-admin', realName: '视觉管理员', role: 'ADMIN' }

async function seedSession(page, role) {
  const account = role === 'ADMIN' ? admin : user
  await page.addInitScript((sessionUser) => {
    localStorage.setItem('token', `visual-token-${sessionUser.role}`)
    localStorage.setItem('userId', String(sessionUser.id))
    localStorage.setItem('role', sessionUser.role)
    localStorage.setItem('username', sessionUser.username)
    localStorage.setItem('realName', sessionUser.realName)
  }, account)
}

const targets = [
  { key: 'login', path: '/login', auth: null, core: true },
  { key: 'home', path: '/home', auth: null, core: true },
  { key: 'equipment', path: '/equipment', auth: null, core: true },
  { key: 'equipment-detail', path: '/equipment/1', auth: null, core: true },
  { key: 'photographers', path: '/photographers', auth: null, core: true },
  { key: 'photographer-detail', path: '/photographers/1', auth: null, core: true },
  { key: 'makeup-artists', path: '/makeup-artists', auth: null, core: true },
  { key: 'makeup-artist-detail', path: '/makeup-artists/3', auth: null, core: true },
  { key: 'user-orders', path: '/orders', auth: 'USER', core: true },
  { key: 'order-detail', path: '/orders/1001', auth: 'USER', core: true },
  { key: 'admin-dashboard', path: '/admin', auth: 'ADMIN', core: true },
  { key: 'admin-equipment', path: '/admin/equipment', auth: 'ADMIN', core: true },
  { key: 'admin-categories', path: '/admin/categories', auth: 'ADMIN', core: false },
  { key: 'admin-photographers', path: '/admin/photographers', auth: 'ADMIN', core: false },
  { key: 'admin-makeup-artists', path: '/admin/makeup-artists', auth: 'ADMIN', core: false },
  { key: 'admin-orders', path: '/admin/orders', auth: 'ADMIN', core: true },
  { key: 'admin-order-detail', path: '/admin/orders/1001', auth: 'ADMIN', core: true },
  { key: 'admin-charts', path: '/admin/charts', auth: 'ADMIN', core: true },
  { key: 'admin-maintenance', path: '/admin/maintenance', auth: 'ADMIN', core: true }
]

function measureLayout(page) {
  return page.evaluate(() => {
    const main = document.querySelector('.main-content')
    const candidates = [document.documentElement, document.body, main].filter(Boolean)
    return {
      viewport: { width: window.innerWidth, height: window.innerHeight },
      horizontalOverflow: candidates.some(node => node.scrollWidth > node.clientWidth + 1),
      pageScrollable: main
        ? main.scrollHeight > main.clientHeight + 1
        : document.documentElement.scrollHeight > document.documentElement.clientHeight + 1
    }
  })
}

async function captureTarget(page, viewportName, target) {
  if (target.auth) {
    await seedSession(page, target.auth)
  } else {
    await page.addInitScript(() => localStorage.clear())
  }
  await page.goto(`${baseURL}${target.path}`)
  await page.waitForLoadState('networkidle')
  await page.waitForTimeout(150)
  const metrics = await measureLayout(page)
  const fileName = `${target.key}-${viewportName}.png`
  await page.screenshot({ path: path.join(outputDir, fileName), fullPage: true })
  results.push({ viewport: viewportName, target: target.key, screenshot: fileName, ...metrics })
}

mkdirSync(outputDir, { recursive: true })
const browser = await chromium.launch()
const results = []

try {
  for (const [viewportName, viewport] of Object.entries(viewports)) {
    const context = await browser.newContext({ viewport })
    const page = await context.newPage()
    await installApiMocks(page)

    for (const target of targets) {
      if (viewportName === 'desktop' || target.core) {
        await captureTarget(page, viewportName, target)
      }
    }

    if (viewportName === 'mobile') {
      await seedSession(page, 'USER')
      await page.goto(`${baseURL}/home`)
      await page.waitForLoadState('networkidle')
      await page.getByRole('button', { name: '打开导航菜单' }).click()
      await page.waitForTimeout(300)
      await page.screenshot({ path: path.join(outputDir, 'mobile-drawer-390.png'), fullPage: false })
      results.push({ viewport: 'mobile', target: 'mobile-drawer', screenshot: 'mobile-drawer-390.png', ...(await measureLayout(page)) })
    }

    if (viewportName === 'desktop') {
      await seedSession(page, 'ADMIN')
      await page.goto(`${baseURL}/admin/equipment`)
      await page.waitForLoadState('networkidle')
      await page.getByRole('button', { name: '新增器材' }).click()
      await page.waitForTimeout(300)
      await page.screenshot({ path: path.join(outputDir, 'admin-equipment-create-dialog-1440.png'), fullPage: false })
      results.push({ viewport: 'desktop', target: 'admin-equipment-create-dialog', screenshot: 'admin-equipment-create-dialog-1440.png' })

      await page.goto(`${baseURL}/admin/categories`)
      await page.waitForLoadState('networkidle')
      await page.getByRole('button', { name: '新增分类' }).click()
      await page.waitForTimeout(300)
      await page.screenshot({ path: path.join(outputDir, 'admin-category-create-dialog-1440.png'), fullPage: false })
      results.push({ viewport: 'desktop', target: 'admin-category-create-dialog', screenshot: 'admin-category-create-dialog-1440.png' })
    }

    await context.close()
  }
} finally {
  await browser.close()
}

writeFileSync(path.join(outputDir, 'visual-audit-results.json'), JSON.stringify(results, null, 2))
console.log(`Captured ${results.length} visual checks in ${outputDir}`)
