import test from 'node:test'
import assert from 'node:assert/strict'
import {
  canCancelOrder,
  canCompleteOrder,
  canReviewOrder
} from './orderRules.js'

test('user cancellation matches backend rule and only allows pending orders', () => {
  assert.equal(canCancelOrder({ status: 'PENDING' }), true)
  for (const status of ['PAID', 'RENTING', 'COMPLETED', 'CANCELLED', 'OVERDUE']) {
    assert.equal(canCancelOrder({ status }), false)
  }
})

test('return action is limited to renting and overdue orders', () => {
  assert.equal(canCompleteOrder({ status: 'RENTING' }), true)
  assert.equal(canCompleteOrder({ status: 'OVERDUE' }), true)
  assert.equal(canCompleteOrder({ status: 'PAID' }), false)
})

test('admin review actions are limited to pending orders', () => {
  assert.equal(canReviewOrder({ status: 'PENDING' }), true)
  assert.equal(canReviewOrder({ status: 'PAID' }), false)
})
