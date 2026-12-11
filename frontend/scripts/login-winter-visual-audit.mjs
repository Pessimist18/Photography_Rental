import { chromium, expect } from '@playwright/test'
import { mkdirSync, writeFileSync } from 'node:fs'
import path from 'node:path'

const baseURL = process.env.LOGIN_AUDIT_URL || 'http://127.0.0.1:4173'
const outputDir = path.resolve('visual-audit/login-winter')
const viewports = [
  { name: 'desktop-1440', width: 1440, height: 900, expectedImage: 'login--bg--winter--desktop' },
  { name: 'narrow-desktop-1024', width: 1024, height: 768, expectedImage: 'login--bg--winter--desktop' },
  { name: 'tablet-768', width: 768, height: 1024, expectedImage: 'login--bg--winter--desktop' },
  { name: 'mobile-390', width: 390, height: 844, expectedImage: 'login--bg--winter--mobile' }
]

mkdirSync(outputDir, { recursive: true })
const browser = await chromium.launch()
const results = []

try {
  for (const viewport of viewports) {
    const context = await browser.newContext({ viewport: { width: viewport.width, height: viewport.height } })
    const page = await context.newPage()
    await page.addInitScript(() => localStorage.clear())
    await page.goto(`${baseURL}/login`, { waitUntil: 'domcontentloaded' })
    await page.waitForSelector('.login-panel')
    await page.waitForFunction(() => document.querySelector('.login-media-image')?.complete === true, null, { timeout: 15_000 })
    await page.waitForTimeout(200)

    const metrics = await page.evaluate(() => {
      const panel = document.querySelector('.login-panel')
      const image = document.querySelector('.login-media-image')
      const box = panel?.getBoundingClientRect() || new DOMRect()
      const input = document.querySelector('.login-form-block .el-input__wrapper')
      return {
        viewport: { width: window.innerWidth, height: window.innerHeight },
        panelCenter: {
          x: Number((box.left + box.width / 2).toFixed(1)),
          y: Number((box.top + box.height / 2).toFixed(1))
        },
        panelSize: { width: Math.round(box.width), height: Math.round(box.height) },
        image: {
          currentSource: image?.currentSrc.split('/').at(-1),
          naturalSize: image ? `${image.naturalWidth}x${image.naturalHeight}` : null,
          renderedSize: image ? `${Math.round(image.getBoundingClientRect().width)}x${Math.round(image.getBoundingClientRect().height)}` : null,
          objectFit: image ? getComputedStyle(image).objectFit : null
        },
        panelStyle: panel ? {
          background: getComputedStyle(panel).backgroundColor,
          border: getComputedStyle(panel).border,
          borderRadius: getComputedStyle(panel).borderRadius,
          boxShadow: getComputedStyle(panel).boxShadow
        } : null,
        inputStyle: input ? {
          height: getComputedStyle(input).height,
          background: getComputedStyle(input).backgroundColor,
          borderRadius: getComputedStyle(input).borderRadius
        } : null,
        horizontalOverflow: document.documentElement.scrollWidth > document.documentElement.clientWidth + 1
      }
    })

    metrics.expectedImage = viewport.expectedImage
    metrics.imageMatchesBreakpoint = metrics.image.currentSource?.includes(viewport.expectedImage)
    metrics.centered = Math.abs(metrics.panelCenter.x - metrics.viewport.width / 2) <= 1 &&
      Math.abs(metrics.panelCenter.y - metrics.viewport.height / 2) <= 1
    metrics.passed = metrics.centered && metrics.imageMatchesBreakpoint &&
      metrics.panelSize.width <= 440 && !metrics.horizontalOverflow

    const fileName = `login--winter--${viewport.name}.png`
    await page.screenshot({ path: path.join(outputDir, fileName), fullPage: false })
    results.push({ viewport: viewport.name, screenshot: fileName, ...metrics })
    await context.close()
  }

  const suffix = Date.now().toString().slice(-8)
  const account = {
    username: `winter_${suffix}`,
    password: 'Winter123456',
    realName: '冬季视觉验证',
    phone: `138${suffix}`
  }
  const interactionContext = await browser.newContext({ viewport: { width: 1440, height: 900 } })
  const page = await interactionContext.newPage()
  const registerResponse = await interactionContext.request.post(`${baseURL}/api/auth/register`, {
    data: account
  })
  const registered = await registerResponse.json()

  await page.route('**/api/auth/login', async route => {
    await new Promise(resolve => setTimeout(resolve, 450))
    await route.continue()
  })
  await page.addInitScript(() => localStorage.clear())
  await page.goto(`${baseURL}/login`, { waitUntil: 'domcontentloaded' })
  await page.waitForSelector('.login-panel')

  const loginButton = page.getByRole('button', { name: '登录', exact: true })
  await page.getByPlaceholder('用户名').fill(account.username)
  await page.getByPlaceholder('密码').fill(account.password)
  await page.keyboard.press('Enter')
  await expect.poll(() => loginButton.evaluate(node => node.classList.contains('is-loading'))).toBe(true)
  await expect(page).toHaveURL(/\/home$/, { timeout: 10_000 })

  await page.addInitScript(() => localStorage.clear())
  await page.goto(`${baseURL}/login`, { waitUntil: 'domcontentloaded' })
  await page.waitForSelector('.login-panel')
  await page.getByPlaceholder('用户名').fill(account.username)
  const passwordInput = page.getByPlaceholder('密码')
  await passwordInput.fill('Editorial123')
  await page.locator('.login-form-block .el-input__suffix').first().click()
  const revealedType = await passwordInput.getAttribute('type')
  await page.locator('.login-form-block .el-input__suffix').first().click()
  const hiddenType = await passwordInput.getAttribute('type')

  await page.getByPlaceholder('用户名').fill('invalid-winter-user')
  await passwordInput.fill('WrongPassword123')
  await page.getByRole('button', { name: '登录', exact: true }).click()
  await expect(page.locator('.el-message--error')).toBeVisible({ timeout: 10_000 })
  const errorMessage = await page.locator('.el-message--error').textContent()

  await page.getByText('去注册').click()
  await expect(page.getByRole('heading', { name: '注册账号' })).toBeVisible()
  await page.getByPlaceholder('手机号').fill('123')
  await page.getByRole('button', { name: '注册', exact: true }).click()
  const validationColor = await page.locator('.login-form-block .el-form-item__error').first().evaluate(node => getComputedStyle(node).color)

  const interactionResult = {
    register: { status: registerResponse.status(), code: registered.code, success: registered.success || registered.data },
    loginRedirect: true,
    passwordToggle: { revealedType, hiddenType },
    errorMessage: errorMessage?.trim(),
    validationColor
  }
  results.push({ viewport: 'interactions', ...interactionResult })
  writeFileSync(path.join(outputDir, 'interaction-results.json'), JSON.stringify(interactionResult, null, 2))
  await interactionContext.close()
} finally {
  await browser.close()
}

writeFileSync(path.join(outputDir, 'visual-audit-results.json'), JSON.stringify(results, null, 2))
console.log(JSON.stringify(results, null, 2))
