import { chromium } from '@playwright/test'
import { mkdirSync, writeFileSync } from 'node:fs'
import path from 'node:path'

const baseURL = process.env.VISUAL_AUDIT_URL || 'http://127.0.0.1:4173'
const outputDir = path.resolve('visual-audit/phase-6-1')
const viewports = [
  { name: 'mobile-390', width: 390, height: 844 },
  { name: 'tablet-768', width: 768, height: 1024 },
  { name: 'narrow-desktop-900', width: 900, height: 720 },
  { name: 'desktop-1440', width: 1440, height: 900 }
]

const targets = [
  { key: 'home', path: '/home', auth: null },
  { key: 'equipment', path: '/equipment', auth: null },
  { key: 'photographers', path: '/photographers', auth: null },
  { key: 'makeup-artists', path: '/makeup-artists', auth: null },
  { key: 'user-orders', path: '/orders', auth: 'USER' },
  { key: 'admin-dashboard', path: '/admin', auth: 'ADMIN' },
  { key: 'login', path: '/login', auth: null }
]

const user = {
  id: 2,
  username: 'visual-user',
  realName: '视觉用户',
  role: 'USER'
}

const admin = {
  id: 1,
  username: 'visual-admin',
  realName: '视觉管理员',
  role: 'ADMIN'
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

    if (pathName === '/categories/list') {
      return fulfillJson(route, [
        { id: 1, name: '相机机身', icon: 'Camera', sort: 1 },
        { id: 2, name: '镜头', icon: 'Lens', sort: 2 },
        { id: 3, name: '灯光', icon: 'Light', sort: 3 },
        { id: 4, name: '稳定器', icon: 'Stabilizer', sort: 4 }
      ])
    }

    if (pathName === '/equipment/list') {
      return fulfillJson(route, [{
        id: 1,
        categoryId: 1,
        name: 'Sony A7 IV 套装',
        brand: 'Sony',
        model: 'ILCE-7M4',
        dailyPrice: 260,
        deposit: 3000,
        stock: 4,
        availableStock: 3,
        status: 'ON_SALE',
        images: '[]'
      }, {
        id: 2,
        categoryId: 2,
        name: 'Canon RF 50mm F1.2',
        brand: 'Canon',
        model: 'RF50',
        dailyPrice: 180,
        deposit: 2200,
        stock: 2,
        availableStock: 2,
        status: 'ON_SALE',
        images: '[]'
      }])
    }

    if (pathName === '/photographers/list' || pathName === '/makeup-artists/list') {
      return fulfillJson(route, [{
        id: 1,
        name: pathName.includes('photographers') ? '林晓影像' : '苏芮造型',
        avatar: '',
        description: '十年商业拍摄与造型经验，擅长自然光与编辑风格。',
        dailyPrice: 880,
        deposit: 500,
        status: 'AVAILABLE'
      }, {
        id: 2,
        name: pathName.includes('photographers') ? '陈序工作室' : '何叶美妆',
        avatar: '',
        description: '服务婚纱、品牌 Lookbook 与短途旅行拍摄。',
        dailyPrice: 680,
        deposit: 400,
        status: 'AVAILABLE'
      }])
    }

    if (pathName === '/orders/my') {
      return fulfillJson(route, {
        records: [{
          id: 1001,
          orderNo: 'ORD-2026-12-1001',
          totalAmount: 520,
          depositAmount: 1000,
          actualAmount: 1520,
          status: 'PENDING',
          startTime: '2026-12-20 09:00:00',
          endTime: '2026-12-22 18:00:00'
        }],
        total: 1,
        page: 1,
        size: 10
      })
    }

    if (pathName === '/admin/dashboard') {
      return fulfillJson(route, {
        totalEquipment: 24,
        totalOrders: 128,
        totalUsers: 46,
        pendingOrders: 5,
        recentOrders: [{
          id: 1001,
          orderNo: 'ORD-2026-12-1001',
          userId: 2,
          actualAmount: 1520,
          status: 'PENDING',
          startTime: '2026-12-20 09:00:00',
          endTime: '2026-12-22 18:00:00'
        }]
      })
    }

    return fulfillJson(route, null)
  })
}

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

