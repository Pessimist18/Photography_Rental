import { expect, test } from '@playwright/test'

const TEST_USER = {
  id: 2,
  username: 'test-user',
  password: 'test-password',
  realName: '测试用户',
  role: 'USER'
}

const PHOTOGRAPHER = {
  id: 1,
  name: 'Lin Yi',
  avatar: '',
  description: '以自然光与克制的构图记录人物的真实状态，擅长肖像与生活方式拍摄。',
  dailyPrice: 899,
  deposit: 200,
  status: 'AVAILABLE'
}

const PHOTOGRAPHER_ZHOU_LAN = {
  id: 2,
  name: '周岚',
  avatar: '',
  description: '擅长婚礼跟拍、纪实现场和自然光人像。',
  dailyPrice: 1299,
  deposit: 300,
  status: 'AVAILABLE'
}

const MAKEUP_ARTIST = {
  id: 3,
  name: '苏禾',
  avatar: '',
  description: '专注清透底妆与镜头前的自然妆效，长期参与时尚与人像拍摄。',
  dailyPrice: 680,
  deposit: 0,
  status: 'UNAVAILABLE'
}

const MAKEUP_ARTIST_CHEN_XI = {
  id: 2,
  name: '陈汐',
  avatar: '',
  description: '擅长清冷质感与空气感妆容，长期参与时尚与人像拍摄。',
  dailyPrice: 899,
  deposit: 200,
  status: 'AVAILABLE'
}

const envelope = (data, message = 'success') => ({
  code: 200,
  success: true,
  message,
  data
})

function fulfillJson(route, data, status = 200) {
  return route.fulfill({
    status,
    contentType: 'application/json',
    body: JSON.stringify(data)
  })
}

async function seedSession(page) {
  await page.addInitScript((user) => {
    localStorage.setItem('token', `e2e-token-${user.role}`)
    localStorage.setItem('userId', String(user.id))
    localStorage.setItem('role', user.role)
    localStorage.setItem('username', user.username)
    localStorage.setItem('realName', user.realName)
  }, TEST_USER)
}

async function installApiMocks(page) {
  const state = {
    createOrderCalls: [],
    userOrders: []
  }

  await page.route('**/api/**', async (route) => {
    const request = route.request()
    const method = request.method()
    const url = new URL(request.url())
    if (!url.pathname.startsWith('/api/')) {
      return route.fallback()
    }
    const path = url.pathname.replace(/^\/api/, '')
    let body = null

    if (request.postData() && !request.postData().startsWith('------')) {
      body = request.postDataJSON()
    }

    if (method === 'GET' && path === '/user/info') {
      return fulfillJson(route, envelope(TEST_USER))
    }

    if (method === 'GET' && path === '/photographers/1') {
      return fulfillJson(route, envelope(PHOTOGRAPHER))
    }

    if (method === 'GET' && path === '/photographers/2') {
      return fulfillJson(route, envelope(PHOTOGRAPHER_ZHOU_LAN))
    }

    if (method === 'GET' && path === '/makeup-artists/3') {
      return fulfillJson(route, envelope(MAKEUP_ARTIST))
    }

    if (method === 'GET' && path === '/makeup-artists/2') {
      return fulfillJson(route, envelope(MAKEUP_ARTIST_CHEN_XI))
    }

    if (method === 'POST' && path === '/orders/create') {
      state.createOrderCalls.push(body)
      const order = {
        id: 2001,
        orderNo: 'ORD-20261215-0001',
        userId: TEST_USER.id,
        primaryResourceType: 'PHOTOGRAPHER',
        primaryResourceName: PHOTOGRAPHER.name,
        resources: [{ resourceType: 'PHOTOGRAPHER', resourceName: PHOTOGRAPHER.name }],
        totalAmount: 2697,
        depositAmount: 200,
        actualAmount: 2897,
        discountAmount: 0,
        status: 'PENDING',
        startTime: body.startTime,
        endTime: body.endTime,
        createdAt: '2026-12-15 10:00:00'
      }
      state.userOrders.unshift(order)
      return fulfillJson(route, envelope({ id: order.id, orderNo: order.orderNo }))
    }

    if (method === 'GET' && path === '/orders/my') {
      const records = state.userOrders
      return fulfillJson(route, envelope({
        records,
        total: records.length,
        page: Number(url.searchParams.get('page') || 1),
        size: Number(url.searchParams.get('size') || 10)
      }))
    }

    return fulfillJson(route, {
      code: 404,
      success: false,
      message: `Unhandled E2E API route: ${method} ${path}`,
      data: null
    }, 404)
  })

  return state
}

