<template>
  <div class="booking-calendar">
    <p v-if="isMonthError" class="calendar-notice" role="status">
      档期状态暂不可用，仍可选择日期预约
    </p>

    <div class="calendar-header">
      <button
        type="button"
        class="calendar-nav"
        aria-label="上个月"
        :disabled="!canGoPrev || disabled"
        @click="goPrev"
      >
        <ArrowLeft class="calendar-nav-icon" aria-hidden="true" />
      </button>
      <span class="calendar-month numeric" aria-live="polite">{{ monthLabel }}</span>
      <button
        type="button"
        class="calendar-nav"
        aria-label="下个月"
        :disabled="disabled"
        @click="goNext"
      >
        <ArrowRight class="calendar-nav-icon" aria-hidden="true" />
      </button>
    </div>

    <div class="calendar-weekdays" aria-hidden="true">
      <span v-for="weekday in WEEKDAYS" :key="weekday" class="calendar-weekday">{{ weekday }}</span>
    </div>

    <div class="calendar-grid" :class="{ 'is-loading': isMonthLoading }">
      <template v-for="(cell, index) in cells" :key="cell ? cell.date : `blank-${index}`">
        <span v-if="!cell" class="calendar-blank" aria-hidden="true"></span>
        <button
          v-else
          type="button"
          class="calendar-cell"
          :class="cellClasses(cell)"
          :disabled="isCellDisabled(cell.date)"
          :aria-disabled="isCellDisabled(cell.date) ? 'true' : undefined"
          :aria-label="`${cell.date} ${statusLabelOf(cell.date)}`"
          :data-date="cell.date"
          @click="handleDateClick(cell)"
          @mouseenter="handleMouseEnter(cell.date)"
          @mouseleave="handleMouseLeave"
        >
          <span class="cell-day numeric">{{ cell.day }}</span>
          <span class="cell-bar" :class="barClass(cell.date)" aria-hidden="true"></span>
        </button>
      </template>
    </div>

    <p v-if="rangeInvalid" class="calendar-warning" role="alert">
      所选区间含不可租日期，请重新选择
    </p>

    <div class="calendar-legend" aria-label="档期状态图例">
      <span v-for="item in LEGEND" :key="item.status" class="legend-item">
        <span class="legend-swatch" :class="`legend-swatch--${item.tone}`" aria-hidden="true"></span>
        {{ item.label }}
      </span>
    </div>

    <div class="time-row">
      <label class="time-field">
        <span class="time-label">开始时间</span>
        <span class="datetime-control">
          <input
            class="datetime-input numeric"
            type="text"
            placeholder="选择开始时间"
            autocomplete="off"
            :value="startTimeText"
            :disabled="disabled"
            @change="handleStartInput"
          />
          <select
            class="clock-select numeric"
            aria-label="开始时刻"
            :value="startClock"
            :disabled="disabled"
            @change="handleStartClockChange"
          >
            <option v-for="option in clockOptions" :key="option" :value="option">{{ option }}</option>
          </select>
        </span>
      </label>
      <label class="time-field">
        <span class="time-label">结束时间</span>
        <span class="datetime-control">
          <input
            class="datetime-input numeric"
            type="text"
            placeholder="选择结束时间"
            autocomplete="off"
            :value="endTimeText"
            :disabled="disabled"
            @change="handleEndInput"
          />
          <select
            class="clock-select numeric"
            aria-label="结束时刻"
            :value="endClock"
            :disabled="disabled"
            @change="handleEndClockChange"
          >
            <option v-for="option in clockOptions" :key="option" :value="option">{{ option }}</option>
          </select>
        </span>
      </label>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ArrowLeft, ArrowRight } from '@element-plus/icons-vue'
import { getEquipmentAvailability } from '@/api'
import {
  AVAILABILITY_STATUS,
  CLOCK_OPTIONS,
  STATUS_LABELS,
  buildDateTime,
  buildMonthMatrix,
  formatDateKey,
  monthBounds,
  monthIndex,
  parseDateTimeInput,
  rangeContainsUnavailable,
  selectRange
} from '@/utils/rentalCalendar'

