import { expect, test } from '@playwright/test'

const TEST_USER = {
  id: 2,
  username: 'test-user',
  password: 'test-password',
  realName: '测试用户',
  role: 'USER'
}

const TEST_ADMIN = {
  id: 1,
  username: 'test-admin',
  password: 'test-password',
  realName: '测试管理员',
  role: 'ADMIN'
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

function fulfillError(route, message, status = 400) {
  return fulfillJson(route, {
    code: status,
    success: false,
    message,
    data: null
  }, status)
}

function createUserOrder(status = 'PENDING') {
  return {
    id: 1001,
    orderNo: 'ORD-20261209-0001',
    userId: TEST_USER.id,
    primaryResourceType: 'EQUIPMENT',
    primaryResourceName: '测试相机',
    resources: [{ resourceType: 'EQUIPMENT', resourceName: '测试相机' }],
    totalAmount: 360,
    depositAmount: 1000,
    actualAmount: 1360,
    discountAmount: 0,
    status,
    startTime: '2026-12-20 09:00:00',
    endTime: '2026-12-22 18:00:00',
    createdAt: '2026-12-09 10:00:00'
  }
}

function createOrderDetail(status = 'PENDING') {
  const order = createUserOrder(status)
  return {
    ...order,
    remark: 'E2E 测试订单',
    rentalDays: 3,
    paymentStatus: status === 'PAID' ? 'PAID' : 'UNPAID',
    returnStatus: 'NOT_RETURNED',
    user: {
      username: TEST_USER.username,
      realName: TEST_USER.realName,
      role: TEST_USER.role,
      phone: '13800000000',
      email: 'e2e@example.test',
      status: 1
    },
    items: [
      {
        resourceType: 'EQUIPMENT',
        resourceId: 1,
        resourceNameSnapshot: '测试相机',
        dailyPriceSnapshot: 120,
        quantity: 1,
        depositSnapshot: 1000,
        subtotal: 360
      }
    ]
  }
}

async function seedSession(page, role) {
  const account = role === 'ADMIN' ? TEST_ADMIN : TEST_USER
  await page.addInitScript((user) => {
    localStorage.setItem('token', `e2e-token-${user.role}`)
    localStorage.setItem('userId', String(user.id))
    localStorage.setItem('role', user.role)
    localStorage.setItem('username', user.username)
    localStorage.setItem('realName', user.realName)
  }, account)
}

async function installApiMocks(page) {
  const state = {
    categories: [
      { id: 1, name: '相机', icon: 'Camera', sort: 1 },
      { id: 2, name: '镜头', icon: 'Lens', sort: 2 }
    ],
    equipment: [
      {
        id: 1,
        categoryId: 1,
        name: '测试相机',
        brand: 'Spring',
        model: 'S1',
        description: '浏览器自动化测试器材',
        dailyPrice: 120,
        deposit: 1000,
        stock: 3,
        availableStock: 3,
        status: 'ON_SALE',
        images: '[]'
      }
    ],
    userOrders: [createUserOrder()],
    adminOrders: [createUserOrder()],
    loginCalls: [],
    createOrderCalls: [],
    cancelCalls: [],
    equipmentCreateCalls: [],
    equipmentUpdateCalls: [],
    stockAdjustmentCalls: [],
    categoryCreateCalls: [],
    categoryUpdateCalls: [],
    categoryDeleteCalls: []
  }
  let nextEquipmentId = 10
  let nextCategoryId = 10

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

    if (method === 'POST' && path === '/auth/login') {
      state.loginCalls.push(body)
      const account = body?.username === TEST_ADMIN.username ? TEST_ADMIN : TEST_USER
      return fulfillJson(route, envelope({
        token: `e2e-token-${account.role}`,
        userId: account.id,
        role: account.role,
        username: account.username,
        realName: account.realName
      }))
    }

    if (method === 'GET' && path === '/user/info') {
      return fulfillJson(route, envelope(TEST_USER))
    }

    if (method === 'GET' && path === '/categories/list') {
      return fulfillJson(route, envelope(state.categories))
    }

    if (method === 'GET' && path === '/equipment/list') {
      return fulfillJson(route, envelope(state.equipment))
    }

    if (method === 'GET' && /^\/equipment\/\d+\/availability$/.test(path)) {
      const startDate = url.searchParams.get('startDate')
      const endDate = url.searchParams.get('endDate')
      const days = []
      if (startDate && endDate) {
        const cursor = new Date(`${startDate}T00:00:00`)
        const last = new Date(`${endDate}T00:00:00`)
        while (cursor <= last) {
          const year = cursor.getFullYear()
          const month = String(cursor.getMonth() + 1).padStart(2, '0')
          const day = String(cursor.getDate()).padStart(2, '0')
          days.push({
            date: `${year}-${month}-${day}`,
            capacity: 3,
            available: 3,
            status: 'AVAILABLE'
          })
          cursor.setDate(cursor.getDate() + 1)
        }
      }
      return fulfillJson(route, envelope(days))
    }

    if (method === 'GET' && /^\/equipment\/\d+$/.test(path)) {
      return fulfillJson(route, envelope(state.equipment[0]))
    }

    if (method === 'POST' && path === '/orders/create') {
      state.createOrderCalls.push(body)
      const newOrder = {
        ...createUserOrder(),
        id: 1002,
        orderNo: 'ORD-20261209-0002',
        startTime: body.startTime,
        endTime: body.endTime
      }
      state.userOrders.unshift(newOrder)
      return fulfillJson(route, envelope({ id: newOrder.id, orderNo: newOrder.orderNo }))
    }

    if (method === 'GET' && path === '/orders/my') {
      const status = url.searchParams.get('status')
      const records = status
        ? state.userOrders.filter(order => order.status === status)
        : state.userOrders
      return fulfillJson(route, envelope({
        records,
        total: records.length,
        page: Number(url.searchParams.get('page') || 1),
        size: Number(url.searchParams.get('size') || 10)
      }))
    }

    if (method === 'PUT' && /^\/orders\/cancel\/\d+$/.test(path)) {
      const id = Number(path.split('/').pop())
      state.cancelCalls.push(id)
      const order = state.userOrders.find(item => item.id === id)
      if (order) order.status = 'CANCELLED'
      return fulfillJson(route, envelope(true))
    }

    if (method === 'PUT' && /^\/orders\/complete\/\d+$/.test(path)) {
      return fulfillJson(route, envelope(true))
    }

    if (method === 'GET' && /^\/orders\/\d+$/.test(path)) {
      return fulfillJson(route, envelope(createOrderDetail()))
    }

    if (method === 'GET' && path === '/admin/categories/list') {
      return fulfillJson(route, envelope(state.categories))
    }

    if (method === 'POST' && path === '/admin/categories') {
      state.categoryCreateCalls.push(body)
      const category = { id: nextCategoryId++, ...body }
      state.categories.push(category)
      return fulfillJson(route, envelope(category))
    }

    if (method === 'PUT' && /^\/admin\/categories\/\d+$/.test(path)) {
      const id = Number(path.split('/').pop())
      state.categoryUpdateCalls.push({ id, body })
      const category = state.categories.find(item => item.id === id)
      if (category) Object.assign(category, body)
      return fulfillJson(route, envelope(category))
    }

    if (method === 'DELETE' && /^\/admin\/categories\/\d+$/.test(path)) {
      const id = Number(path.split('/').pop())
      state.categoryDeleteCalls.push(id)
      if (state.equipment.some(item => item.categoryId === id)) {
        return fulfillError(route, '分类仍被器材引用，不能删除', 400)
      }
      state.categories = state.categories.filter(item => item.id !== id)
      return fulfillJson(route, envelope(true))
    }

    if (method === 'GET' && path === '/admin/equipment/list') {
      return fulfillJson(route, envelope({
        records: state.equipment,
        total: state.equipment.length,
        page: Number(url.searchParams.get('page') || 1),
        size: Number(url.searchParams.get('size') || 10)
      }))
    }

    if (method === 'POST' && path === '/admin/equipment') {
      state.equipmentCreateCalls.push(body)
      const equipment = {
        id: nextEquipmentId++,
        ...body,
        availableStock: body.stock,
        images: '[]'
      }
      state.equipment.push(equipment)
      return fulfillJson(route, envelope(equipment))
    }

    if (method === 'PUT' && /^\/admin\/equipment\/\d+\/stock$/.test(path)) {
      const id = Number(path.split('/')[3])
      state.stockAdjustmentCalls.push({ id, stock: body.stock })
      const equipment = state.equipment.find(item => item.id === id)
      if (equipment) {
        equipment.stock = body.stock
        equipment.availableStock = body.stock
      }
      return fulfillJson(route, envelope(equipment))
    }

    if (method === 'PUT' && /^\/admin\/equipment\/\d+$/.test(path)) {
      const id = Number(path.split('/').pop())
      state.equipmentUpdateCalls.push({ id, body })
      const equipment = state.equipment.find(item => item.id === id)
      if (equipment) Object.assign(equipment, body)
      return fulfillJson(route, envelope(equipment))
    }

    if (method === 'GET' && path === '/admin/orders/list') {
      const status = url.searchParams.get('status')
      const records = status
        ? state.adminOrders.filter(order => order.status === status)
        : state.adminOrders
      return fulfillJson(route, envelope({
        records,
        total: records.length,
        page: Number(url.searchParams.get('page') || 1),
        size: Number(url.searchParams.get('size') || 10)
      }))
    }

    if (method === 'GET' && /^\/admin\/orders\/\d+$/.test(path)) {
      return fulfillJson(route, envelope(createOrderDetail()))
    }

    if (method === 'POST' && path === '/upload') {
      return fulfillJson(route, envelope({ url: '/uploads/e2e-test.jpg' }))
    }

    return fulfillError(route, `Unhandled E2E API route: ${method} ${path}`, 404)
  })

  return state
}