async function fillDateTime(page, placeholder, value) {
  const input = page.getByPlaceholder(placeholder)
  await input.click()
  await input.fill(value)
  await input.press('Tab')
}

test('人员详情页展示刊头、拼贴与服务信息，并可用灯箱浏览作品', async ({ page }) => {
  await installApiMocks(page)
  await page.goto('/photographers/1')

  await expect(page.locator('h1.person-name')).toHaveText('Lin Yi')
  await expect(page.getByText('摄影师 · PHOTOGRAPHER')).toBeVisible()
  await expect(page.getByText('PORTFOLIO · 作品选辑')).toBeVisible()
  await expect(page.getByText('服务信息')).toBeVisible()
  await expect(page.getByText('预约档期')).toBeVisible()
  await expect(page.getByText('选择起止时间后显示预计费用')).toBeVisible()

  const eyebrowBox = await page.getByText('PORTFOLIO · 作品选辑').boundingBox()
  const collageBox = await page.locator('.collage').boundingBox()
  expect(Math.abs(eyebrowBox.x - collageBox.x)).toBeLessThan(2)
  expect(eyebrowBox.y).toBeLessThan(collageBox.y)
  expect(collageBox.y - (eyebrowBox.y + eyebrowBox.height)).toBeLessThanOrEqual(32)

  const tiles = page.locator('.collage-tile')
  await expect(tiles).toHaveCount(6)
  await tiles.first().scrollIntoViewIfNeeded()

  const heroBox = await page.locator('.collage-hero').boundingBox()
  const firstTileBox = await tiles.nth(0).boundingBox()
  const secondTileBox = await tiles.nth(1).boundingBox()
  const thirdTileBox = await tiles.nth(2).boundingBox()
  const lastTileBox = await tiles.nth(5).boundingBox()
  expect(Math.abs(firstTileBox.y - secondTileBox.y)).toBeLessThan(2)
  expect(thirdTileBox.y).toBeGreaterThan(firstTileBox.y)
  expect(secondTileBox.x).toBeGreaterThan(firstTileBox.x)
  expect(Math.abs((lastTileBox.y + lastTileBox.height) - (heroBox.y + heroBox.height))).toBeLessThan(2)

  const firstTile = page.getByRole('button', { name: '查看作品 1' })
  await firstTile.click()

  const dialog = page.getByRole('dialog', { name: '作品查看' })
  await expect(dialog).toBeVisible()
  await expect(dialog.locator('.lightbox-index')).toContainText('01 / 06')
  expect(await page.evaluate(() => document.body.style.overflow)).toBe('hidden')

  await page.keyboard.press('ArrowRight')
  await expect(dialog.locator('.lightbox-index')).toContainText('02 / 06')
  await page.keyboard.press('ArrowLeft')
  await expect(dialog.locator('.lightbox-index')).toContainText('01 / 06')

  await page.keyboard.press('Escape')
  await expect(dialog).toBeHidden()
  expect(await page.evaluate(() => document.body.style.overflow)).toBe('')
  expect(await page.evaluate(() => document.activeElement?.getAttribute('aria-label'))).toBe('查看作品 1')

  await firstTile.click()
  await expect(dialog).toBeVisible()
  await page.mouse.click(8, 8)
  await expect(dialog).toBeHidden()
})

test('未登录用户提交人员预约会被引导到登录页', async ({ page }) => {
  await installApiMocks(page)
  await page.goto('/photographers/1')

  await expect(page.locator('h1.person-name')).toHaveText('Lin Yi')
  await page.getByRole('button', { name: '提交预约' }).click()

  await expect(page).toHaveURL(/\/login$/)
  await expect(page.getByRole('heading', { name: '登录' })).toBeVisible()
})

