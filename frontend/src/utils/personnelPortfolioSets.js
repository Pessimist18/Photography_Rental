// 专属作品集登记表：一条记录 = 一套「1 hero + 6 tiles」的整组作品，按资源类型挂到登记了姓名的摄影师/化妆师身上。
// 按姓名（中/英文别名，规范化后全等）匹配，不按 id：各环境 id 不一致（V100 为 1/2、旧种子/E2E 为 3，
// 本地库还有 id=3 名为 "1" 的历史记录），按 id 绑定会漏配或错配。
export const PORTFOLIO_SETS = [
  {
    key: 'su-he',
    resourceType: 'MAKEUP_ARTIST',
    names: ['苏禾', 'Su He'],
    hero: { file: 'portfolio--makeup-artist--su-he--hero', width: 1200, height: 1500 },
    tiles: [
      { file: 'portfolio--makeup-artist--su-he--tile-01', width: 1200, height: 1080 },
      { file: 'portfolio--makeup-artist--su-he--tile-02', width: 1200, height: 1080 },
      { file: 'portfolio--makeup-artist--su-he--tile-03', width: 1200, height: 1080 },
      { file: 'portfolio--makeup-artist--su-he--tile-04', width: 1200, height: 1080 },
      { file: 'portfolio--makeup-artist--su-he--tile-05', width: 1200, height: 1080 },
      { file: 'portfolio--makeup-artist--su-he--tile-06', width: 1200, height: 1080 }
    ]
  },
  {
    key: 'chen-xi',
    resourceType: 'MAKEUP_ARTIST',
    names: ['陈汐', 'Chen Xi'],
    hero: { file: 'portfolio--makeup-artist--chen-xi--hero', width: 1200, height: 1500 },
    tiles: [
      { file: 'portfolio--makeup-artist--chen-xi--tile-01', width: 1200, height: 1080 },
      { file: 'portfolio--makeup-artist--chen-xi--tile-02', width: 1200, height: 1080 },
      { file: 'portfolio--makeup-artist--chen-xi--tile-03', width: 1200, height: 1080 },
      { file: 'portfolio--makeup-artist--chen-xi--tile-04', width: 1200, height: 1080 },
      { file: 'portfolio--makeup-artist--chen-xi--tile-05', width: 1200, height: 1080 },
      { file: 'portfolio--makeup-artist--chen-xi--tile-06', width: 1200, height: 1080 }
    ]
  },
  {
    // 林一：擅长人像、情侣写真和室内棚拍，提供拍摄策划与基础引导。
    // 整组为明亮通透的暖象牙白影棚：棚拍人像、情侣互动、引导拍摄现场。
    key: 'lin-yi',
    resourceType: 'PHOTOGRAPHER',
    names: ['林一', 'Lin Yi'],
    hero: { file: 'portfolio--photographer--lin-yi--hero', width: 1200, height: 1500 },
    tiles: [
      { file: 'portfolio--photographer--lin-yi--tile-01', width: 1200, height: 1080 },
      { file: 'portfolio--photographer--lin-yi--tile-02', width: 1200, height: 1080 },
      { file: 'portfolio--photographer--lin-yi--tile-03', width: 1200, height: 1080 },
      { file: 'portfolio--photographer--lin-yi--tile-04', width: 1200, height: 1080 },
      { file: 'portfolio--photographer--lin-yi--tile-05', width: 1200, height: 1080 },
      { file: 'portfolio--photographer--lin-yi--tile-06', width: 1200, height: 1080 }
    ]
  },
  {
    // 周岚：擅长婚礼跟拍、纪实现场和自然光人像。
    // 整组为自然光纪实胶片影调：婚礼跟拍、准备花絮、手部/花艺细节、黄昏人像与晚宴抓拍。
    key: 'zhou-lan',
    resourceType: 'PHOTOGRAPHER',
    names: ['周岚', 'Zhou Lan'],
    hero: { file: 'portfolio--photographer--zhou-lan--hero', width: 1200, height: 1500 },
    tiles: [
      { file: 'portfolio--photographer--zhou-lan--tile-01', width: 1200, height: 1080 },
      { file: 'portfolio--photographer--zhou-lan--tile-02', width: 1200, height: 1080 },
      { file: 'portfolio--photographer--zhou-lan--tile-03', width: 1200, height: 1080 },
      { file: 'portfolio--photographer--zhou-lan--tile-04', width: 1200, height: 1080 },
      { file: 'portfolio--photographer--zhou-lan--tile-05', width: 1200, height: 1080 },
      { file: 'portfolio--photographer--zhou-lan--tile-06', width: 1200, height: 1080 }
    ]
  }
]

function normalizeName(value) {
  return String(value ?? '').trim().replace(/\s+/g, '').toLowerCase()
}

// 按「资源类型 + 规范化姓名」匹配登记表，未登记返回 null（调用方回退通用池）。
export function findPersonnelPortfolioSetMeta(resourceType, person) {
  if (!person || typeof person !== 'object') return null
  const name = normalizeName(person.name)
  if (!name) return null
  return PORTFOLIO_SETS.find(set => (
    set.resourceType === resourceType
    && set.names.some(alias => normalizeName(alias) === name)
  )) || null
}