async function fillDateTime(page, placeholder, value) {
  const input = page.getByPlaceholder(placeholder)
  await input.click()
  await input.fill(value)
  await input.press('Tab')
}

test('普通用户可以通过登录页登录', async ({ page }) => {
  const state = await installApiMocks(page)
  await page.goto('/login')

  await page.getByPlaceholder('用户名').fill(TEST_USER.username)
  await page.getByPlaceholder('密码').fill(TEST_USER.password)
  await page.getByRole('button', { name: '登录', exact: true }).click()

  await expect(page).toHaveURL(/\/home$/)
  await expect(page.getByText(`你好，${TEST_USER.realName}`)).toBeVisible()
  expect(state.loginCalls).toHaveLength(1)
})

test('普通用户可以浏览器材列表', async ({ page }) => {
  await installApiMocks(page)
  await page.goto('/equipment')

  await expect(page.getByRole('heading', { name: '摄影器材' })).toBeVisible()
  await expect(page.getByText('测试相机')).toBeVisible()
  await expect(page.getByText('¥120/天')).toBeVisible()
  await expect(page.getByText('近7日可用 3 台')).toBeVisible()
})

test('普通用户可以从器材详情创建订单并进入订单列表', async ({ page }) => {
  await seedSession(page, 'USER')
  const state = await installApiMocks(page)
  await page.goto('/equipment/1')

  await expect(page.getByRole('heading', { name: '测试相机' })).toBeVisible()
  await fillDateTime(page, '选择开始时间', '2026-12-20 09:00:00')
  await fillDateTime(page, '选择结束时间', '2026-12-22 18:00:00')
  await page.getByRole('button', { name: '立即预约' }).click()

  await expect(page).toHaveURL(/\/orders$/)
  await expect.poll(() => state.createOrderCalls.length).toBe(1)
  expect(state.createOrderCalls[0].items).toEqual([
    { resourceType: 'EQUIPMENT', resourceId: 1, quantity: 1 }
  ])
  await expect(page.locator('.orders-table .el-table__row')).toHaveCount(2)
  await expect(page.getByText('ORD-20261209')).toHaveCount(0)
  await expect(page.locator('.resource-type').first()).toHaveText('器材')
  await expect(page.locator('.resource-name').first()).toHaveText('测试相机')
})

