import test from 'node:test'
import assert from 'node:assert/strict'
import { readdirSync, readFileSync, statSync } from 'node:fs'
import { PORTFOLIO_SETS, findPersonnelPortfolioSetMeta } from './personnelPortfolioSets.js'

const PORTFOLIO_DIR = new URL('../assets/images/portfolio/', import.meta.url)

function expectedFiles() {
  return PORTFOLIO_SETS.flatMap(set => [set.hero, ...set.tiles].map(item => `${item.file}.webp`))
}

test('登记表结构：4 套各 1 hero + 6 tiles，资源类型与命名前缀一致，文件名互不重复', () => {
  assert.equal(PORTFOLIO_SETS.length, 4)
  const byKey = Object.fromEntries(PORTFOLIO_SETS.map(set => [set.key, set]))
  assert.equal(byKey['su-he'].resourceType, 'MAKEUP_ARTIST')
  assert.equal(byKey['chen-xi'].resourceType, 'MAKEUP_ARTIST')
  assert.equal(byKey['lin-yi'].resourceType, 'PHOTOGRAPHER')
  assert.equal(byKey['zhou-lan'].resourceType, 'PHOTOGRAPHER')

  const prefixByType = { MAKEUP_ARTIST: 'portfolio--makeup-artist--', PHOTOGRAPHER: 'portfolio--photographer--' }
  const all = []
  PORTFOLIO_SETS.forEach(set => {
    assert.ok(set.key)
    assert.ok(set.names.length >= 1)
    assert.equal(set.hero.width, 1200)
    assert.equal(set.hero.height, 1500)
    assert.equal(set.hero.file, `${prefixByType[set.resourceType]}${set.key}--hero`)
    assert.equal(set.tiles.length, 6)
    set.tiles.forEach((tile, index) => {
      assert.equal(tile.width, 1200)
      assert.equal(tile.height, 1080)
      assert.equal(tile.file, `${prefixByType[set.resourceType]}${set.key}--tile-${String(index + 1).padStart(2, '0')}`)
    })
    const files = [set.hero, ...set.tiles].map(item => item.file)
    assert.equal(new Set(files).size, 7)
    all.push(...files)
  })
  assert.equal(all.length, 28)
  assert.equal(new Set(all).size, 28)
})

test('素材文件：28 个 .webp 全部存在、非空、单文件 ≤ 120 KB、合计 ≤ 2 MB、WebP 魔数正确', () => {
  let total = 0
  expectedFiles().forEach(name => {
    assert.ok(name.endsWith('.webp'))
    const file = new URL(name, PORTFOLIO_DIR)
    const info = statSync(file)
    assert.ok(info.isFile(), `${name} 应为文件`)
    assert.ok(info.size > 0, `${name} 不应为空`)
    assert.ok(info.size <= 120 * 1024, `${name} 超过 120 KB`)
    total += info.size
    const header = readFileSync(file).subarray(0, 12)
    assert.equal(header.subarray(0, 4).toString('ascii'), 'RIFF', `${name} 缺少 RIFF 头`)
    assert.equal(header.subarray(8, 12).toString('ascii'), 'WEBP', `${name} 缺少 WEBP 标识`)
  })
  assert.ok(total <= 2 * 1024 * 1024, `合计 ${total} 超过 2 MB`)
})

test('素材目录不允许出现未登记的 .webp', () => {
  const actual = readdirSync(PORTFOLIO_DIR).filter(name => name.endsWith('.webp')).sort()
  assert.deepEqual(actual, [...expectedFiles()].sort())
})

test('findPersonnelPortfolioSetMeta：按规范化姓名匹配，受 resourceType 隔离', () => {
  const suHe = findPersonnelPortfolioSetMeta('MAKEUP_ARTIST', { id: 1, name: '苏禾' })
  assert.equal(suHe?.key, 'su-he')
  assert.equal(findPersonnelPortfolioSetMeta('MAKEUP_ARTIST', { id: 3, name: 'Su He' })?.key, 'su-he')
  assert.equal(findPersonnelPortfolioSetMeta('MAKEUP_ARTIST', { id: 99, name: ' su  he ' })?.key, 'su-he')
  assert.equal(findPersonnelPortfolioSetMeta('MAKEUP_ARTIST', { id: 2, name: '陈汐' })?.key, 'chen-xi')
  assert.equal(findPersonnelPortfolioSetMeta('MAKEUP_ARTIST', { id: 2, name: 'Chen Xi' })?.key, 'chen-xi')
  assert.equal(findPersonnelPortfolioSetMeta('MAKEUP_ARTIST', { id: 2, name: 'chen  xi' })?.key, 'chen-xi')

  // 摄影师专属作品集：林一 / 周岚
  assert.equal(findPersonnelPortfolioSetMeta('PHOTOGRAPHER', { id: 1, name: '林一' })?.key, 'lin-yi')
  assert.equal(findPersonnelPortfolioSetMeta('PHOTOGRAPHER', { id: 3, name: 'Lin Yi' })?.key, 'lin-yi')
  assert.equal(findPersonnelPortfolioSetMeta('PHOTOGRAPHER', { id: 99, name: ' lin  yi ' })?.key, 'lin-yi')
  assert.equal(findPersonnelPortfolioSetMeta('PHOTOGRAPHER', { id: 2, name: '周岚' })?.key, 'zhou-lan')
  assert.equal(findPersonnelPortfolioSetMeta('PHOTOGRAPHER', { id: 2, name: 'Zhou Lan' })?.key, 'zhou-lan')
  assert.equal(findPersonnelPortfolioSetMeta('PHOTOGRAPHER', { id: 2, name: 'zhou  lan' })?.key, 'zhou-lan')

  // 跨资源类型不命中：化妆师即使叫「林一」也不命中摄影师作品集，摄影师叫「苏禾」也不命中化妆师作品集
  assert.equal(findPersonnelPortfolioSetMeta('MAKEUP_ARTIST', { id: 1, name: '林一' }), null)
  assert.equal(findPersonnelPortfolioSetMeta('MAKEUP_ARTIST', { id: 1, name: 'Lin Yi' }), null)
  assert.equal(findPersonnelPortfolioSetMeta('MAKEUP_ARTIST', { id: 1, name: '周岚' }), null)
  assert.equal(findPersonnelPortfolioSetMeta('PHOTOGRAPHER', { id: 1, name: '苏禾' }), null)
  assert.equal(findPersonnelPortfolioSetMeta('PHOTOGRAPHER', { id: 1, name: 'Su He' }), null)
  assert.equal(findPersonnelPortfolioSetMeta('PHOTOGRAPHER', { id: 1, name: '陈汐' }), null)

  // 未登记 / 空名 / 非对象
  assert.equal(findPersonnelPortfolioSetMeta('MAKEUP_ARTIST', { id: 1, name: '新成员' }), null)
  assert.equal(findPersonnelPortfolioSetMeta('MAKEUP_ARTIST', { id: 3, name: '1' }), null)
  assert.equal(findPersonnelPortfolioSetMeta('PHOTOGRAPHER', { id: 1, name: '新摄影师' }), null)
  assert.equal(findPersonnelPortfolioSetMeta('PHOTOGRAPHER', { id: 1, name: '' }), null)
  assert.equal(findPersonnelPortfolioSetMeta('MAKEUP_ARTIST', { id: 1, name: '   ' }), null)
  assert.equal(findPersonnelPortfolioSetMeta('MAKEUP_ARTIST', null), null)
  assert.equal(findPersonnelPortfolioSetMeta('PHOTOGRAPHER', undefined), null)
})
