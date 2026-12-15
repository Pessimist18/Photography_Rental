/**
 * 器材详情页日历与租金计算的纯函数工具，可被 node --test 直接单测。
 * 日期一律使用本地时区的 YYYY-MM-DD 字符串，避免 UTC 偏移导致跨日。
 */

export const DEFAULT_START_CLOCK = '09:00'
export const DEFAULT_END_CLOCK = '18:00'
export const CLOCK_STEP_MINUTES = 30

export const AVAILABILITY_STATUS = {
  AVAILABLE: 'AVAILABLE',
  PARTIAL: 'PARTIAL',
  UNAVAILABLE: 'UNAVAILABLE',
  UNKNOWN: 'UNKNOWN'
}

export const STATUS_LABELS = {
  AVAILABLE: '可租',
  PARTIAL: '部分时段可租',
  UNAVAILABLE: '不可租',
  UNKNOWN: '待确认'
}

export const EQUIPMENT_STATUS_LABELS = {
  ON_SALE: '可租',
  OFF_SALE: '不可租',
  MAINTENANCE: '维修中'
}

function pad2(value) {
  return String(value).padStart(2, '0')
}

export function buildClockOptions(stepMinutes = CLOCK_STEP_MINUTES) {
  const options = []
  const safeStep = Number.isFinite(stepMinutes) && stepMinutes > 0 ? stepMinutes : CLOCK_STEP_MINUTES
  for (let minutes = 0; minutes < 24 * 60; minutes += safeStep) {
    options.push(`${pad2(Math.floor(minutes / 60))}:${pad2(minutes % 60)}`)
  }
  return options
}

export const CLOCK_OPTIONS = buildClockOptions()

export function parseDateKey(key) {
  if (typeof key !== 'string') return null
  const match = key.match(/^(\d{4})-(\d{2})-(\d{2})$/)
  if (!match) return null
  const year = Number(match[1])
  const month = Number(match[2])
  const day = Number(match[3])
  const date = new Date(year, month - 1, day)
  if (
    date.getFullYear() !== year
    || date.getMonth() !== month - 1
    || date.getDate() !== day
  ) {
    return null
  }
  return date
}

export function isValidDateKey(key) {
  return parseDateKey(key) !== null
}

export function formatDateKey(date) {
  if (!(date instanceof Date) || Number.isNaN(date.getTime())) return ''
  return `${date.getFullYear()}-${pad2(date.getMonth() + 1)}-${pad2(date.getDate())}`
}

export function todayKey(now = new Date()) {
  return formatDateKey(now)
}

export function addDays(dateKey, offset) {
  const date = parseDateKey(dateKey)
  if (!date) return ''
  date.setDate(date.getDate() + Number(offset || 0))
  return formatDateKey(date)
}

export function diffDays(startKey, endKey) {
  const start = parseDateKey(startKey)
  const end = parseDateKey(endKey)
  if (!start || !end) return 0
  return Math.round((end.getTime() - start.getTime()) / 86400000)
}

/**
 * 含首尾的自然日天数，与后端口径一致：
 * OrderService.calculateAmount 使用 ChronoUnit.DAYS.between(start, end) + 1。
 */
export function countRentalDays(startKey, endKey) {
  if (!isValidDateKey(startKey) || !isValidDateKey(endKey)) return 0
  const start = startKey <= endKey ? startKey : endKey
  const end = startKey <= endKey ? endKey : startKey
  return diffDays(start, end) + 1
}

/**
 * 周一为首列的月份网格：返回长度为 7 的倍数的单元格数组，空白位为 null。
 */
export function buildMonthMatrix(year, month) {
  const first = new Date(year, month - 1, 1)
  if (Number.isNaN(first.getTime())) return []
  const offset = (first.getDay() + 6) % 7
  const daysInMonth = new Date(year, month, 0).getDate()
  const cells = []
  for (let index = 0; index < offset; index += 1) cells.push(null)
  for (let day = 1; day <= daysInMonth; day += 1) {
    cells.push({
      date: `${year}-${pad2(month)}-${pad2(day)}`,
      day
    })
  }
  while (cells.length % 7 !== 0) cells.push(null)
  return cells
}