test('普通用户可以通过日历选择区间后预约', async ({ page }) => {
  await seedSession(page, 'USER')
  const state = await installApiMocks(page)
  await page.goto('/equipment/1')

  await expect(page.getByRole('heading', { name: '测试相机' })).toBeVisible()
  const monthLabel = page.locator('.calendar-month')
  await expect(monthLabel).toBeVisible()
  for (let step = 0; step < 24; step += 1) {
    const text = (await monthLabel.textContent())?.trim() || ''
    if (text === '2026 年 12 月') break
    await page.getByRole('button', { name: '下个月' }).click()
  }
  await expect(monthLabel).toHaveText('2026 年 12 月')

  await page.locator('[data-date="2026-12-20"]').click()
  await page.locator('[data-date="2026-12-22"]').click()
  await expect(page.getByText('共 3 天')).toBeVisible()
  await expect(page.getByPlaceholder('选择开始时间')).toHaveValue('2026-12-20 09:00:00')
  await expect(page.getByPlaceholder('选择结束时间')).toHaveValue('2026-12-22 18:00:00')

  await page.getByRole('button', { name: '立即预约' }).click()
  await expect(page).toHaveURL(/\/orders$/)
  await expect.poll(() => state.createOrderCalls.length).toBe(1)
  expect(state.createOrderCalls[0]).toMatchObject({
    startTime: '2026-12-20 09:00:00',
    endTime: '2026-12-22 18:00:00',
    items: [{ resourceType: 'EQUIPMENT', resourceId: 1, quantity: 1 }]
  })
})

