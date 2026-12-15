/**
 * 人员详情页「作品集」数据解析（纯函数，可在 node --test 下直接单测）。
 *
 * 后端人员字段只有 name / avatar / description / dailyPrice / deposit / status，
 * 没有作品集字段；person.works 是前端预留读法（目前恒为空）。
 * 解析优先级：
 * - hero：专属作品集（按资源类型 + 姓名登记）→ 头像 → 既有人员主图兜底；已登记人员忽略 avatar，保持整组风格与人物统一。
 * - tiles：person.works（将来后端返回即生效，最多 6 张）→ 专属作品集按序补齐 → 固定静态人像素材池补齐
 *   （右网格 2 列 × 3 行），且不与 hero 的 src 重复。
 *
 * 注意：assets/images/index.js 使用 Vite 的 import.meta.glob，Node 下无法直接加载，
 * 因此素材目录（editorial / getPersonnelFallback / parseImageList / 可选的 getPersonnelPortfolioSet）
 * 通过 bindPortfolioCatalog 或第三个参数注入，本文件不 import 任何资源模块。
 */

const RESOURCE_LABELS = {
  PHOTOGRAPHER: '摄影师',
  MAKEUP_ARTIST: '化妆师'
}

const TILE_LIMIT = 6

// 只用人像类素材（homeWorks[2]/[3]/[4] 与 homePortrait，再从既有人员主图中取 4 张不同人像），
// 刻意排除 homeWorks[0]/[1] 的影棚场景、灯具静物与任何器材白底图。
// path 对应 EDITORIAL_IMAGES 的取值路径；personnel 对应 getPersonnelFallback(type, 'main', id)。
const TILE_POOLS = {
  PHOTOGRAPHER: [
    { path: ['homeWorks', 2], alt: '黄昏光线中的人像摄影作品' },
    { path: ['homeWorks', 4], alt: '深灰影调中的时尚人像摄影作品' },
    { path: ['homePortrait'], alt: '黑白人像，安静克制的摄影风格' },
    { path: ['homeWorks', 3], alt: '化妆师为模特上妆的黑白工作照' },
    { personnel: ['MAKEUP_ARTIST', 1], alt: '侧颜主题人像摄影作品' },
    { personnel: ['MAKEUP_ARTIST', 2], alt: '棚拍质感人像摄影作品' },
    { personnel: ['PHOTOGRAPHER', 2], alt: '黑白棚拍人像摄影作品' },
    { personnel: ['PHOTOGRAPHER', 1], alt: '正装人像摄影作品' }
  ],
  MAKEUP_ARTIST: [
    { path: ['homeWorks', 3], alt: '化妆师为模特上妆的黑白工作照' },
    { path: ['homeWorks', 2], alt: '黄昏光线中的人像摄影作品' },
    { path: ['homePortrait'], alt: '黑白人像，安静克制的摄影风格' },
    { path: ['homeWorks', 4], alt: '深灰影调中的时尚人像摄影作品' },
    { personnel: ['MAKEUP_ARTIST', 2], alt: '棚拍质感人像摄影作品' },
    { personnel: ['MAKEUP_ARTIST', 1], alt: '侧颜主题人像摄影作品' },
    { personnel: ['PHOTOGRAPHER', 2], alt: '黑白棚拍人像摄影作品' },
    { personnel: ['PHOTOGRAPHER', 1], alt: '正装人像摄影作品' }
  ]
}

let boundCatalog = null

export function bindPortfolioCatalog(catalog) {
  boundCatalog = catalog || null
}

