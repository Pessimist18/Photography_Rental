#!/usr/bin/env node

import { mkdir, writeFile } from 'node:fs/promises'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import { chromium, request } from '@playwright/test'

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const outputDir = path.join(root, 'visual-audit', 'product-photos')
const baseURL = process.env.PLAYWRIGHT_BASE_URL || 'http://127.0.0.1:8080'
const apiBaseURL = process.env.API_BASE_URL || baseURL
const viewports = [
  { name: '1440', width: 1440, height: 900 },
  { name: '1024', width: 1024, height: 768 },
  { name: '768', width: 768, height: 1024 },
  { name: '390', width: 390, height: 844 }
]
const corePages = [
  { key: 'home', path: '/home' },
  { key: 'equipment-list', path: '/equipment' },
  { key: 'equipment-detail', path: '/equipment/2' },
  { key: 'admin-equipment', path: '/admin/equipment', admin: true }
]
const detailSpotChecks = [
  { key: 'equipment-detail-1', path: '/equipment/1' },
  { key: 'equipment-detail-3', path: '/equipment/3' },
  { key: 'equipment-detail-4', path: '/equipment/4' },
  { key: 'equipment-detail-5', path: '/equipment/5' },
  { key: 'equipment-detail-6', path: '/equipment/6' },
  { key: 'equipment-detail-7', path: '/equipment/7' },
  { key: 'equipment-detail-8', path: '/equipment/8' }
]

async function loginAdmin() {
  const username = process.env.ADMIN_USERNAME || 'admin'
  const password = process.env.ADMIN_PASSWORD
  if (!password) return { token: '', warning: 'ADMIN_PASSWORD not set; admin screenshots skipped.' }

  const context = await request.newContext({ baseURL: apiBaseURL })
  const response = await context.post('/api/auth/login', {
    data: { username, password }
  })
  const body = await response.json().catch(() => ({}))
  await context.dispose()

  if (!response.ok() || body?.code !== 200 || !body?.data?.token) {
    return { token: '', warning: 'Admin login failed; admin screenshots skipped.' }
  }
  return {
    token: body.data.token,
    userId: body.data.userId,
    username: body.data.username,
    role: body.data.role
  }
}

async function inspectPage(page, target, viewport, contextState) {
  const failedResponses = []
  const responseListener = response => {
    if (response.status() >= 400 && /\/(uploads|assets)\//.test(response.url())) {
      failedResponses.push({ url: response.url(), status: response.status() })
    }
  }
  page.on('response', responseListener)

  await page.goto(baseURL + target.path, { waitUntil: 'networkidle' })
  await page.evaluate(async () => {
    await new Promise(resolve => {
      let position = 0
      const step = () => {
        position += Math.round(window.innerHeight * 0.7)
        window.scrollTo(0, position)
        if (position >= document.body.scrollHeight) {
          window.scrollTo(0, 0)
          setTimeout(resolve, 350)
        } else {
          setTimeout(step, 120)
        }
      }
      step()
    })
    window.scrollTo(0, 0)
  })
  await page.waitForLoadState('networkidle')

  const audit = await page.evaluate(() => ({
    horizontalScroll: document.documentElement.scrollWidth > document.documentElement.clientWidth + 1,
    scrollWidth: document.documentElement.scrollWidth,
    clientWidth: document.documentElement.clientWidth,
    pageErrors: Array.from(document.body.innerText.matchAll(/内容加载失败|加载失败/g))
      .map(match => match[0]),
    brokenImages: Array.from(document.images)
      .filter(image => image.complete && image.naturalWidth === 0 && image.src)
      .map(image => ({ src: image.currentSrc || image.src, alt: image.alt })),
    productImages: Array.from(document.images)
      .filter(image => /\/uploads\/equipment--/.test(image.currentSrc || image.src))
      .map(image => ({
        src: image.currentSrc || image.src,
        alt: image.alt,
        naturalWidth: image.naturalWidth,
        naturalHeight: image.naturalHeight
      }))
  }))

  const screenshot = `${target.key}-${viewport.name}.png`
  await page.screenshot({ path: path.join(outputDir, screenshot), fullPage: true })
  page.off('response', responseListener)

  return {
    page: target.key,
    path: target.path,
    viewport: viewport.name,
    screenshot,
    productImages: audit.productImages,
    brokenImages: audit.brokenImages,
    pageErrors: audit.pageErrors,
    failedResponses,
    horizontalScroll: audit.horizontalScroll,
    scrollWidth: audit.scrollWidth,
    clientWidth: audit.clientWidth,
    adminAuth: contextState.adminAuth
  }
}

async function main() {
  await mkdir(outputDir, { recursive: true })
  const auth = await loginAdmin()
  const contextState = { adminAuth: Boolean(auth.token) }
  const results = []
  const skipped = []

  const browser = await chromium.launch()
  for (const viewport of viewports) {
    const context = await browser.newContext({ viewport: { width: viewport.width, height: viewport.height } })
    if (auth.token) {
      await context.addInitScript(([token, userId, role, username]) => {
        localStorage.setItem('token', token)
        localStorage.setItem('userId', String(userId))
        localStorage.setItem('role', role)
        localStorage.setItem('username', username)
      }, [auth.token, auth.userId || 1, auth.role || 'ADMIN', auth.username || 'admin'])
    }

    const page = await context.newPage()
    for (const target of corePages) {
      if (target.admin && !auth.token) {
        skipped.push(`${target.key}-${viewport.name}: ${auth.warning}`)
        continue
      }
      results.push(await inspectPage(page, target, viewport, contextState))
    }
    if (viewport.name === '1440') {
      for (const target of detailSpotChecks) {
        results.push(await inspectPage(page, target, viewport, contextState))
      }
    }
    await context.close()
  }
  await browser.close()

  const failures = results.filter(result => (
    result.horizontalScroll ||
    result.brokenImages.length ||
    result.pageErrors.length ||
    result.failedResponses.length
  ))
  const summary = {
    generatedAt: new Date().toISOString(),
    baseURL,
    viewportCount: viewports.length,
    resultCount: results.length,
    skipped,
    failureCount: failures.length,
    failures,
    results
  }
  await writeFile(
    path.join(outputDir, 'visual-audit-results.json'),
    `${JSON.stringify(summary, null, 2)}\n`
  )

  console.log(`Screenshots: ${results.length}`)
  console.log(`Failures: ${failures.length}`)
  if (skipped.length) console.warn(skipped.join('\n'))
  if (failures.length) {
    for (const failure of failures) {
      console.warn(`${failure.page}@${failure.viewport}: scroll=${failure.horizontalScroll}, broken=${failure.brokenImages.length}, failedResponses=${failure.failedResponses.length}`)
    }
    process.exitCode = 1
  }
}

main().catch(error => {
  console.error(error)
  process.exitCode = 1
})
