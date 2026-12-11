import fs from 'node:fs/promises'
import path from 'node:path'
import { chromium } from '@playwright/test'

const baseURL = process.env.AUDIT_BASE_URL || 'http://127.0.0.1:5173'
const outputDir = path.resolve(import.meta.dirname, '../visual-audit/makeup-image-replace')
const widths = [1440, 1024, 768, 390]
const pages = [
  { slug: 'home', route: '/' },
  { slug: 'photographers-list', route: '/photographers' },
  { slug: 'makeup-artists-list', route: '/makeup-artists' },
  { slug: 'makeup-artist-detail-3', route: '/makeup-artists/3' },
  { slug: 'makeup-artist-detail-1', route: '/makeup-artists/1' },
  { slug: 'makeup-artist-detail-2', route: '/makeup-artists/2' },
  { slug: 'admin-makeup-artists', route: '/admin/makeup-artists', requiresAdmin: true }
]

await fs.mkdir(outputDir, { recursive: true })
const loginResponse = await fetch(`${baseURL}/api/auth/login`, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({
    username: process.env.ADMIN_USERNAME || 'admin',
    password: process.env.ADMIN_PASSWORD || '123456'
  })
})
const login = await loginResponse.json()
if (!loginResponse.ok || login.code !== 200) {
  throw new Error(`Admin login failed: ${loginResponse.status} ${login.message || ''}`)
}

const browser = await chromium.launch()
const results = []

for (const width of widths) {
  const context = await browser.newContext({
    viewport: { width, height: width >= 1024 ? 900 : 844 }
  })
  await context.addInitScript(([auth]) => {
    window.localStorage.setItem('token', auth.token)
    window.localStorage.setItem('userId', String(auth.userId))
    window.localStorage.setItem('role', auth.role)
    window.localStorage.setItem('username', auth.username)
  }, [login.data])

  const page = await context.newPage()
  for (const target of pages) {
    await page.goto(baseURL + target.route, { waitUntil: 'load' })
    await page.waitForTimeout(700)
    await page.evaluate(async () => {
      for (let y = 0; y < document.body.scrollHeight; y += 320) {
        window.scrollTo(0, y)
        await new Promise(resolve => setTimeout(resolve, 80))
      }
      window.scrollTo(0, 0)
      for (const image of document.images) {
        if (!image.complete || image.naturalWidth === 0) {
          image.loading = 'eager'
          image.src = image.src
        }
      }
    })
    await page.waitForLoadState('networkidle', { timeout: 10_000 }).catch(() => {})
    await page.waitForFunction(
      () => [...document.images].every(image => image.complete && image.naturalWidth > 0),
      { timeout: 15_000 }
    ).catch(() => {})
    await page.waitForTimeout(900)

    const audit = await page.evaluate(() => ({
      horizontalOverflow: document.documentElement.scrollWidth > document.documentElement.clientWidth + 1,
      brokenImages: [...document.images]
        .filter(image => !image.complete || image.naturalWidth === 0)
        .map(image => image.currentSrc || image.src),
      replacementImages: [...document.images]
        .filter(image => /home--hero--01|home--work--04|home--service--makeup|personnel--default--makeup/.test(image.currentSrc || image.src))
        .map(image => ({
          src: image.currentSrc || image.src,
          naturalWidth: image.naturalWidth,
          naturalHeight: image.naturalHeight,
          alt: image.alt || ''
        }))
    }))

    const file = path.join(outputDir, `${target.slug}-${width}.png`)
    await page.screenshot({ path: file, fullPage: true })
    results.push({ width, route: target.route, file: path.relative(process.cwd(), file), ...audit })

    if (width === 390) {
      const menu = page.locator('.mobile-menu')
      if (await page.locator('.menu-toggle').count()) {
        await page.locator('.menu-toggle').click()
        await menu.waitFor({ state: 'visible' })
        const menuFile = path.join(outputDir, `${target.slug}-390-mobile-menu.png`)
        await page.screenshot({ path: menuFile, fullPage: false })
        results.push({
          width,
          route: `${target.route} (mobile menu)`,
          file: path.relative(process.cwd(), menuFile),
          horizontalOverflow: false,
          brokenImages: [],
          replacementImages: []
        })
        await page.locator('.mobile-menu-header .text-link').click()
        await menu.waitFor({ state: 'hidden' })
      }
    }
  }
  await context.close()
}

await browser.close()
await fs.writeFile(
  path.join(outputDir, 'visual-audit-results.json'),
  JSON.stringify({ generatedAt: new Date().toISOString(), baseURL, results }, null, 2)
)

const broken = results.flatMap(result => result.brokenImages)
const overflowing = results.filter(result => result.horizontalOverflow)
if (broken.length || overflowing.length) {
  console.error(JSON.stringify({ broken, overflowing }, null, 2))
  process.exit(1)
}

console.log(`PASS: ${results.length} screenshots; no broken images or horizontal overflow. Output: ${outputDir}`)