test('已登录用户可通过人员详情页提交预约且 payload 保持不变', async ({ page }) => {
  await seedSession(page)
  const state = await installApiMocks(page)
  await page.goto('/photographers/1')

  await expect(page.locator('h1.person-name')).toHaveText('Lin Yi')
  await fillDateTime(page, '选择开始时间', '2026-12-20 09:00:00')
  await fillDateTime(page, '选择结束时间', '2026-12-22 18:00:00')

  await expect(page.locator('.summary-days')).toHaveText('共 3 天')
  await expect(page.locator('.summary-total')).toHaveText('¥2897')

  await page.getByRole('button', { name: '提交预约' }).click()

  await expect(page).toHaveURL(/\/orders$/)
  await expect.poll(() => state.createOrderCalls.length).toBe(1)
  const payload = state.createOrderCalls[0]
  expect(payload).toEqual({
    startTime: '2026-12-20 09:00:00',
    endTime: '2026-12-22 18:00:00',
    remark: '',
    items: [{
      resourceType: 'PHOTOGRAPHER',
      resourceId: 1,
      quantity: 1
    }]
  })
  expect('requestId' in payload).toBe(false)
})

test('不可预约的人员会禁用提交按钮并显示提示', async ({ page }) => {
  await installApiMocks(page)
  await page.goto('/makeup-artists/3')

  await expect(page.locator('h1.person-name')).toHaveText('苏禾')
  await expect(page.getByText('该化妆师当前不可预约')).toBeVisible()
  await expect(page.getByRole('button', { name: '提交预约' })).toBeDisabled()
  await expect(page.getByText('免押金')).toBeVisible()
})

test('两位化妆师详情页展示各自的专属作品集（按姓名命中，不受 id 漂移影响）', async ({ page }) => {
  await installApiMocks(page)

  // 苏禾：mock 里 id 为 3、avatar 为空，仍应按姓名命中第一套 su-he
  await page.goto('/makeup-artists/3')
  await expect(page.locator('h1.person-name')).toHaveText('苏禾')

  const suHero = page.locator('.collage-hero img')
  await expect(suHero).toHaveAttribute('src', /portfolio--makeup-artist--su-he--hero/)
  // 作品集保留素材原色，不再叠加灰阶滤镜
  await expect(suHero).toHaveCSS('filter', 'none')

  const suTiles = page.locator('.collage-tile img')
  await expect(suTiles).toHaveCount(6)
  await expect(suTiles.nth(0)).toHaveCSS('filter', 'none')
  for (let index = 0; index < 6; index += 1) {
    const pattern = new RegExp(`portfolio--makeup-artist--su-he--tile-0${index + 1}`)
    await expect(suTiles.nth(index)).toHaveAttribute('src', pattern)
    const src = await suTiles.nth(index).getAttribute('src')
    expect(src).not.toContain('home--work')
    expect(src).not.toContain('personnel--makeup-artist--')
  }
  const suFirstTileSrc = await suTiles.nth(0).getAttribute('src')

  // 点第 2 张 tile 打开灯箱
  await page.locator('.collage-tile').nth(1).scrollIntoViewIfNeeded()
  await page.locator('.collage-tile').nth(1).click()
  const dialog = page.getByRole('dialog', { name: '作品查看' })
  await expect(dialog).toBeVisible()
  await expect(dialog.locator('.lightbox-image')).toHaveAttribute('src', /portfolio--makeup-artist--su-he--tile-02/)
  await expect(dialog.locator('.lightbox-image')).toHaveCSS('filter', 'none')
  await expect(dialog.locator('.lightbox-index')).toContainText('02 / 06')
  await page.keyboard.press('Escape')
  await expect(dialog).toBeHidden()

  // 陈汐：第二套 chen-xi，且与苏禾无一张相同
  await page.goto('/makeup-artists/2')
  await expect(page.locator('h1.person-name')).toHaveText('陈汐')

  const chenHero = page.locator('.collage-hero img')
  await expect(chenHero).toHaveAttribute('src', /portfolio--makeup-artist--chen-xi--hero/)

  const chenTiles = page.locator('.collage-tile img')
  await expect(chenTiles).toHaveCount(6)
  for (let index = 0; index < 6; index += 1) {
    const pattern = new RegExp(`portfolio--makeup-artist--chen-xi--tile-0${index + 1}`)
    await expect(chenTiles.nth(index)).toHaveAttribute('src', pattern)
    const src = await chenTiles.nth(index).getAttribute('src')
    expect(src).not.toContain('home--work')
    expect(src).not.toContain('personnel--makeup-artist--')
  }
  const chenFirstTileSrc = await chenTiles.nth(0).getAttribute('src')
  expect(chenFirstTileSrc).not.toBe(suFirstTileSrc)
})