const WEEKDAYS = ['一', '二', '三', '四', '五', '六', '日']
const LEGEND = [
  { status: AVAILABILITY_STATUS.AVAILABLE, label: '可租', tone: 'available' },
  { status: AVAILABILITY_STATUS.PARTIAL, label: '部分时段可租', tone: 'partial' },
  { status: AVAILABILITY_STATUS.UNAVAILABLE, label: '不可租', tone: 'unavailable' }
]

const props = defineProps({
  equipmentId: {
    type: [Number, String],
    default: null
  },
  active: {
    type: Boolean,
    default: true
  },
  disabled: {
    type: Boolean,
    default: false
  },
  startDate: {
    type: String,
    default: ''
  },
  endDate: {
    type: String,
    default: ''
  },
  startClock: {
    type: String,
    default: '09:00'
  },
  endClock: {
    type: String,
    default: '18:00'
  }
})

const emit = defineEmits([
  'update:startDate',
  'update:endDate',
  'update:startClock',
  'update:endClock',
  'range-invalid-change'
])

const today = new Date()
const todayDateKey = formatDateKey(today)
const currentMonthIdx = monthIndex(today.getFullYear(), today.getMonth() + 1)
const view = reactive({ year: today.getFullYear(), month: today.getMonth() + 1 })
const monthState = ref({ key: '', state: 'idle', days: {} })
const hoverDate = ref('')
const cache = new Map()
let requestSeq = 0
let lastEquipmentId = null

const monthLabel = computed(() => `${view.year} 年 ${view.month} 月`)
const cells = computed(() => buildMonthMatrix(view.year, view.month))
const canGoPrev = computed(() => monthIndex(view.year, view.month) > currentMonthIdx)
const isMonthLoading = computed(() => monthState.value.state === 'loading')
const isMonthError = computed(() => monthState.value.state === 'error')

const clockOptions = computed(() => {
  const values = new Set(CLOCK_OPTIONS)
  if (props.startClock) values.add(props.startClock)
  if (props.endClock) values.add(props.endClock)
  return [...values].sort()
})

const startTimeText = computed(() => buildDateTime(props.startDate, props.startClock))
const endTimeText = computed(() => buildDateTime(props.endDate, props.endClock))

const previewRange = computed(() => {
  if (!props.startDate || props.endDate) return null
  if (!hoverDate.value || hoverDate.value <= props.startDate) return null
  return { start: props.startDate, end: hoverDate.value }
})

const rangeInvalid = computed(() => {
  // 读取响应式状态，保证月份数据返回后重新计算
  const state = monthState.value
  if (!props.startDate || !props.endDate) return false
  return rangeContainsUnavailable(props.startDate, props.endDate, date => {
    const [year, month] = date.split('-').map(Number)
    const days = cache.get(`${props.equipmentId}:${year}-${month}`)
    if (days) return days[date]?.status || AVAILABILITY_STATUS.UNKNOWN
    if (state.state === 'loading') return 'LOADING'
    return AVAILABILITY_STATUS.UNKNOWN
  })
})

watch(rangeInvalid, value => {
  emit('range-invalid-change', value)
}, { immediate: true })

watch(
  [() => props.equipmentId, () => view.year, () => view.month, () => props.active],
  ([id]) => {
    if (id !== lastEquipmentId) {
      lastEquipmentId = id
      cache.clear()
      requestSeq += 1
      const now = new Date()
      if (view.year !== now.getFullYear() || view.month !== now.getMonth() + 1) {
        view.year = now.getFullYear()
        view.month = now.getMonth() + 1
        return
      }
    }
    loadMonth(view.year, view.month)
  },
  { immediate: true }
)

function loadMonth(year, month) {
  if (!props.equipmentId || !props.active) {
    requestSeq += 1
    monthState.value = { key: '', state: 'idle', days: {} }
    return
  }
  const key = `${props.equipmentId}:${year}-${month}`
  if (cache.has(key)) {
    requestSeq += 1
    monthState.value = { key, state: 'ready', days: cache.get(key) }
    return
  }
  const seq = ++requestSeq
  monthState.value = { key, state: 'loading', days: {} }
  const { startDate, endDate } = monthBounds(year, month)
  getEquipmentAvailability(props.equipmentId, { startDate, endDate })
    .then(response => {
      const days = {}
      for (const item of response?.data || []) {
        if (item?.date) days[item.date] = item
      }
      cache.set(key, days)
      if (seq === requestSeq) {
        monthState.value = { key, state: 'ready', days }
      }
    })
    .catch(() => {
      if (seq === requestSeq) {
        monthState.value = { key, state: 'error', days: {} }
      }
    })
}

