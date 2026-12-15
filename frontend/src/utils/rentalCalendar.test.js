import test from 'node:test'
import assert from 'node:assert/strict'
import {
  buildClockOptions,
  buildDateTime,
  buildMonthMatrix,
  computeRentalSummary,
  countRentalDays,
  monthBounds,
  parseDateTimeInput,
  rangeContainsUnavailable,
  selectRange
} from './rentalCalendar.js'

test('rental days are inclusive calendar days like OrderService', () => {
  assert.equal(countRentalDays('2026-12-20', '2026-12-22'), 3)
  assert.equal(countRentalDays('2026-12-20', '2026-12-20'), 1)
  assert.equal(countRentalDays('2026-12-31', '2027-01-01'), 2)
  assert.equal(countRentalDays('2026-12-22', '2026-12-20'), 3)
  assert.equal(countRentalDays('bad', '2026-12-20'), 0)
})

test('month grid starts on Monday column and pads to full weeks', () => {
  const cells = buildMonthMatrix(2026, 12)
  assert.equal(cells.length % 7, 0)
  assert.equal(cells[0], null)
  assert.equal(cells[1].date, '2026-12-01')
  assert.equal(cells[1].day, 1)
  assert.equal(cells.filter(Boolean).length, 31)
  assert.equal(cells.filter(Boolean)[30].date, '2026-12-31')
  assert.deepEqual(monthBounds(2026, 2), { startDate: '2026-02-01', endDate: '2026-02-28' })
})

test('month grid aligns a month whose first day is Monday', () => {
  const cells = buildMonthMatrix(2026, 6)
  assert.equal(cells[0].date, '2026-06-01')
  assert.equal(cells[6].date, '2026-06-07')
})

test('range selection swaps reversed order and restarts after a complete range', () => {
  let range = selectRange({ start: null, end: null }, '2026-12-25')
  assert.deepEqual(range, { start: '2026-12-25', end: null })

  range = selectRange(range, '2026-12-20')
  assert.deepEqual(range, { start: '2026-12-20', end: '2026-12-25' })

  range = selectRange(range, '2026-12-28')
  assert.deepEqual(range, { start: '2026-12-28', end: null })

  const singleDay = selectRange({ start: '2026-12-20', end: null }, '2026-12-20')
  assert.deepEqual(singleDay, { start: '2026-12-20', end: '2026-12-20' })
})

test('range containing unavailable date is detected across days', () => {
  const statuses = {
    '2026-12-20': 'AVAILABLE',
    '2026-12-21': 'UNAVAILABLE',
    '2026-12-22': 'PARTIAL'
  }
  const getStatus = date => statuses[date] || 'UNKNOWN'
  assert.equal(rangeContainsUnavailable('2026-12-20', '2026-12-22', getStatus), true)
  assert.equal(rangeContainsUnavailable('2026-12-22', '2026-12-22', getStatus), false)
  assert.equal(rangeContainsUnavailable('2026-12-23', '2026-12-24', getStatus), false)
})

test('rental summary matches backend amount rules and hides incomplete range', () => {
  const incomplete = computeRentalSummary({
    startDate: '2026-12-20', endDate: null, dailyPrice: 120, deposit: 1000, quantity: 1
  })
  assert.equal(incomplete.valid, false)
  assert.ok(!Number.isNaN(incomplete.total))

  const summary = computeRentalSummary({
    startDate: '2026-12-20', endDate: '2026-12-22', dailyPrice: 120, deposit: 1000, quantity: 2
  })
  assert.deepEqual(summary, {
    valid: true,
    days: 3,
    rentTotal: 720,
    depositTotal: 2000,
    total: 2720
  })
})

test('datetime assembly and input parsing stay compatible with YYYY-MM-DD HH:mm:ss', () => {
  assert.equal(buildDateTime('2026-12-20', '09:00'), '2026-12-20 09:00:00')
  assert.equal(buildDateTime(null, '09:00'), '')
  assert.deepEqual(parseDateTimeInput('2026-12-20 09:00:00'), { date: '2026-12-20', clock: '09:00' })
  assert.deepEqual(parseDateTimeInput('2026-12-20'), { date: '2026-12-20', clock: null })
  assert.equal(parseDateTimeInput('2026-02-30 09:00:00'), null)
  assert.equal(parseDateTimeInput('2026-12-20 25:00:00'), null)
  assert.equal(parseDateTimeInput('not-a-date'), null)
})

test('clock options use 30 minute steps with 09:00 and 18:00 defaults present', () => {
  const options = buildClockOptions()
  assert.equal(options.length, 48)
  assert.equal(options[0], '00:00')
  assert.equal(options[options.length - 1], '23:30')
  assert.ok(options.includes('09:00'))
  assert.ok(options.includes('18:00'))
})
