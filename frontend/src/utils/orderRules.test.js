import test from 'node:test'
import assert from 'node:assert/strict'
import {
  canCancelOrder,
  canCompleteOrder,
  canReviewOrder,
  canAdminCompleteOrder,
  getOrderResources,
  getOrderResourceTypesText,
  getOrderResourceNamesText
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

test('admin force-complete action is limited to renting and overdue orders', () => {
  assert.equal(canAdminCompleteOrder({ status: 'RENTING' }), true)
  assert.equal(canAdminCompleteOrder({ status: 'OVERDUE' }), true)
  for (const status of ['PENDING', 'PAID', 'COMPLETED', 'CANCELLED']) {
    assert.equal(canAdminCompleteOrder({ status }), false)
  }
})

test('order resource helpers read all resources and map type labels', () => {
  const order = {
    resources: [
      { resourceType: 'EQUIPMENT', resourceName: '测试相机' },
      { resourceType: 'PHOTOGRAPHER', resourceName: '林一' },
      { resourceType: 'EQUIPMENT', resourceName: '测试镜头' }
    ]
  }
  assert.deepEqual(getOrderResources(order), order.resources)
  assert.equal(getOrderResourceTypesText(order), '器材 / 摄影师')
  assert.equal(getOrderResourceNamesText(order), '测试相机、林一、测试镜头')
})

test('order resource helpers fall back to primary fields and dash when empty', () => {
  assert.equal(
    getOrderResourceTypesText({ primaryResourceType: 'MAKEUP_ARTIST', primaryResourceName: '苏禾' }),
    '化妆师'
  )
  assert.equal(
    getOrderResourceNamesText({ primaryResourceType: 'MAKEUP_ARTIST', primaryResourceName: '苏禾' }),
    '苏禾'
  )
  assert.equal(getOrderResourceTypesText({}), '—')
  assert.equal(getOrderResourceNamesText({}), '—')
})
