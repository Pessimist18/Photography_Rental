import { findPersonnelPortfolioSetMeta } from '@/utils/personnelPortfolioSets'

const modules = import.meta.glob(
  './{home,misc}/*.webp',
  { eager: true, import: 'default', query: '?url' }
)

Object.assign(
  modules,
  import.meta.glob(
    './personnel/personnel--{photographer,makeup-artist}--*.webp',
    { eager: true, import: 'default', query: '?url' }
  )
)

Object.assign(
  modules,
  import.meta.glob('./portfolio/*.webp', { eager: true, import: 'default', query: '?url' })
)

const IMAGE_VERSION = '20261210-220000'
const EQUIPMENT_IMAGE_VERSION = '20261211-white'

function media(folder, name, width, height, sizes = [480, 960, 1600], version = '') {
  const path = size => modules[`./${folder}/${size ? `${name}-${size}.webp` : `${name}.webp`}`]
  const cacheKey = version ? `?v=${version}` : ''
  const sources = sizes
    .filter(size => path(size))
    .map(size => `${path(size)}${cacheKey} ${size}w`)

  return {
    src: `${path()}${cacheKey}`,
    srcset: sources.join(', '),
    sizes: `(max-width: 480px) ${Math.min(480, width)}px, (max-width: 960px) 960px, ${width}px`,
    width,
    height
  }
}

// 专属作品集的素材只有单文件（无 -480/-960/-1600 多尺寸），不能复用按尺寸拼路径的 media()。
function fixedMedia(folder, name, width, height) {
  const url = modules[`./${folder}/${name}.webp`]
  if (typeof url !== 'string' || !url) return null
  return { src: url, srcset: '', sizes: '', width, height }
}

// 已登记的摄影师/化妆师返回整组专属作品集；未登记、或登记的文件有任何一张缺失，都返回 null 让上层回退通用池。
export function getPersonnelPortfolioSet(resourceType, person) {
  const meta = findPersonnelPortfolioSetMeta(resourceType, person)
  if (!meta) return null
  const hero = fixedMedia('portfolio', meta.hero.file, meta.hero.width, meta.hero.height)
  const tiles = meta.tiles.map(tile => fixedMedia('portfolio', tile.file, tile.width, tile.height))
  if (!hero || tiles.length !== 6 || tiles.some(tile => !tile)) return null
  return { key: meta.key, hero, tiles }
}

function uploadedEquipmentMedia(equipmentId, slug, portrait = false) {
  const width = 1600
  const height = portrait ? 2000 : 1600
  const suffix = portrait ? '-portrait' : ''
  const cacheKey = `?v=${EQUIPMENT_IMAGE_VERSION}`
  return {
    src: `/uploads/white/equipment--${equipmentId}--${slug}${suffix}-1600.webp${cacheKey}`,
    srcset: [480, 960, 1600]
      .map(size => `/uploads/white/equipment--${equipmentId}--${slug}${suffix}-${size}.webp${cacheKey} ${size}w`)
      .join(', '),
    sizes: `(max-width: 480px) 480px, (max-width: 960px) 960px, ${width}px`,
    width,
    height
  }
}

const EQUIPMENT_CURRENT = {
  1: {
    slug: 'sony-a7m4',
    square: uploadedEquipmentMedia(1, 'sony-a7m4'),
    portrait: uploadedEquipmentMedia(1, 'sony-a7m4', true)
  },
  2: {
    slug: 'canon-r6-mark-ii',
    square: uploadedEquipmentMedia(2, 'canon-r6-mark-ii'),
    portrait: uploadedEquipmentMedia(2, 'canon-r6-mark-ii', true)
  },
  3: {
    slug: 'sony-fe-24-70mm-f2-8-gm-ii',
    square: uploadedEquipmentMedia(3, 'sony-fe-24-70mm-f2-8-gm-ii'),
    portrait: uploadedEquipmentMedia(3, 'sony-fe-24-70mm-f2-8-gm-ii', true)
  },
  4: {
    slug: 'canon-rf-50mm-f1-2l',
    square: uploadedEquipmentMedia(4, 'canon-rf-50mm-f1-2l'),
    portrait: uploadedEquipmentMedia(4, 'canon-rf-50mm-f1-2l', true)
  },
  5: {
    slug: 'godox-v1',
    square: uploadedEquipmentMedia(5, 'godox-v1'),
    portrait: uploadedEquipmentMedia(5, 'godox-v1', true)
  },
  6: {
    slug: 'manfrotto-190xpro4',
    square: uploadedEquipmentMedia(6, 'manfrotto-190xpro4'),
    portrait: uploadedEquipmentMedia(6, 'manfrotto-190xpro4', true)
  },
  7: {
    slug: 'dji-mavic-3',
    square: uploadedEquipmentMedia(7, 'dji-mavic-3'),
    portrait: uploadedEquipmentMedia(7, 'dji-mavic-3', true)
  },
  8: {
    slug: 'sandisk-extreme-plus-128gb',
    square: uploadedEquipmentMedia(8, 'sandisk-extreme-plus-128gb'),
    portrait: uploadedEquipmentMedia(8, 'sandisk-extreme-plus-128gb', true)
  }
}