function measureLayout(page) {
  return page.evaluate(() => {
    const main = document.querySelector('.main-content')
    const dialog = document.querySelector('.el-message-box')
    const viewport = {
      width: window.innerWidth,
      height: window.innerHeight
    }
    const overflowCandidates = [
      document.documentElement,
      document.body,
      main
    ].filter(Boolean)
    return {
      viewport,
      horizontalOverflow: overflowCandidates.some(node => node.scrollWidth > node.clientWidth + 1),
      documentScrollWidth: document.documentElement.scrollWidth,
      clientScrollWidth: document.documentElement.clientWidth,
      pageScrollable: main
        ? main.scrollHeight > main.clientHeight + 1
        : document.documentElement.scrollHeight > document.documentElement.clientHeight + 1,
      focusedElementAfterTab: document.activeElement ? document.activeElement.tagName : 'BODY',
      dialog: dialog
        ? (() => {
            const box = dialog.getBoundingClientRect()
            return {
              width: box.width,
              height: box.height,
              left: box.left,
              right: box.right,
              top: box.top,
              bottom: box.bottom,
              withinViewport: box.left >= 0 && box.top >= 0 && box.right <= viewport.width + 1 && box.bottom <= viewport.height + 1
            }
          })()
        : null
    }
  })
}

mkdirSync(outputDir, { recursive: true })
const browser = await chromium.launch()
const results = []

try {
  for (const viewport of viewports) {
    const context = await browser.newContext({ viewport: { width: viewport.width, height: viewport.height } })
    const page = await context.newPage()
    await installApiMocks(page)

    for (const target of targets) {
      if (target.auth) {
        await seedSession(page, target.auth)
      } else {
        await page.addInitScript(() => localStorage.clear())
      }

      await page.goto(`${baseURL}${target.path}`)
      await page.waitForLoadState('networkidle')
      await page.waitForTimeout(120)
      const metrics = await measureLayout(page)

      await page.keyboard.press('Tab')
      metrics.focusedElementAfterTab = await page.evaluate(() => (
        document.activeElement ? `${document.activeElement.tagName}:${document.activeElement.getAttribute('aria-label') || document.activeElement.textContent?.trim().slice(0, 40) || ''}` : 'BODY'
      ))

      const fileName = `${target.key}-${viewport.name}.png`
      await page.screenshot({ path: path.join(outputDir, fileName), fullPage: true })
      results.push({ viewport: viewport.name, target: target.key, screenshot: fileName, ...metrics })
    }

    if (viewport.name === 'mobile-390') {
      await seedSession(page, 'USER')
      await page.goto(`${baseURL}/home`)
      await page.waitForLoadState('networkidle')
      await page.getByRole('button', { name: '打开导航菜单' }).click()
      await page.waitForTimeout(300)
      await page.screenshot({ path: path.join(outputDir, `mobile-drawer-390.png`), fullPage: false })

      await page.getByRole('button', { name: '退出登录' }).click()
      await page.waitForSelector('.el-message-box')
      await page.waitForTimeout(120)
      const dialogMetrics = await measureLayout(page)
      await page.screenshot({ path: path.join(outputDir, `logout-dialog-390.png`), fullPage: false })
      results.push({ viewport: 'mobile-390', target: 'mobile-drawer', screenshot: 'mobile-drawer-390.png', ...dialogMetrics })
    }

    await context.close()
  }
} finally {
  await browser.close()
}

writeFileSync(path.join(outputDir, 'visual-audit-results.json'), JSON.stringify(results, null, 2))
console.log(`Captured ${results.length} visual checks in ${outputDir}`)