export function resolvePersonnelPortfolio(person, resourceType = 'PHOTOGRAPHER', catalog) {
  const assets = catalog || boundCatalog
  if (!isValidCatalog(assets)) {
    throw new Error('resolvePersonnelPortfolio 需要注入素材目录（editorial / getPersonnelFallback / parseImageList）')
  }

  const type = RESOURCE_LABELS[resourceType] ? resourceType : 'PHOTOGRAPHER'
  const label = RESOURCE_LABELS[type]
  const source = person && typeof person === 'object' ? person : {}
  const name = String(source.name || '').trim()
  const alt = `${label} ${name}`.trim()

  const set = resolvePortfolioSet(assets, type, source)
  const hero = set ? { ...set.hero, alt } : resolveHero(assets, source, type, alt)
  const seen = new Set(hero.src ? [hero.src] : [])
  const tiles = []

  const works = parseWorks(assets.parseImageList, source.works)
  works.forEach((src, index) => {
    if (tiles.length >= TILE_LIMIT || seen.has(src)) return
    seen.add(src)
    tiles.push({ src, alt: `${name || label} 作品 ${index + 1}` })
  })

  // 专属作品集：按登记顺序补齐，alt 序号沿用其在整组中的位置（01–06），
  // 这样 works 占用前几张时，剩余专属图仍保持原编号。
  if (set) {
    const prefix = `${label} ${name}`.trim()
    set.tiles.forEach(({ tile, index }) => {
      if (tiles.length >= TILE_LIMIT || seen.has(tile.src)) return
      seen.add(tile.src)
      tiles.push({ ...tile, alt: `${prefix} 作品 ${String(index + 1).padStart(2, '0')}` })
    })
  }

  const pool = TILE_POOLS[type]
    .map(entry => resolvePoolImage(assets, entry))
    .filter(Boolean)

  pool.forEach(candidate => {
    if (tiles.length >= TILE_LIMIT || seen.has(candidate.src)) return
    seen.add(candidate.src)
    tiles.push({ ...candidate })
  })

  // 素材池还不够 6 格（例如头像/works 已占用了池里的图）时，按池顺序复用，
  // 优先复用与 hero 不同的图；只有池内全部与 hero 重复时才允许复用池首图。
  if (tiles.length < TILE_LIMIT && pool.length) {
    const distinct = pool.filter(candidate => candidate.src !== hero.src)
    const recycle = distinct.length ? distinct : pool
    for (let index = 0; tiles.length < TILE_LIMIT && index < TILE_LIMIT; index += 1) {
      tiles.push({ ...recycle[index % recycle.length] })
    }
  }

  return { hero, tiles }
}

function isValidCatalog(assets) {
  return Boolean(
    assets
    && assets.editorial
    && typeof assets.getPersonnelFallback === 'function'
    && typeof assets.parseImageList === 'function'
  )
}

// 专属作品集是可选能力：旧夹具/旧目录不提供 getPersonnelPortfolioSet 时直接返回 null，
// 行为与接入前完全一致。返回对象需 hero 有有效 src 且至少有一张有效 tile 才算命中。
function resolvePortfolioSet(assets, type, source) {
  if (typeof assets.getPersonnelPortfolioSet !== 'function') return null
  let raw = null
  try {
    raw = assets.getPersonnelPortfolioSet(type, source)
  } catch {
    return null
  }
  if (!raw || typeof raw !== 'object') return null
  const hero = normalizeMedia(raw.hero)
  if (!hero || !hero.src) return null
  const list = Array.isArray(raw.tiles) ? raw.tiles : []
  const tiles = []
  list.forEach((item, index) => {
    const tile = normalizeMedia(item)
    if (tile && tile.src) tiles.push({ tile, index })
  })
  if (!tiles.length) return null
  return { key: raw.key, hero, tiles }
}

function resolveHero(assets, source, type, alt) {
  const avatar = typeof source.avatar === 'string' ? source.avatar.trim() : ''
  if (avatar) {
    return { src: avatar, srcset: '', sizes: '', alt }
  }
  const fallback = normalizeMedia(assets.getPersonnelFallback(type, 'main', source.id))
  return { ...(fallback || { src: '', srcset: '', sizes: '' }), alt }
}

function resolvePoolImage(assets, entry) {
  let image = null
  if (entry.path) {
    image = normalizeMedia(pickEditorialImage(assets.editorial, entry.path))
  } else if (entry.personnel) {
    const [resourceType, id] = entry.personnel
    image = normalizeMedia(assets.getPersonnelFallback(resourceType, 'main', id))
  }
  return image ? { ...image, alt: entry.alt } : null
}

// 现有的 personnel 资源只产出 -480/-960/-1600 多尺寸文件，media().src 为空时会得到
// "undefined" 字符串；这里从 srcset 取最大尺寸地址补成 src，保证 tile 的 src 始终有效、可去重。
function normalizeMedia(value) {
  if (!value || typeof value !== 'object') return null
  const rawSrc = typeof value.src === 'string' ? value.src.trim() : ''
  const src = isValidSrc(rawSrc) ? rawSrc : pickSrcFromSrcset(value.srcset)
  if (!src) return null
  return { ...value, src }
}

function isValidSrc(value) {
  return Boolean(value) && !/^undefined(?:\?|$)/.test(value) && !/^null(?:\?|$)/.test(value)
}

function pickSrcFromSrcset(srcset) {
  if (typeof srcset !== 'string') return ''
  const entries = srcset.split(',').map(part => part.trim()).filter(Boolean)
  if (!entries.length) return ''
  const last = entries[entries.length - 1]
  return last.split(/\s+/)[0] || ''
}

function parseWorks(parseImageList, works) {
  if (!works) return []
  try {
    const list = parseImageList(works)
    if (!Array.isArray(list)) return []
    return list.map(item => String(item ?? '').trim()).filter(Boolean)
  } catch {
    return []
  }
}

function pickEditorialImage(editorial, [group, index]) {
  const value = editorial?.[group]
  if (value == null) return null
  if (index === undefined) return typeof value === 'object' ? value : null
  return Array.isArray(value) ? value[index] || null : null
}