export function monthBounds(year, month) {
  const daysInMonth = new Date(year, month, 0).getDate()
  return {
    startDate: `${year}-${pad2(month)}-01`,
    endDate: `${year}-${pad2(month)}-${pad2(daysInMonth)}`
  }
}

export function monthIndex(year, month) {
  return Number(year) * 12 + Number(month)
}

/**
 * 日历点击选择：
 * - 第一次点击选开始日；
 * - 第二次点击选结束日，早于开始日则自动交换；
 * - 起止都已选时，第三次点击重新作为新区间起点。
 */
export function selectRange(current, clicked) {
  const start = current?.start || null
  const end = current?.end || null
  if (!isValidDateKey(clicked)) return { start, end }
  if (!start || (start && end)) {
    return { start: clicked, end: null }
  }
  if (clicked < start) {
    return { start: clicked, end: start }
  }
  return { start, end: clicked }
}

export function rangeDates(startKey, endKey, limit = 400) {
  if (!isValidDateKey(startKey) || !isValidDateKey(endKey)) return []
  const start = startKey <= endKey ? startKey : endKey
  const end = startKey <= endKey ? endKey : startKey
  const total = diffDays(start, end) + 1
  if (total > limit) return []
  const dates = []
  for (let index = 0; index < total; index += 1) {
    dates.push(addDays(start, index))
  }
  return dates
}

/**
 * getStatus(dateKey) 返回 AVAILABLE / PARTIAL / UNAVAILABLE / UNKNOWN。
 * 只有明确为 UNAVAILABLE 的日期才阻止提交，未知日期不拦截。
 */
export function rangeContainsUnavailable(startKey, endKey, getStatus) {
  if (typeof getStatus !== 'function') return false
  return rangeDates(startKey, endKey).some(date => getStatus(date) === AVAILABILITY_STATUS.UNAVAILABLE)
}

export function buildDateTime(dateKey, clock) {
  if (!isValidDateKey(dateKey) || !clock) return ''
  return `${dateKey} ${clock}:00`
}

export function parseDateTimeInput(value) {
  if (typeof value !== 'string') return null
  const trimmed = value.trim()
  const match = trimmed.match(/^(\d{4}-\d{2}-\d{2})(?:[ T](\d{2}):(\d{2})(?::(\d{2}))?)?$/)
  if (!match) return null
  const date = match[1]
  if (!isValidDateKey(date)) return null
  if (!match[2]) return { date, clock: null }
  const hour = Number(match[2])
  const minute = Number(match[3])
  const second = match[4] === undefined ? 0 : Number(match[4])
  if (hour > 23 || minute > 59 || second > 59) return null
  return { date, clock: `${pad2(hour)}:${pad2(minute)}` }
}

export function formatAmount(value) {
  const number = Number(value)
  if (!Number.isFinite(number)) return '-'
  if (Number.isInteger(number)) return String(number)
  return number.toFixed(2)
}

export function roundMoney(value) {
  const number = Number(value)
  if (!Number.isFinite(number)) return 0
  return Math.round((number + Number.EPSILON) * 100) / 100
}

/**
 * 金额口径与 OrderService 一致：
 * days = 自然日差 + 1；rent = 日租金 × days × quantity；deposit = 押金 × quantity；
 * total = rent + deposit。
 */
export function computeRentalSummary({ startDate, endDate, dailyPrice, deposit, quantity }) {
  const empty = { valid: false, days: 0, rentTotal: 0, depositTotal: 0, total: 0 }
  if (!isValidDateKey(startDate) || !isValidDateKey(endDate) || endDate < startDate) {
    return empty
  }
  const days = countRentalDays(startDate, endDate)
  const price = Number(dailyPrice)
  const unitDeposit = Number(deposit)
  const count = Math.max(1, Math.floor(Number(quantity) || 1))
  const safePrice = Number.isFinite(price) && price > 0 ? price : 0
  const safeDeposit = Number.isFinite(unitDeposit) && unitDeposit > 0 ? unitDeposit : 0
  const rentTotal = roundMoney(safePrice * days * count)
  const depositTotal = roundMoney(safeDeposit * count)
  return {
    valid: true,
    days,
    rentTotal,
    depositTotal,
    total: roundMoney(rentTotal + depositTotal)
  }
}