export const EDITORIAL_IMAGES = {
  homeHero: media('home', 'home--hero--01', 2400, 1350, [480, 960, 1600], IMAGE_VERSION),
  homeWorks: [
    media('home', 'home--work--01', 1200, 1500, [480, 960]),
    media('home', 'home--work--02', 1200, 1500, [480, 960]),
    media('home', 'home--work--03', 1200, 1500, [480, 960]),
    media('home', 'home--work--04', 1600, 2000, [480, 960, 1600], IMAGE_VERSION),
    media('home', 'home--work--05', 1200, 1500, [480, 960])
  ],
  homePortrait: media('home', 'home--philosophy--01', 1200, 1600, [480, 960]),
  homeServices: {
    equipment: media('home', 'home--service--equipment', 1200, 1500, [480, 960]),
    photographer: media('home', 'home--service--photographer', 1200, 1500, [480, 960]),
    makeup: media('home', 'home--service--makeup', 1600, 2000, [480, 960, 1600], IMAGE_VERSION)
  },
  equipmentCurrent: EQUIPMENT_CURRENT,
  ordersEmpty: media('misc', 'misc--orders-empty--01', 1200, 900, [480, 960]),
  loginSide: media('misc', 'misc--login-side--01', 1200, 1600, [480, 960])
}

export function getEquipmentFallback(resource = {}, ratio = '1 / 1') {
  const current = EQUIPMENT_CURRENT[Number(resource.id)]
  if (current) return pickAspectRatio(current, ratio)

  const text = `${resource.categoryName || ''} ${resource.name || ''}`.toLowerCase()
  if (/lens|镜头/.test(text)) return pickAspectRatio(EQUIPMENT_CURRENT[3], ratio)
  if (/light|lamp|flash|灯|闪光/.test(text)) return pickAspectRatio(EQUIPMENT_CURRENT[5], ratio)
  if (/tripod|三脚架/.test(text)) return pickAspectRatio(EQUIPMENT_CURRENT[6], ratio)
  if (/drone|无人机/.test(text)) return pickAspectRatio(EQUIPMENT_CURRENT[7], ratio)
  if (/sd|memory|卡|存储|配件/.test(text)) return pickAspectRatio(EQUIPMENT_CURRENT[8], ratio)
  if (/studio|背景|布景|影棚/.test(text)) return pickAspectRatio(EQUIPMENT_CURRENT[1], ratio)
  return pickAspectRatio(EQUIPMENT_CURRENT[1], ratio)
}

function pickAspectRatio(current, ratio) {
  const [width = 4, height = 3] = String(ratio).split('/').map(part => Number(part.trim()))
  return height > width ? current.portrait : current.square
}

export function parseImageList(value) {
  if (!value) return []
  const rawValue = String(value).trim()
  if (!rawValue) return []
  if (/^\[/.test(rawValue)) {
    try {
      return JSON.parse(rawValue).filter(Boolean).map(String)
    } catch {
      return []
    }
  }
  return rawValue.split(',').map(part => part.trim()).filter(Boolean)
}

export function getPersonnelFallback(resourceType, kind = 'main', id = null) {
  return resolvePersonnelFallback(resourceType, kind, id)
}

const PERSONNEL_FALLBACKS = {
  PHOTOGRAPHER: {
    1: {
      main: media('personnel', 'personnel--photographer--1--lin-yi', 1200, 1600),
      avatar: media('personnel', 'personnel--photographer--1--lin-yi-avatar', 960, 960)
    },
    2: {
      main: media('personnel', 'personnel--photographer--2--zhou-lan', 1200, 1600),
      avatar: media('personnel', 'personnel--photographer--2--zhou-lan-avatar', 960, 960)
    }
  },
  MAKEUP_ARTIST: {
    3: {
      main: media('personnel', 'personnel--makeup-artist--3--1', 1200, 1600),
      avatar: media('personnel', 'personnel--makeup-artist--3--1-avatar', 960, 960)
    },
    1: {
      main: media('personnel', 'personnel--makeup-artist--1--su-he', 1200, 1600),
      avatar: media('personnel', 'personnel--makeup-artist--1--su-he-avatar', 960, 960)
    },
    2: {
      main: media('personnel', 'personnel--makeup-artist--2--chen-xi', 1200, 1600),
      avatar: media('personnel', 'personnel--makeup-artist--2--chen-xi-avatar', 960, 960)
    }
  }
}

function resolvePersonnelFallback(resourceType, kind, id = null) {
  const specific = PERSONNEL_FALLBACKS[resourceType]?.[Number(id)]
  const first = Object.values(PERSONNEL_FALLBACKS[resourceType] || {})[0]

  if (specific && kind === 'main') return specific.main
  if (specific && kind === 'avatar') return specific.avatar
  if (specific) return specific.main
  if (kind === 'avatar') return first?.avatar || first?.main
  return first?.main
}
