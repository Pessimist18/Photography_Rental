import { chromium } from '@playwright/test'
import { mkdirSync } from 'node:fs'
import { fileURLToPath } from 'node:url'

const BASE_URL = process.env.QA_BASE_URL || 'http://localhost:4173'
const WIDTHS = [1440, 1024, 768, 390]
const ROUTES = [
  { path: '/home', name: 'home' },
  { path: '/equipment', name: 'equipment' },
  { path: '/photographers', name: 'photographers' },
  { path: '/makeup-artists', name: 'makeup-artists' },
  { path: '/login', name: 'login' }
]

const outputDir = fileURLToPath(new URL('../visual-audit/editorial-images/', import.meta.url))
mkdirSync(outputDir, { recursive: true })

const browser = await chromium.launch()
const results = []

for (const width of WIDTHS) {
  const context = await browser.newContext({ viewport: { width, height: 900 } })
  for (const route of ROUTES) {
    const page = await context.newPage()
    await page.route('**/api/**', async (route) => {
      const { pathname } = new URL(route.request().url())
      const payloads = {
        '/api/categories/list': [
          { id: 1, name: '机身' },
          { id: 2, name: '镜头' },
          { id: 3, name: '灯光' }
        ],
        '/api/equipment/list': [1, 2, 3, 4].map(id => ({
          id,
          name: ['全画幅机身', '定焦镜头', '影棚灯具', '背景支架'][id - 1],
          brand: 'Studio',
          model: `No. ${id}`,
          categoryId: id,
          categoryName: ['机身', '镜头', '灯光', '影棚'][id - 1],
          images: null,
          dailyPrice: 100 + id * 20,
          availableStock: 2,
          status: 'ON_SALE'
        })),
        '/api/photographers/list': [1, 2].map(id => ({
          id,
          name: ['Lin Yi', 'Zhou Lan'][id - 1],
          avatar: null,
          description: 'Portrait and studio photography.',
          dailyPrice: 899,
          status: 'AVAILABLE'
        })),
        '/api/makeup-artists/list': [1, 2].map(id => ({
          id,
          name: ['Su He', 'Chen Xi'][id - 1],
          avatar: null,
          description: 'Editorial makeup and hair styling.',
          dailyPrice: 599,
          status: 'AVAILABLE'
        }))
      }
      const match = Object.keys(payloads).find(path => pathname.endsWith(path))
        if (!match) return route.continue()
        await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ code: 200, message: 'ok', data: payloads[match] })
      })
    })
    await page.goto(`${BASE_URL}${route.path}`, { waitUntil: 'networkidle' })
    // Scroll through the page so IntersectionObserver reveals and lazy images settle
    await page.evaluate(async () => {
      const step = window.innerHeight * 0.7
      for (let y = 0; y <= document.body.scrollHeight; y += step) {
        window.scrollTo(0, y)
        await new Promise((resolve) => setTimeout(resolve, 220))
      }
      window.scrollTo(0, 0)
    })
    await page.waitForTimeout(900)
    const metrics = await page.evaluate(() => ({
      scrollWidth: document.documentElement.scrollWidth,
      innerWidth: window.innerWidth
    }))
    const hasHorizontalScroll = metrics.scrollWidth > metrics.innerWidth + 1
    results.push({ width, route: route.path, ...metrics, hasHorizontalScroll })
    await page.screenshot({ path: `${outputDir}${route.name}-${width}.png`, fullPage: true })
    await page.close()
  }
  await context.close()
}

await browser.close()
console.log(JSON.stringify(results, null, 2))
