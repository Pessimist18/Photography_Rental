import { expect, test } from '@playwright/test'

const CATEGORIES = [
  { id: 1, name: '相机', icon: 'Camera', sort: 1 },
  { id: 2, name: '镜头', icon: 'Lens', sort: 2 }
]

function buildEquipment() {
  const items = []
  const cameraBrands = ['Canon', 'Nikon', 'Sony']
  const lensBrands = ['Sigma', 'Canon', 'Sony']
  for (let id = 1; id <= 15; id += 1) {
    items.push({
      id,
      categoryId: 1,
      name: `测试机身 ${id}`,
      brand: cameraBrands[(id - 1) % 3],
      model: `Body-${id}`,
      description: '自动化测试机身',
      dailyPrice: 100 + id * 10,
      deposit: 1000,
      stock: 3,
      availableStock: 2,
      status: 'ON_SALE',
      images: '[]',
      createdAt: `2026-01-${String(id).padStart(2, '0')}T10:00:00`
    })
  }
  for (let id = 16; id <= 30; id += 1) {
    items.push({
      id,
      categoryId: 2,
      name: `测试镜头 ${id}`,
      brand: lensBrands[(id - 16) % 3],
      model: `Lens-${id}`,
      description: '自动化测试镜头',
      dailyPrice: 60 + (id - 15) * 5,
      deposit: 500,
      stock: 4,
      availableStock: 4,
      status: 'ON_SALE',
      images: '[]',
      createdAt: `2026-02-${String(id - 15).padStart(2, '0')}T10:00:00`
    })
  }
  return items
}

async function installEquipmentMocks(page) {
  const equipment = buildEquipment()
  await page.route('**/api/**', async (route) => {
    const request = route.request()
    const url = new URL(request.url())
    if (!url.pathname.startsWith('/api/')) {
      return route.fallback()
    }
    const path = url.pathname.replace(/^\/api/, '')
    if (request.method() === 'GET' && path === '/categories/list') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ code: 200, success: true, message: 'success', data: CATEGORIES })
      })
    }
    if (request.method() === 'GET' && path === '/equipment/list') {
      return route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ code: 200, success: true, message: 'success', data: equipment })
      })
    }
    return route.fulfill({
      status: 404,
      contentType: 'application/json',
      body: JSON.stringify({ code: 404, success: false, message: 'not found', data: null })
    })
  })
}

async function expectNoHorizontalOverflow(page) {
  const overflow = await page.evaluate(() => (
    document.scrollingElement.scrollWidth - document.scrollingElement.clientWidth
  ))
  expect(overflow).toBeLessThanOrEqual(0)
}