function goPrev() {
  if (!canGoPrev.value || props.disabled) return
  if (view.month === 1) {
    view.year -= 1
    view.month = 12
  } else {
    view.month -= 1
  }
  hoverDate.value = ''
}

function goNext() {
  if (props.disabled) return
  if (view.month === 12) {
    view.year += 1
    view.month = 1
  } else {
    view.month += 1
  }
  hoverDate.value = ''
}

function statusOf(dateKey) {
  const state = monthState.value
  if (state.state === 'loading') return 'LOADING'
  if (state.state !== 'ready') return AVAILABILITY_STATUS.UNKNOWN
  return state.days[dateKey]?.status || AVAILABILITY_STATUS.UNKNOWN
}

function statusLabelOf(dateKey) {
  const status = statusOf(dateKey)
  if (status === 'LOADING') return '档期加载中'
  return STATUS_LABELS[status] || STATUS_LABELS.UNKNOWN
}

function isPast(dateKey) {
  return dateKey < todayDateKey
}

function isCellDisabled(dateKey) {
  if (props.disabled) return true
  if (isPast(dateKey)) return true
  return statusOf(dateKey) === AVAILABILITY_STATUS.UNAVAILABLE
}

function cellClasses(cell) {
  const date = cell.date
  return {
    'is-start': date === props.startDate,
    'is-end': date === props.endDate,
    'is-in-range': Boolean(
      props.startDate && props.endDate && date > props.startDate && date < props.endDate
    ),
    'is-preview': Boolean(
      previewRange.value && date > previewRange.value.start && date <= previewRange.value.end
    ),
    'is-today': date === todayDateKey
  }
}

function barClass(dateKey) {
  const status = statusOf(dateKey)
  if (status === 'LOADING') return 'cell-bar--loading'
  if (status === AVAILABILITY_STATUS.AVAILABLE) return 'cell-bar--available'
  if (status === AVAILABILITY_STATUS.PARTIAL) return 'cell-bar--partial'
  if (status === AVAILABILITY_STATUS.UNAVAILABLE) return 'cell-bar--unavailable'
  return 'cell-bar--unknown'
}

function handleDateClick(cell) {
  if (isCellDisabled(cell.date)) return
  const next = selectRange({ start: props.startDate, end: props.endDate }, cell.date)
  emit('update:startDate', next.start)
  emit('update:endDate', next.end)
  hoverDate.value = ''
}

function handleMouseEnter(date) {
  if (props.disabled) return
  hoverDate.value = date
}

function handleMouseLeave() {
  hoverDate.value = ''
}

function applyDateTimeInput(event, which) {
  const parsed = parseDateTimeInput(event.target.value)
  if (!parsed || parsed.date < todayDateKey || props.disabled) {
    event.target.value = which === 'start' ? startTimeText.value : endTimeText.value
    return
  }
  if (which === 'start') {
    emit('update:startDate', parsed.date)
    if (parsed.clock) emit('update:startClock', parsed.clock)
  } else {
    emit('update:endDate', parsed.date)
    if (parsed.clock) emit('update:endClock', parsed.clock)
  }
}

function handleStartInput(event) {
  applyDateTimeInput(event, 'start')
}

function handleEndInput(event) {
  applyDateTimeInput(event, 'end')
}

function handleStartClockChange(event) {
  emit('update:startClock', event.target.value)
}

function handleEndClockChange(event) {
  emit('update:endClock', event.target.value)
}
</script>

<style scoped>
.booking-calendar {
  min-width: 0;
}

.calendar-notice {
  margin: 0 0 var(--space-3);
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.6;
}

.calendar-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-2);
}

.calendar-nav {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--color-ink-soft);
  cursor: pointer;
  transition: color 240ms var(--ease);
}

.calendar-nav:hover:not(:disabled) {
  color: var(--color-ink);
}

