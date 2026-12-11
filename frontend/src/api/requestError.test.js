import test from 'node:test'
import assert from 'node:assert/strict'
import {
  getResponseMessage,
  isAuthRequest,
  markErrorHandled,
  shouldShowError
} from './requestError.js'

test('uses backend message for 409 conflict', () => {
  const error = {
    response: { status: 409, data: { message: '该器材库存不足' } }
  }
  assert.equal(getResponseMessage(error), '该器材库存不足')
})

test('uses unified messages for 401 and 403 without backend details', () => {
  assert.equal(
    getResponseMessage({ response: { status: 401, data: {} } }),
    '未登录或登录已过期'
  )
  assert.equal(
    getResponseMessage({ response: { status: 403, data: {} } }),
    '没有权限访问'
  )
})

test('hides backend details for server errors', () => {
  const error = {
    response: { status: 500, data: { message: 'SQL syntax near secret_table' } }
  }
  assert.equal(getResponseMessage(error), '服务器内部错误，请稍后重试')
})

test('distinguishes auth requests from protected requests', () => {
  assert.equal(isAuthRequest({ config: { url: '/auth/login' } }), true)
  assert.equal(isAuthRequest({ config: { url: '/admin/orders/list' } }), false)
})

test('marks interceptor errors so page components do not duplicate messages', () => {
  const error = markErrorHandled(new Error('请求失败'), '库存不足')

  assert.equal(shouldShowError(error), false)
  assert.equal(error.userMessage, '库存不足')
})