test('两位摄影师详情页展示各自的专属作品集（林一棚拍/情侣，周岚婚礼纪实/自然光）', async ({ page }) => {
  await installApiMocks(page)

  // 林一：mock 里虽为英文名 Lin Yi、avatar 为空，仍按姓名归一命中摄影师第一套 lin-yi
  await page.goto('/photographers/1')
  await expect(page.locator('h1.person-name')).toHaveText('Lin Yi')

  const linHero = page.locator('.collage-hero img')
  await expect(linHero).toHaveAttribute('src', /portfolio--photographer--lin-yi--hero/)
  await expect(linHero).toHaveCSS('filter', 'none')

  const linTiles = page.locator('.collage-tile img')
  await expect(linTiles).toHaveCount(6)
  await expect(linTiles.nth(0)).toHaveCSS('filter', 'none')
  for (let index = 0; index < 6; index += 1) {
    const pattern = new RegExp(`portfolio--photographer--lin-yi--tile-0${index + 1}`)
    await expect(linTiles.nth(index)).toHaveAttribute('src', pattern)
    const src = await linTiles.nth(index).getAttribute('src')
    expect(src).not.toContain('home--work')
    expect(src).not.toContain('personnel--')
    expect(src).not.toContain('makeup-artist')
  }
  const linFirstTileSrc = await linTiles.nth(0).getAttribute('src')

  // 打开林一第 3 张 tile 的灯箱
  await page.locator('.collage-tile').nth(2).scrollIntoViewIfNeeded()
  await page.locator('.collage-tile').nth(2).click()
  const dialog = page.getByRole('dialog', { name: '作品查看' })
  await expect(dialog).toBeVisible()
  await expect(dialog.locator('.lightbox-image')).toHaveAttribute('src', /portfolio--photographer--lin-yi--tile-03/)
  await expect(dialog.locator('.lightbox-image')).toHaveCSS('filter', 'none')
  await expect(dialog.locator('.lightbox-index')).toContainText('03 / 06')
  await page.keyboard.press('Escape')
  await expect(dialog).toBeHidden()

  // 周岚：第二套 zhou-lan，且与林一无一张相同
  await page.goto('/photographers/2')
  await expect(page.locator('h1.person-name')).toHaveText('周岚')

  const zhouHero = page.locator('.collage-hero img')
  await expect(zhouHero).toHaveAttribute('src', /portfolio--photographer--zhou-lan--hero/)
  await expect(zhouHero).toHaveCSS('filter', 'none')

  const zhouTiles = page.locator('.collage-tile img')
  await expect(zhouTiles).toHaveCount(6)
  for (let index = 0; index < 6; index += 1) {
    const pattern = new RegExp(`portfolio--photographer--zhou-lan--tile-0${index + 1}`)
    await expect(zhouTiles.nth(index)).toHaveAttribute('src', pattern)
    const src = await zhouTiles.nth(index).getAttribute('src')
    expect(src).not.toContain('home--work')
    expect(src).not.toContain('personnel--')
    expect(src).not.toContain('makeup-artist')
  }
  const zhouFirstTileSrc = await zhouTiles.nth(0).getAttribute('src')
  expect(zhouFirstTileSrc).not.toBe(linFirstTileSrc)
})