.calendar-nav:disabled {
  color: var(--color-muted);
  opacity: 0.4;
  cursor: not-allowed;
}

.calendar-nav-icon {
  width: 16px;
  height: 16px;
}

.calendar-month {
  color: var(--color-ink);
  font-size: 15px;
  font-weight: 500;
  letter-spacing: 0.04em;
}

.calendar-weekdays {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: 6px;
  margin-top: var(--space-2);
}

.calendar-weekday {
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.6;
  text-align: center;
}

.calendar-grid {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: 6px;
  margin-top: 6px;
}

.calendar-blank {
  min-height: 54px;
}

.calendar-cell {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  min-width: 0;
  min-height: 54px;
  padding: 4px 0;
  border: 0;
  border-radius: 0;
  background: transparent;
  color: var(--color-ink);
  cursor: pointer;
  transition:
    background-color 240ms var(--ease),
    color 240ms var(--ease);
}

.calendar-cell:hover:not(:disabled):not(.is-start):not(.is-end):not(.is-in-range):not(.is-preview) {
  outline: 1px solid var(--color-ink);
  outline-offset: -1px;
}

.calendar-cell:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.calendar-cell.is-start,
.calendar-cell.is-end {
  background: var(--color-ink);
  color: var(--color-paper);
}

.calendar-cell.is-start .cell-bar,
.calendar-cell.is-end .cell-bar {
  opacity: 0;
}

.calendar-cell.is-in-range,
.calendar-cell.is-preview {
  background: var(--color-primary-soft);
  color: var(--color-ink);
}

.cell-day {
  position: relative;
  font-size: 14px;
  line-height: 1.2;
}

.calendar-cell.is-today .cell-day::after {
  content: "";
  position: absolute;
  left: 50%;
  bottom: -4px;
  width: 14px;
  height: 1px;
  background: currentColor;
  transform: translateX(-50%);
}

.calendar-grid.is-loading .calendar-cell:not(.is-start):not(.is-end) .cell-day {
  color: var(--color-muted);
}

.cell-bar {
  width: 60%;
  max-width: 26px;
  height: 3px;
  border-radius: 0;
  background: transparent;
}

.cell-bar--loading {
  background: var(--color-surface-deep);
}

.cell-bar--available {
  background: var(--color-success);
}

.cell-bar--partial {
  background: var(--color-warning);
}

.cell-bar--unavailable {
  background: var(--color-danger);
}

.cell-bar--unknown {
  background: transparent;
}

.calendar-warning {
  margin: var(--space-3) 0 0;
  color: var(--color-danger);
  font-size: 12px;
  line-height: 1.6;
}

.calendar-legend {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 16px;
  margin-top: var(--space-4);
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.6;
}

.legend-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.legend-swatch {
  display: inline-block;
  width: 8px;
  height: 8px;
}

.legend-swatch--available {
  background: var(--color-success);
}

.legend-swatch--partial {
  background: var(--color-warning);
}

.legend-swatch--unavailable {
  background: var(--color-danger);
}

.time-row {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-3);
  margin-top: var(--space-5);
}

.time-field {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
  min-width: 0;
}

.time-label {
  color: var(--color-muted);
  font-size: 11px;
  letter-spacing: var(--tracking-wide);
  text-transform: uppercase;
}

.datetime-control {
  display: flex;
  min-width: 0;
}

.datetime-input {
  flex: 1;
  min-width: 0;
  min-height: 38px;
  padding: 0 10px;
  border: 1px solid var(--color-line);
  border-radius: 0;
  background: var(--color-paper);
  color: var(--color-ink);
  font-size: 13px;
}

.datetime-input::placeholder {
  color: var(--color-muted);
}

.datetime-input:focus {
  outline: none;
  border-color: var(--color-ink);
}

.datetime-input:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.clock-select {
  flex: 0 0 84px;
  min-height: 38px;
  padding: 0 8px;
  border: 1px solid var(--color-line);
  border-left: 0;
  border-radius: 0;
  background: var(--color-paper);
  color: var(--color-ink);
  font-size: 13px;
  cursor: pointer;
}

.clock-select:focus {
  outline: none;
  border-color: var(--color-ink);
}

.clock-select:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
</style>