test('普通用户可以查看订单详情和下单快照', async ({ page }) => {
  await seedSession(page, 'USER')
  await installApiMocks(page)
  await page.goto('/orders/1001')

  await expect(page.getByRole('heading', { name: 'ORD-20261209-0001' })).toBeVisible()
  await expect(page.getByText('下单应付（含押金）')).toBeVisible()
  await expect(page.getByText('测试相机')).toBeVisible()
  await expect(page.getByText('订单明细')).toBeVisible()
})

test('普通用户可以取消待审核订单', async ({ page }) => {
  await seedSession(page, 'USER')
  const state = await installApiMocks(page)
  await page.goto('/orders')

  const row = page.locator('.el-table__row').filter({ hasText: '测试相机' })
  await expect(row).toBeVisible()
  await row.getByRole('button', { name: '取消' }).click()
  await page.getByRole('button', { name: 'OK' }).click()

  await expect.poll(() => state.cancelCalls).toEqual([1001])
  await expect(row.getByText('已取消')).toBeVisible()
})

test('管理员可以通过登录页进入管理后台', async ({ page }) => {
  const state = await installApiMocks(page)
  await page.goto('/login')

  await page.getByPlaceholder('用户名').fill(TEST_ADMIN.username)
  await page.getByPlaceholder('密码').fill(TEST_ADMIN.password)
  await page.getByRole('button', { name: '登录', exact: true }).click()

  await expect(page).toHaveURL(/\/home$/)
  await expect(page.getByText(`你好，${TEST_ADMIN.realName}`)).toBeVisible()
  await page.getByRole('button', { name: '管理后台' }).click()
  await expect(page.getByRole('menuitem', { name: '数据看板' })).toBeVisible()
  await expect(page.getByRole('menuitem', { name: '器材管理' })).toBeVisible()
  await expect(page.getByRole('menuitem', { name: '分类管理' })).toBeVisible()
  expect(state.loginCalls).toHaveLength(1)
})

test('管理员可以查看包含用户信息和快照的订单详情', async ({ page }) => {
  await seedSession(page, 'ADMIN')
  await installApiMocks(page)
  await page.goto('/admin/orders/1001')

  await expect(page.getByRole('heading', { name: 'ORD-20261209-0001' })).toBeVisible()
  await expect(page.getByRole('heading', { name: '用户信息' })).toBeVisible()
  await expect(page.getByText(TEST_USER.username)).toBeVisible()
  await expect(page.getByText('名称（下单快照）')).toBeVisible()
  await expect(page.getByText('测试相机')).toBeVisible()
})

