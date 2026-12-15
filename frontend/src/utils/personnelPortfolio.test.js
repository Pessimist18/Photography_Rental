import test from 'node:test'
import assert from 'node:assert/strict'
import { bindPortfolioCatalog, resolvePersonnelPortfolio } from './personnelPortfolio.js'
import { findPersonnelPortfolioSetMeta } from './personnelPortfolioSets.js'

function media(name, width = 1200, height = 1500) {
  return {
    src: `/assets/${name}.webp`,
    srcset: `/assets/${name}-480.webp 480w, /assets/${name}-960.webp 960w`,
    sizes: `(max-width: 480px) 480px, ${width}px`,
    width,
    height
  }
}

// 专属作品集夹具：与 assets/images/index.js 的 fixedMedia 输出同构（单文件、srcset/sizes 为空串）。
function portfolioMedia(name, width, height) {
  return {
    src: `/assets/portfolio/${name}.webp`,
    srcset: '',
    sizes: '',
    width,
    height
  }
}

function buildPortfolioSet(key, slug, resourceFolder = 'makeup-artist') {
  const prefix = `portfolio--${resourceFolder}--${slug}`
  return {
    key,
    hero: portfolioMedia(`${prefix}--hero`, 1200, 1500),
    tiles: Array.from({ length: 6 }, (_, index) => (
      portfolioMedia(`${prefix}--tile-${String(index + 1).padStart(2, '0')}`, 1200, 1080)
    ))
  }
}

const SU_HE_SET = buildPortfolioSet('su-he', 'su-he')
const CHEN_XI_SET = buildPortfolioSet('chen-xi', 'chen-xi')
const LIN_YI_SET = buildPortfolioSet('lin-yi', 'lin-yi', 'photographer')
const ZHOU_LAN_SET = buildPortfolioSet('zhou-lan', 'zhou-lan', 'photographer')

// 与 assets/images/index.js 同构的静态素材目录；Node 下无法加载 Vite 的 import.meta.glob，
// 这里用夹具注入，验证解析逻辑本身。
const EDITORIAL = {
  homeWorks: [
    media('home--work--01'),
    media('home--work--02'),
    media('home--work--03'),
    media('home--work--04', 1600, 2000),
    media('home--work--05')
  ],
  homePortrait: media('home--philosophy--01', 1200, 1600)
}

const PERSONNEL_MEDIAS = {
  'PHOTOGRAPHER:1': media('personnel--photographer--1--lin-yi', 1200, 1600),
  'PHOTOGRAPHER:2': media('personnel--photographer--2--zhou-lan', 1200, 1600),
  'MAKEUP_ARTIST:1': media('personnel--makeup-artist--1--su-he', 1200, 1600),
  'MAKEUP_ARTIST:2': media('personnel--makeup-artist--2--chen-xi', 1200, 1600),
  'MAKEUP_ARTIST:3': media('personnel--makeup-artist--3--1', 1200, 1600)
}

const PERSONNEL_FALLBACK = PERSONNEL_MEDIAS['PHOTOGRAPHER:1']

