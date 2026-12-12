/**
 * 生成 README 展示截图（docs/screenshots/*.webp）。
 *
 * 依赖：后端 8080 + 前端 4173 已启动；本机已安装 Chrome。
 * 管理端截图使用 dev profile 的已知 JWT 密钥在本地签发只读 token，
 * 不写入数据库、不修改任何业务数据。
 *
 * 用法：node tools/capture-readme-screenshots.mjs
 */
import { createRequire } from 'node:module'
import { createHmac } from 'node:crypto'
import { mkdir, writeFile } from 'node:fs/promises'
import { dirname, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'

// 依赖来自 frontend/package.json（@playwright/test、sharp），
// 本脚本位于仓库根的 tools/ 下，需显式按 frontend 解析。
const require = createRequire(new URL('../frontend/package.json', import.meta.url))
const { chromium } = require('@playwright/test')
const sharp = require('sharp')

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const OUT_DIR = resolve(ROOT, 'docs/screenshots')
const BASE_URL = process.env.CAPTURE_BASE_URL || 'http://127.0.0.1:4173'
const DEV_JWT_SECRET =
  process.env.DEV_JWT_SECRET || 'local-dev-only-jwt-secret-change-before-prod-32bytes'

const VIEWPORT = { width: 1600, height: 1000 }

function base64url(input) {
  return Buffer.from(input)
    .toString('base64')
    .replace(/=+$/, '')
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
}

function mintToken({ userId, username, role }) {
  const header = base64url(JSON.stringify({ alg: 'HS256' }))
  const now = Math.floor(Date.now() / 1000)
  const payload = base64url(
    JSON.stringify({ sub: username, userId, role, iat: now, exp: now + 3600 })
  )
  const signature = createHmac('sha256', DEV_JWT_SECRET)
    .update(`${header}.${payload}`)
    .digest('base64')
    .replace(/=+$/, '')
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
  return `${header}.${payload}.${signature}`
}

const ADMIN_SESSION = { userId: 1, username: 'admin', role: 'ADMIN', realName: '管理员' }

const PAGES = [
  { file: '01-home', path: '/home', label: '首页', session: null, settle: 1600 },
  { file: '02-equipment', path: '/equipment', label: '器材商城', session: null, settle: 1200 },
  { file: '03-equipment-detail', path: '/equipment/1', label: '器材详情与预约', session: null, settle: 1200 },
  { file: '04-admin-dashboard', path: '/admin', label: '管理后台看板', session: ADMIN_SESSION, settle: 1400 },
  { file: '05-admin-equipment', path: '/admin/equipment', label: '器材管理', session: ADMIN_SESSION, settle: 1200 },
  { file: '06-admin-orders', path: '/admin/orders', label: '订单管理', session: ADMIN_SESSION, settle: 1200 },
  { file: '07-admin-charts', path: '/admin/charts', label: '数据图表', session: ADMIN_SESSION, settle: 1800 },
  { file: '08-login', path: '/login', label: '登录', session: null, settle: 1400 }
]

async function main() {
  await mkdir(OUT_DIR, { recursive: true })
  const browser = await chromium.launch({ channel: 'chrome' })
  const results = []

  for (const target of PAGES) {
    const context = await browser.newContext({
      viewport: VIEWPORT,
      deviceScaleFactor: 1,
      locale: 'zh-CN'
    })

    if (target.session) {
      const token = mintToken(target.session)
      await context.addInitScript(
        ({ token, session }) => {
          localStorage.setItem('token', token)
          localStorage.setItem('userId', String(session.userId))
          localStorage.setItem('role', session.role)
          localStorage.setItem('username', session.username)
          localStorage.setItem('realName', session.realName || '')
        },
        { token, session: target.session }
      )
    }

    const page = await context.newPage()
    const failures = []
    page.on('response', (response) => {
      if (response.url().includes('/api/') && response.status() >= 400) {
        failures.push(`${response.status()} ${response.url()}`)
      }
    })

    await page.goto(`${BASE_URL}${target.path}`, { waitUntil: 'networkidle' })
    await page.waitForTimeout(target.settle)

    const png = await page.screenshot({ fullPage: false })
    const webpPath = resolve(OUT_DIR, `${target.file}.webp`)
    await sharp(png).webp({ quality: 82, effort: 5 }).toFile(webpPath)

    const { width, height } = await sharp(webpPath).metadata()
    results.push({ file: `${target.file}.webp`, label: target.label, width, height, failures })
    await context.close()
  }

  await browser.close()

  let report = `# README 截图捕获报告\n\n基准：${BASE_URL}，视口 ${VIEWPORT.width}x${VIEWPORT.height}\n\n`
  report += '| 文件 | 页面 | 尺寸 | API 失败 |\n|---|---|---|---|\n'
  for (const item of results) {
    const fail = item.failures.length ? item.failures.join('<br>') : '无'
    report += `| ${item.file} | ${item.label} | ${item.width}x${item.height} | ${fail} |\n`
  }
  await writeFile(resolve(OUT_DIR, 'CAPTURE_REPORT.md'), report, 'utf8')
  console.log(report)
}

main().catch((error) => {
  console.error(error)
  process.exit(1)
})