test('管理员可以新增、编辑器材并调整库存', async ({ page }) => {
  await seedSession(page, 'ADMIN')
  const state = await installApiMocks(page)
  await page.goto('/admin/equipment')

  await expect(page.getByTestId('admin-equipment-page')).toBeVisible()
  await page.getByRole('button', { name: '新增器材' }).click()
  await page.getByTestId('equipment-name-input').fill('E2E 灯架')
  await page.getByTestId('equipment-form-submit').click()

  await expect.poll(() => state.equipmentCreateCalls.length).toBe(1)
  expect(state.equipmentCreateCalls[0]).toMatchObject({
    name: 'E2E 灯架',
    categoryId: 1,
    stock: 1
  })

  let row = page.locator('.el-table__row').filter({ hasText: 'E2E 灯架' })
  await expect(row).toBeVisible()
  await row.getByRole('button', { name: '编辑' }).click()
  await page.getByTestId('equipment-name-input').fill('E2E 灯架已改')
  await page.getByTestId('equipment-form-submit').click()

  await expect.poll(() => state.equipmentUpdateCalls.length).toBe(1)
  expect(state.equipmentUpdateCalls[0].body.name).toBe('E2E 灯架已改')

  row = page.locator('.el-table__row').filter({ hasText: 'E2E 灯架已改' })
  await row.getByRole('button', { name: '库存' }).click()
  const stockDialog = page.getByRole('dialog', { name: '调整库存容量' })
  await stockDialog.getByRole('spinbutton').fill('4')
  await stockDialog.getByRole('button', { name: '保存库存' }).click()

  await expect.poll(() => state.stockAdjustmentCalls.length).toBe(1)
  expect(state.stockAdjustmentCalls[0]).toEqual({ id: 10, stock: 4 })
  await expect(page.locator('.el-table__row').filter({ hasText: 'E2E 灯架已改' }).getByText('4/4')).toBeVisible()
})

test('管理员可以新增、编辑和删除未被引用的分类', async ({ page }) => {
  await seedSession(page, 'ADMIN')
  const state = await installApiMocks(page)
  await page.goto('/admin/categories')

  await expect(page.getByTestId('admin-category-page')).toBeVisible()
  await page.getByRole('button', { name: '新增分类' }).click()
  await page.getByTestId('category-name-input').fill('E2E 分类')
  await page.getByTestId('category-form-submit').click()

  await expect.poll(() => state.categoryCreateCalls.length).toBe(1)
  expect(state.categoryCreateCalls[0].name).toBe('E2E 分类')

  let row = page.locator('.el-table__row').filter({ hasText: 'E2E 分类' })
  await expect(row).toBeVisible()
  await row.getByRole('button', { name: '编辑' }).click()
  await page.getByTestId('category-name-input').fill('E2E 分类已改')
  await page.getByTestId('category-form-submit').click()

  await expect.poll(() => state.categoryUpdateCalls.length).toBe(1)
  expect(state.categoryUpdateCalls[0].body.name).toBe('E2E 分类已改')

  row = page.locator('.el-table__row').filter({ hasText: 'E2E 分类已改' })
  await row.getByRole('button', { name: '删除' }).click()
  await page.getByRole('button', { name: 'OK' }).click()

  await expect.poll(() => state.categoryDeleteCalls).toEqual([10])
  await expect(page.locator('.el-table__row').filter({ hasText: 'E2E 分类已改' })).toHaveCount(0)
})

test('未登录用户访问管理页面会被重定向到登录页', async ({ page }) => {
  await installApiMocks(page)
  await page.goto('/admin/equipment')

  await expect(page).toHaveURL(/\/login$/)
  await expect(page.getByRole('heading', { name: '登录' })).toBeVisible()
})

test('普通用户访问管理页面会被重定向到首页', async ({ page }) => {
  await seedSession(page, 'USER')
  await installApiMocks(page)
  await page.goto('/admin/equipment')

  await expect(page).toHaveURL(/\/home$/)
  await expect(page.getByText(`你好，${TEST_USER.realName}`)).toBeVisible()
})