function parseImageList(value) {
  if (!value) return []
  const raw = String(value).trim()
  if (!raw) return []
  if (/^\[/.test(raw)) {
    try {
      return JSON.parse(raw).filter(Boolean).map(String)
    } catch {
      return []
    }
  }
  return raw.split(',').map(part => part.trim()).filter(Boolean)
}

function resolveFixture(type, kind, id) {
  return PERSONNEL_MEDIAS[`${type}:${Number(id)}`]
    || (type === 'MAKEUP_ARTIST' ? PERSONNEL_MEDIAS['MAKEUP_ARTIST:3'] : PERSONNEL_FALLBACK)
}

// 与 assets/images/index.js 中 getPersonnelPortfolioSet 同构的夹具实现（按资源类型 + 姓名登记表命中）。
const PORTFOLIO_SET_FIXTURES = {
  'su-he': SU_HE_SET,
  'chen-xi': CHEN_XI_SET,
  'lin-yi': LIN_YI_SET,
  'zhou-lan': ZHOU_LAN_SET
}

function getPersonnelPortfolioSet(resourceType, person) {
  const meta = findPersonnelPortfolioSetMeta(resourceType, person)
  if (!meta) return null
  return PORTFOLIO_SET_FIXTURES[meta.key] || null
}

const fallbackCalls = []
const catalog = {
  editorial: EDITORIAL,
  getPersonnelFallback: (resourceType, kind, id) => {
    fallbackCalls.push({ resourceType, kind, id })
    return resolveFixture(resourceType, kind, id)
  },
  parseImageList,
  getPersonnelPortfolioSet
}

bindPortfolioCatalog(catalog)

test('未登记人员：hero 使用非空 avatar 原 URL，不猜路径', () => {
  const { hero } = resolvePersonnelPortfolio(
    { id: 1, name: '陈默', avatar: ' /uploads/avatar--lin.webp ' },
    'PHOTOGRAPHER'
  )
  assert.deepEqual(hero, {
    src: '/uploads/avatar--lin.webp',
    srcset: '',
    sizes: '',
    alt: '摄影师 陈默'
  })
})

test('hero 在 avatar 为空时回退到人员主图并保留 srcset', () => {
  const empty = resolvePersonnelPortfolio({ id: 1, name: '陈默', avatar: '' }, 'PHOTOGRAPHER')
  const nullish = resolvePersonnelPortfolio({ id: 1, name: '陈默', avatar: null }, 'PHOTOGRAPHER')
  assert.equal(empty.hero.src, PERSONNEL_FALLBACK.src)
  assert.equal(empty.hero.srcset, PERSONNEL_FALLBACK.srcset)
  assert.equal(empty.hero.sizes, PERSONNEL_FALLBACK.sizes)
  assert.equal(empty.hero.alt, '摄影师 陈默')
  assert.deepEqual(nullish.hero, empty.hero)

  const makeup = resolvePersonnelPortfolio({ id: 3, name: '新成员' }, 'MAKEUP_ARTIST')
  assert.equal(makeup.hero.alt, '化妆师 新成员')
  assert.ok(fallbackCalls.some(call => (
    call.resourceType === 'MAKEUP_ARTIST' && call.kind === 'main' && call.id === 3
  )))
})

test('人员主图为 "undefined" src 时从 srcset 补齐，且不会混入 tiles', () => {
  const noSrc = {
    src: 'undefined',
    srcset: '/assets/p--480.webp 480w, /assets/p--960.webp 960w',
    sizes: '(max-width: 480px) 480px, 1200px',
    width: 1200,
    height: 1600
  }
  const customCatalog = {
    editorial: EDITORIAL,
    getPersonnelFallback: (resourceType, kind, id) => (
      resourceType === 'PHOTOGRAPHER' ? noSrc : resolveFixture(resourceType, kind, id)
    ),
    parseImageList
  }
  const { hero, tiles } = resolvePersonnelPortfolio(
    { id: 1, name: 'Lin Yi', avatar: '' },
    'PHOTOGRAPHER',
    customCatalog
  )
  assert.equal(hero.src, '/assets/p--960.webp')
  assert.equal(tiles.length, 6)
  tiles.forEach(tile => {
    assert.ok(tile.src)
    assert.notEqual(tile.src, hero.src)
  })
})

test('person.works 为 JSON 数组字符串时优先使用且最多 6 张', () => {
  const works = JSON.stringify([
    '/uploads/work-1.webp',
    '/uploads/work-2.webp',
    '/uploads/work-3.webp',
    '/uploads/work-4.webp',
    '/uploads/work-5.webp',
    '/uploads/work-6.webp',
    '/uploads/work-7.webp'
  ])
  const { tiles } = resolvePersonnelPortfolio({ id: 1, name: 'Lin Yi', works }, 'PHOTOGRAPHER')
  assert.equal(tiles.length, 6)
  assert.deepEqual(tiles.map(tile => tile.src), [
    '/uploads/work-1.webp',
    '/uploads/work-2.webp',
    '/uploads/work-3.webp',
    '/uploads/work-4.webp',
    '/uploads/work-5.webp',
    '/uploads/work-6.webp'
  ])
  assert.deepEqual(tiles.map(tile => tile.alt), [
    'Lin Yi 作品 1',
    'Lin Yi 作品 2',
    'Lin Yi 作品 3',
    'Lin Yi 作品 4',
    'Lin Yi 作品 5',
    'Lin Yi 作品 6'
  ])
})

test('person.works 为逗号分隔字符串时先用 works 再用素材池补齐', () => {
  const { tiles } = resolvePersonnelPortfolio(
    { id: 2, name: '陈默', works: '/uploads/a.webp, /uploads/b.webp' },
    'PHOTOGRAPHER'
  )
  assert.equal(tiles.length, 6)
  assert.equal(tiles[0].src, '/uploads/a.webp')
  assert.equal(tiles[1].src, '/uploads/b.webp')
  assert.equal(tiles[2].src, EDITORIAL.homeWorks[2].src)
  assert.equal(tiles[3].src, EDITORIAL.homeWorks[4].src)
  assert.equal(tiles[4].src, EDITORIAL.homePortrait.src)
  assert.equal(tiles[5].src, EDITORIAL.homeWorks[3].src)
  assert.equal(tiles[2].srcset, EDITORIAL.homeWorks[2].srcset)
  assert.equal(tiles[2].width, EDITORIAL.homeWorks[2].width)
})

test('解析结果确定、无随机：重复调用深相等', () => {
  const person = { id: 1, name: 'Lin Yi', avatar: '/uploads/avatar.webp', works: '' }
  const first = resolvePersonnelPortfolio(person, 'PHOTOGRAPHER')
  const second = resolvePersonnelPortfolio({ ...person }, 'PHOTOGRAPHER')
  assert.deepEqual(first, second)

  const third = resolvePersonnelPortfolio(null, 'UNKNOWN_TYPE')
  const fourth = resolvePersonnelPortfolio({}, 'UNKNOWN_TYPE')
  assert.deepEqual(third.tiles.map(tile => tile.src), fourth.tiles.map(tile => tile.src))
  assert.equal(third.tiles.length, 6)
})

test('2×3 网格：未登记摄影师与化妆师各自返回 6 张不同 tiles，且池顺序不同', () => {
  const photographer = resolvePersonnelPortfolio({ id: 1, name: '陈默', avatar: '/uploads/p.webp' }, 'PHOTOGRAPHER')
  const makeup = resolvePersonnelPortfolio({ id: 3, name: '新成员', avatar: '/uploads/m.webp' }, 'MAKEUP_ARTIST')

  assert.equal(photographer.tiles.length, 6)
  assert.equal(makeup.tiles.length, 6)
  assert.deepEqual(photographer.tiles.map(tile => tile.src), [
    EDITORIAL.homeWorks[2].src,
    EDITORIAL.homeWorks[4].src,
    EDITORIAL.homePortrait.src,
    EDITORIAL.homeWorks[3].src,
    PERSONNEL_MEDIAS['MAKEUP_ARTIST:1'].src,
    PERSONNEL_MEDIAS['MAKEUP_ARTIST:2'].src
  ])
  assert.deepEqual(makeup.tiles.map(tile => tile.src), [
    EDITORIAL.homeWorks[3].src,
    EDITORIAL.homeWorks[2].src,
    EDITORIAL.homePortrait.src,
    EDITORIAL.homeWorks[4].src,
    PERSONNEL_MEDIAS['MAKEUP_ARTIST:2'].src,
    PERSONNEL_MEDIAS['MAKEUP_ARTIST:1'].src
  ])
  assert.notDeepEqual(
    photographer.tiles.map(tile => tile.src),
    makeup.tiles.map(tile => tile.src)
  )
  assert.deepEqual(photographer.tiles.map(tile => tile.src), [...new Set(photographer.tiles.map(tile => tile.src))])
  assert.equal(makeup.tiles.length, new Set(makeup.tiles.map(tile => tile.src)).size)

  photographer.tiles.forEach(tile => {
    assert.ok(tile.src)
    assert.ok(tile.alt)
    assert.ok(!tile.src.includes('home--work--01'))
    assert.ok(!tile.src.includes('home--work--02'))
  })
})

test('tiles 永不包含与 hero 相同的 src（含头像占用素材池的场景）', () => {
  const poolSources = [
    EDITORIAL.homeWorks[2].src,
    EDITORIAL.homeWorks[3].src,
    EDITORIAL.homeWorks[4].src,
    EDITORIAL.homePortrait.src,
    PERSONNEL_MEDIAS['MAKEUP_ARTIST:1'].src,
    PERSONNEL_MEDIAS['MAKEUP_ARTIST:2'].src,
    PERSONNEL_MEDIAS['PHOTOGRAPHER:2'].src,
    PERSONNEL_MEDIAS['PHOTOGRAPHER:1'].src
  ]
  poolSources.forEach(avatar => {
    const { hero, tiles } = resolvePersonnelPortfolio({ id: 1, name: '陈默', avatar }, 'PHOTOGRAPHER')
    assert.equal(hero.src, avatar)
    assert.equal(tiles.length, 6)
    tiles.forEach(tile => assert.notEqual(tile.src, hero.src))
  })

  const withWorks = resolvePersonnelPortfolio(
    { id: 1, name: '陈默', avatar: '/uploads/avatar.webp', works: JSON.stringify(['/uploads/avatar.webp', '/uploads/w2.webp']) },
    'PHOTOGRAPHER'
  )
  assert.equal(withWorks.tiles.length, 6)
  assert.ok(withWorks.tiles.every(tile => tile.src !== withWorks.hero.src))
  assert.equal(withWorks.tiles[0].src, '/uploads/w2.webp')
})

test('未知 id（如 99）仍返回 6 张有效 tiles', () => {
  const { hero, tiles } = resolvePersonnelPortfolio({ id: 99, name: '新成员', avatar: '' }, 'MAKEUP_ARTIST')
  assert.ok(hero.src)
  assert.equal(tiles.length, 6)
  tiles.forEach(tile => {
    assert.equal(typeof tile.src, 'string')
    assert.ok(tile.src.length > 0)
    assert.ok(tile.alt.length > 0)
  })
})

test('「苏禾」命中第一套专属作品集：hero 与 6 张 tiles 全部来自 SU_HE_SET', () => {
  const { hero, tiles } = resolvePersonnelPortfolio({ id: 1, name: '苏禾', avatar: '' }, 'MAKEUP_ARTIST')
  assert.equal(hero.src, SU_HE_SET.hero.src)
  assert.equal(hero.alt, '化妆师 苏禾')
  assert.equal(hero.width, 1200)
  assert.equal(hero.height, 1500)
  assert.equal(hero.srcset, '')
  assert.equal(hero.sizes, '')
  assert.equal(tiles.length, 6)
  assert.deepEqual(tiles.map(tile => tile.src), SU_HE_SET.tiles.map(tile => tile.src))
  assert.deepEqual(tiles.map(tile => tile.alt), [
    '化妆师 苏禾 作品 01',
    '化妆师 苏禾 作品 02',
    '化妆师 苏禾 作品 03',
    '化妆师 苏禾 作品 04',
    '化妆师 苏禾 作品 05',
    '化妆师 苏禾 作品 06'
  ])
  tiles.forEach((tile, index) => {
    assert.equal(tile.width, 1200)
    assert.equal(tile.height, 1080)
    assert.equal(tile.srcset, '')
    assert.equal(tile.sizes, '')
    assert.notEqual(tile.src, hero.src)
    assert.equal(tile.src, SU_HE_SET.tiles[index].src)
  })
  const forbidden = [
    ...EDITORIAL.homeWorks.map(item => item.src),
    EDITORIAL.homePortrait.src,
    ...Object.values(PERSONNEL_MEDIAS).map(item => item.src)
  ]
  const used = [hero.src, ...tiles.map(tile => tile.src)]
  used.forEach(src => assert.ok(!forbidden.includes(src), `不应混入通用素材 ${src}`))
})

test('「陈汐」命中第二套专属作品集，且与苏禾的图完全不重叠', () => {
  const chen = resolvePersonnelPortfolio({ id: 2, name: '陈汐', avatar: '' }, 'MAKEUP_ARTIST')
  assert.equal(chen.hero.src, CHEN_XI_SET.hero.src)
  assert.equal(chen.hero.alt, '化妆师 陈汐')
  assert.equal(chen.tiles.length, 6)
  assert.deepEqual(chen.tiles.map(tile => tile.src), CHEN_XI_SET.tiles.map(tile => tile.src))
  assert.deepEqual(chen.tiles.map(tile => tile.alt), [
    '化妆师 陈汐 作品 01',
    '化妆师 陈汐 作品 02',
    '化妆师 陈汐 作品 03',
    '化妆师 陈汐 作品 04',
    '化妆师 陈汐 作品 05',
    '化妆师 陈汐 作品 06'
  ])

  const su = resolvePersonnelPortfolio({ id: 1, name: '苏禾', avatar: '' }, 'MAKEUP_ARTIST')
  const suSources = new Set([su.hero.src, ...su.tiles.map(tile => tile.src)])
  const chenSources = [chen.hero.src, ...chen.tiles.map(tile => tile.src)]
  chenSources.forEach(src => assert.ok(!suSources.has(src), `两套不应重叠：${src}`))
})

test('英文名、空白与大小写归一命中；未登记姓名不命中', () => {
  assert.equal(findPersonnelPortfolioSetMeta('MAKEUP_ARTIST', { name: 'Su He' })?.key, 'su-he')
  assert.equal(findPersonnelPortfolioSetMeta('MAKEUP_ARTIST', { name: ' su  he ' })?.key, 'su-he')
  assert.equal(findPersonnelPortfolioSetMeta('MAKEUP_ARTIST', { name: 'Chen Xi' })?.key, 'chen-xi')
  assert.equal(findPersonnelPortfolioSetMeta('MAKEUP_ARTIST', { name: '新成员' }), null)
  assert.equal(findPersonnelPortfolioSetMeta('MAKEUP_ARTIST', { name: '' }), null)
  assert.equal(findPersonnelPortfolioSetMeta('MAKEUP_ARTIST', null), null)

  const english = resolvePersonnelPortfolio({ id: 1, name: 'Su He', avatar: '' }, 'MAKEUP_ARTIST')
  assert.equal(english.hero.src, SU_HE_SET.hero.src)
  assert.equal(english.hero.alt, '化妆师 Su He')
  assert.equal(english.tiles[0].alt, '化妆师 Su He 作品 01')
  assert.deepEqual(english.tiles.map(tile => tile.src), SU_HE_SET.tiles.map(tile => tile.src))

  const spaced = resolvePersonnelPortfolio({ id: 99, name: ' su  he ', avatar: '' }, 'MAKEUP_ARTIST')
  assert.equal(spaced.hero.src, SU_HE_SET.hero.src)
  assert.deepEqual(spaced.tiles.map(tile => tile.src), SU_HE_SET.tiles.map(tile => tile.src))

  const chen = resolvePersonnelPortfolio({ id: 2, name: 'Chen Xi', avatar: '' }, 'MAKEUP_ARTIST')
  assert.equal(chen.hero.src, CHEN_XI_SET.hero.src)

  const stranger = resolvePersonnelPortfolio({ id: 3, name: '新成员', avatar: '' }, 'MAKEUP_ARTIST')
  assert.equal(stranger.hero.src, PERSONNEL_MEDIAS['MAKEUP_ARTIST:3'].src)
  assert.deepEqual(stranger.tiles.map(tile => tile.src), [
    EDITORIAL.homeWorks[3].src,
    EDITORIAL.homeWorks[2].src,
    EDITORIAL.homePortrait.src,
    EDITORIAL.homeWorks[4].src,
    PERSONNEL_MEDIAS['MAKEUP_ARTIST:2'].src,
    PERSONNEL_MEDIAS['MAKEUP_ARTIST:1'].src
  ])

  const nameless = resolvePersonnelPortfolio({ id: 1, name: '', avatar: '' }, 'MAKEUP_ARTIST')
  assert.notEqual(nameless.hero.src, SU_HE_SET.hero.src)
  assert.equal(nameless.tiles.length, 6)

  const nullPerson = resolvePersonnelPortfolio(null, 'MAKEUP_ARTIST')
  assert.notEqual(nullPerson.hero.src, SU_HE_SET.hero.src)
  assert.equal(nullPerson.tiles.length, 6)
})

test('已登记化妆师即使 avatar 非空也忽略头像，整组不串脸', () => {
  const { hero, tiles } = resolvePersonnelPortfolio(
    { id: 1, name: '苏禾', avatar: '/uploads/avatar-old.webp' },
    'MAKEUP_ARTIST'
  )
  assert.equal(hero.src, SU_HE_SET.hero.src)
  assert.equal(hero.alt, '化妆师 苏禾')
  assert.equal(tiles.length, 6)
  assert.deepEqual(tiles.map(tile => tile.src), SU_HE_SET.tiles.map(tile => tile.src))
  tiles.forEach(tile => assert.notEqual(tile.src, hero.src))
  tiles.forEach(tile => assert.notEqual(tile.src, '/uploads/avatar-old.webp'))
})

test('works 与专属作品集并用：works 在前，专属按序补齐，works 满 6 张不再混入', () => {
  const mixed = resolvePersonnelPortfolio(
    { id: 1, name: '苏禾', works: '/uploads/a.webp, /uploads/b.webp' },
    'MAKEUP_ARTIST'
  )
  assert.equal(mixed.hero.src, SU_HE_SET.hero.src)
  assert.equal(mixed.tiles.length, 6)
  assert.deepEqual(mixed.tiles.map(tile => tile.src), [
    '/uploads/a.webp',
    '/uploads/b.webp',
    ...SU_HE_SET.tiles.slice(0, 4).map(tile => tile.src)
  ])
  assert.equal(mixed.tiles[0].alt, '苏禾 作品 1')
  assert.equal(mixed.tiles[1].alt, '苏禾 作品 2')
  assert.deepEqual(mixed.tiles.slice(2).map(tile => tile.alt), [
    '化妆师 苏禾 作品 01',
    '化妆师 苏禾 作品 02',
    '化妆师 苏禾 作品 03',
    '化妆师 苏禾 作品 04'
  ])

  const full = resolvePersonnelPortfolio(
    {
      id: 1,
      name: '苏禾',
      works: JSON.stringify([
        '/uploads/w1.webp',
        '/uploads/w2.webp',
        '/uploads/w3.webp',
        '/uploads/w4.webp',
        '/uploads/w5.webp',
        '/uploads/w6.webp',
        '/uploads/w7.webp'
      ])
    },
    'MAKEUP_ARTIST'
  )
  assert.equal(full.tiles.length, 6)
  assert.deepEqual(full.tiles.map(tile => tile.src), [
    '/uploads/w1.webp',
    '/uploads/w2.webp',
    '/uploads/w3.webp',
    '/uploads/w4.webp',
    '/uploads/w5.webp',
    '/uploads/w6.webp'
  ])
  assert.ok(full.tiles.every(tile => !tile.src.startsWith('/assets/portfolio/')))
})

test('「林一」命中摄影师专属作品集：hero 与 6 张 tiles 全部来自 LIN_YI_SET', () => {
  const { hero, tiles } = resolvePersonnelPortfolio({ id: 1, name: '林一', avatar: '' }, 'PHOTOGRAPHER')
  assert.equal(hero.src, LIN_YI_SET.hero.src)
  assert.equal(hero.alt, '摄影师 林一')
  assert.equal(hero.srcset, '')
  assert.equal(hero.sizes, '')
  assert.equal(hero.width, 1200)
  assert.equal(hero.height, 1500)
  assert.equal(tiles.length, 6)
  assert.deepEqual(tiles.map(tile => tile.src), LIN_YI_SET.tiles.map(tile => tile.src))
  assert.deepEqual(tiles.map(tile => tile.alt), [
    '摄影师 林一 作品 01',
    '摄影师 林一 作品 02',
    '摄影师 林一 作品 03',
    '摄影师 林一 作品 04',
    '摄影师 林一 作品 05',
    '摄影师 林一 作品 06'
  ])
  tiles.forEach((tile, index) => {
    assert.equal(tile.width, 1200)
    assert.equal(tile.height, 1080)
    assert.equal(tile.srcset, '')
    assert.equal(tile.sizes, '')
    assert.equal(tile.src, LIN_YI_SET.tiles[index].src)
    assert.notEqual(tile.src, hero.src)
  })
  const forbidden = [
    ...EDITORIAL.homeWorks.map(item => item.src),
    EDITORIAL.homePortrait.src,
    ...Object.values(PERSONNEL_MEDIAS).map(item => item.src)
  ]
  const used = [hero.src, ...tiles.map(tile => tile.src)]
  used.forEach(src => assert.ok(!forbidden.includes(src), `不应混入通用素材 ${src}`))
})

test('「周岚」命中第二套摄影师作品集，四套互不重叠', () => {
  const zhou = resolvePersonnelPortfolio({ id: 2, name: '周岚', avatar: '' }, 'PHOTOGRAPHER')
  assert.equal(zhou.hero.src, ZHOU_LAN_SET.hero.src)
  assert.equal(zhou.hero.alt, '摄影师 周岚')
  assert.equal(zhou.tiles.length, 6)
  assert.deepEqual(zhou.tiles.map(tile => tile.src), ZHOU_LAN_SET.tiles.map(tile => tile.src))
  assert.deepEqual(zhou.tiles.map(tile => tile.alt), [
    '摄影师 周岚 作品 01',
    '摄影师 周岚 作品 02',
    '摄影师 周岚 作品 03',
    '摄影师 周岚 作品 04',
    '摄影师 周岚 作品 05',
    '摄影师 周岚 作品 06'
  ])

  const lin = resolvePersonnelPortfolio({ id: 1, name: '林一', avatar: '' }, 'PHOTOGRAPHER')
  const su = resolvePersonnelPortfolio({ id: 1, name: '苏禾', avatar: '' }, 'MAKEUP_ARTIST')
  const chen = resolvePersonnelPortfolio({ id: 2, name: '陈汐', avatar: '' }, 'MAKEUP_ARTIST')
  const others = new Set(
    [lin, su, chen].flatMap(item => [item.hero.src, ...item.tiles.map(tile => tile.src)])
  )
  const zhouSources = [zhou.hero.src, ...zhou.tiles.map(tile => tile.src)]
  zhouSources.forEach(src => assert.ok(!others.has(src), `四套不应重叠：${src}`))
  const all = [lin, zhou, su, chen].flatMap(item => [item.hero.src, ...item.tiles.map(tile => tile.src)])
  assert.equal(new Set(all).size, 28)
})

test('摄影师英文名、空白与大小写归一命中；已登记摄影师同样忽略 avatar', () => {
  const english = resolvePersonnelPortfolio({ id: 1, name: 'Lin Yi', avatar: '' }, 'PHOTOGRAPHER')
  assert.equal(english.hero.src, LIN_YI_SET.hero.src)
  assert.equal(english.hero.alt, '摄影师 Lin Yi')
  assert.equal(english.tiles[0].alt, '摄影师 Lin Yi 作品 01')
  assert.deepEqual(english.tiles.map(tile => tile.src), LIN_YI_SET.tiles.map(tile => tile.src))

  const spaced = resolvePersonnelPortfolio({ id: 99, name: ' zhou  lan ', avatar: '' }, 'PHOTOGRAPHER')
  assert.equal(spaced.hero.src, ZHOU_LAN_SET.hero.src)
  assert.deepEqual(spaced.tiles.map(tile => tile.src), ZHOU_LAN_SET.tiles.map(tile => tile.src))

  const withAvatar = resolvePersonnelPortfolio(
    { id: 1, name: '林一', avatar: '/uploads/avatar-old.webp' },
    'PHOTOGRAPHER'
  )
  assert.equal(withAvatar.hero.src, LIN_YI_SET.hero.src)
  assert.equal(withAvatar.hero.alt, '摄影师 林一')
  assert.equal(withAvatar.tiles.length, 6)
  assert.deepEqual(withAvatar.tiles.map(tile => tile.src), LIN_YI_SET.tiles.map(tile => tile.src))
  withAvatar.tiles.forEach(tile => {
    assert.notEqual(tile.src, withAvatar.hero.src)
    assert.notEqual(tile.src, '/uploads/avatar-old.webp')
  })
})

test('resourceType 隔离与未登记回退：同名跨类型不命中专属作品集', () => {
  // 摄影师名叫「苏禾」仍走摄影师通用池
  const sameNamePhotographer = resolvePersonnelPortfolio({ id: 1, name: '苏禾', avatar: '' }, 'PHOTOGRAPHER')
  assert.equal(sameNamePhotographer.hero.src, PERSONNEL_FALLBACK.src)
  assert.deepEqual(sameNamePhotographer.tiles.map(tile => tile.src), [
    EDITORIAL.homeWorks[2].src,
    EDITORIAL.homeWorks[4].src,
    EDITORIAL.homePortrait.src,
    EDITORIAL.homeWorks[3].src,
    PERSONNEL_MEDIAS['MAKEUP_ARTIST:1'].src,
    PERSONNEL_MEDIAS['MAKEUP_ARTIST:2'].src
  ])
  assert.ok(sameNamePhotographer.tiles.every(tile => !tile.src.startsWith('/assets/portfolio/')))

  // 化妆师名叫「林一」也不命中摄影师作品集，仍走化妆师通用池
  const sameNameMakeup = resolvePersonnelPortfolio({ id: 3, name: '林一', avatar: '' }, 'MAKEUP_ARTIST')
  assert.equal(sameNameMakeup.hero.src, PERSONNEL_MEDIAS['MAKEUP_ARTIST:3'].src)
  assert.deepEqual(sameNameMakeup.tiles.map(tile => tile.src), [
    EDITORIAL.homeWorks[3].src,
    EDITORIAL.homeWorks[2].src,
    EDITORIAL.homePortrait.src,
    EDITORIAL.homeWorks[4].src,
    PERSONNEL_MEDIAS['MAKEUP_ARTIST:2'].src,
    PERSONNEL_MEDIAS['MAKEUP_ARTIST:1'].src
  ])
  assert.ok(sameNameMakeup.tiles.every(tile => !tile.src.startsWith('/assets/portfolio/')))

  // 未登记摄影师继续走通用池
  const stranger = resolvePersonnelPortfolio({ id: 1, name: '陈默', avatar: '' }, 'PHOTOGRAPHER')
  assert.equal(stranger.hero.src, PERSONNEL_FALLBACK.src)
  assert.equal(stranger.tiles.length, 6)
  assert.ok(stranger.tiles.every(tile => !tile.src.startsWith('/assets/portfolio/')))
})

test('旧目录向后兼容：不提供 getPersonnelPortfolioSet 时「苏禾」仍走通用池', () => {
  const legacyCatalog = {
    editorial: EDITORIAL,
    getPersonnelFallback: resolveFixture,
    parseImageList
  }
  const { hero, tiles } = resolvePersonnelPortfolio(
    { id: 1, name: '苏禾', avatar: '' },
    'MAKEUP_ARTIST',
    legacyCatalog
  )
  assert.equal(hero.src, PERSONNEL_MEDIAS['MAKEUP_ARTIST:1'].src)
  assert.equal(hero.alt, '化妆师 苏禾')
  assert.deepEqual(tiles.map(tile => tile.src), [
    EDITORIAL.homeWorks[3].src,
    EDITORIAL.homeWorks[2].src,
    EDITORIAL.homePortrait.src,
    EDITORIAL.homeWorks[4].src,
    PERSONNEL_MEDIAS['MAKEUP_ARTIST:2'].src,
    PERSONNEL_MEDIAS['PHOTOGRAPHER:2'].src
  ])
})