test.describe('器材商城', () => {
  test('默认加载全量上架器材并展示总数', async ({ page }) => {
    await installEquipmentMocks(page)
    await page.goto('/equipment')

    await expect(page.getByTestId('equipment-page')).toBeVisible()
    await expect(page.getByTestId('result-count')).toHaveText('共 30 件器材')
    await expect(page.locator('[data-testid="equipment-card"]')).toHaveCount(12)
    await expect(page).toHaveURL(/\/equipment$/)
    await expectNoHorizontalOverflow(page)
  })

  test('支持 URL 分类参数直达并保持同步', async ({ page }) => {
    await installEquipmentMocks(page)
    await page.goto('/equipment?categoryId=2')

    await expect(page.getByTestId('result-count')).toHaveText('共 15 件器材')
    await expect(page.locator('[data-testid="equipment-card"]').first()).toContainText('测试镜头 16')
    await expect(page).toHaveURL(/categoryId=2/)
    await expect(page.getByRole('button', { name: /分类：镜头/ })).toBeVisible()
  })

  test('品牌多选筛选更新列表、计数与 URL', async ({ page }) => {
    await installEquipmentMocks(page)
    await page.goto('/equipment')

    await page.getByRole('checkbox', { name: 'Canon' }).check()
    await expect(page.getByTestId('result-count')).toHaveText('共 10 件器材')
    await expect(page).toHaveURL(/brands=Canon/)
    await expect(page.getByRole('button', { name: /品牌：Canon/ })).toBeVisible()

    await page.getByRole('checkbox', { name: 'Sony' }).check()
    await expect(page.getByTestId('result-count')).toHaveText('共 20 件器材')
    await expect(page).toHaveURL(/brands=Canon%2CSony|brands=Canon,Sony/)
  })

  test('分类筛选后品牌计数按真实数据更新', async ({ page }) => {
    await installEquipmentMocks(page)
    await page.goto('/equipment')

    const canonOption = page.getByRole('checkbox', { name: 'Canon' }).locator('..')
    await expect(canonOption.getByText('10', { exact: true })).toBeVisible()

    await page.getByRole('radio', { name: '镜头' }).check()
    await expect(page.getByTestId('result-count')).toHaveText('共 15 件器材')
    await expect(canonOption.getByText('5', { exact: true })).toBeVisible()
  })

  test('价格排序真实生效并写入 URL', async ({ page }) => {
    await installEquipmentMocks(page)
    await page.goto('/equipment')

    await page.getByTestId('sort-select').selectOption('price-desc')
    await expect(page).toHaveURL(/sort=price-desc/)
    const firstCard = page.locator('[data-testid="equipment-card"]').first()
    await expect(firstCard).toContainText('测试机身 15')
    await expect(firstCard).toContainText('¥250')

    await page.getByTestId('sort-select').selectOption('price-asc')
    await expect(page.locator('[data-testid="equipment-card"]').first()).toContainText('测试镜头 16')
  })

  test('价格范围筛选真实过滤商品', async ({ page }) => {
    await installEquipmentMocks(page)
    await page.goto('/equipment')

    await page.getByTestId('price-min-input').fill('200')
    await page.getByTestId('price-max-input').fill('300')
    await page.getByTestId('price-apply').click()

    await expect(page.getByTestId('result-count')).toHaveText('共 6 件器材')
    await expect(page).toHaveURL(/priceMin=200/)
    await expect(page).toHaveURL(/priceMax=300/)
    await expect(page.getByRole('button', { name: /价格：¥200 – ¥300/ })).toBeVisible()
  })

  test('搜索与空状态提供清除筛选', async ({ page }) => {
    await installEquipmentMocks(page)
    await page.goto('/equipment')

    await page.getByPlaceholder('搜索器材名称').fill('机身 13')
    await page.getByTestId('search-submit').click()
    await expect(page.getByTestId('result-count')).toHaveText('共 1 件器材')
    await expect(page).toHaveURL(/keyword=/)

    await page.getByPlaceholder('搜索器材名称').fill('不存在的器材')
    await page.getByTestId('search-submit').click()
    await expect(page.getByText('暂无符合条件的器材')).toBeVisible()
    await page.getByTestId('empty-clear').click()
    await expect(page.getByTestId('result-count')).toHaveText('共 30 件器材')
    await expect(page).toHaveURL(/\/equipment$/)
  })

  test('分页翻页同步 URL 且筛选变化重置页码', async ({ page }) => {
    await installEquipmentMocks(page)
    await page.goto('/equipment')

    await page.getByTestId('pagination-next').click()
    await expect(page).toHaveURL(/page=2/)
    await expect(page.locator('[data-testid="equipment-card"]').first()).toContainText('测试机身 13')

    await page.getByRole('radio', { name: '镜头' }).check()
    await expect(page.getByTestId('result-count')).toHaveText('共 15 件器材')
    await expect(page).toHaveURL(/\/equipment\?categoryId=2$/)
  })

  test('重置筛选清空全部条件', async ({ page }) => {
    await installEquipmentMocks(page)
    await page.goto('/equipment?categoryId=1&brands=Canon&sort=price-desc&page=2')

    await expect(page.getByTestId('filter-reset')).toBeVisible()
    await page.getByTestId('filter-reset').click()
    await expect(page.getByTestId('result-count')).toHaveText('共 30 件器材')
    await expect(page).toHaveURL(/\/equipment$/)
    await expect(page.getByRole('checkbox', { name: 'Canon' })).not.toBeChecked()
  })

  test('移动端通过抽屉完成筛选且无横向溢出', async ({ page }) => {
    await installEquipmentMocks(page)
    await page.setViewportSize({ width: 390, height: 844 })
    await page.goto('/equipment')

    await expect(page.getByTestId('filter-toggle')).toBeVisible()
    await expect(page.locator('[data-testid="equipment-card"]')).toHaveCount(12)

    await page.getByTestId('filter-toggle').click()
    const drawer = page.getByTestId('filter-drawer')
    await expect(drawer).toBeVisible()
    await drawer.getByRole('checkbox', { name: 'Sony' }).check()
    await page.getByTestId('drawer-apply').click()

    await expect(page.getByTestId('result-count')).toHaveText('共 10 件器材')
    await expect(page).toHaveURL(/brands=Sony/)
    await expect(drawer).toBeHidden()
    await expectNoHorizontalOverflow(page)
  })
})
