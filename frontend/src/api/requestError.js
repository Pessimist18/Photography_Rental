const STATUS_MESSAGES = {
  401: '未登录或登录已过期',
  403: '没有权限访问',
  404: '资源不存在',
  409: '库存或档期冲突，请调整后重试',
  500: '服务器内部错误，请稍后重试'
}

export function getResponseMessage(error, fallback = '请求失败') {
  const status = error?.response?.status
  const responseMessage = error?.response?.data?.message

  if (status === 500 || status >= 501) {
    return STATUS_MESSAGES[500]
  }
  if (status && STATUS_MESSAGES[status] && responseMessage) {
    return responseMessage
  }
  if (status && STATUS_MESSAGES[status]) {
    return STATUS_MESSAGES[status]
  }
  return responseMessage || error?.message || fallback
}

export function markErrorHandled(error, message) {
  if (error && typeof error === 'object') {
    error.handled = true
    error.userMessage = message
  }
  return error
}

export function shouldShowError(error) {
  return !error?.handled
}

export function isAuthRequest(configOrError) {
  const url = configOrError?.config?.url || configOrError?.url || ''
  return url.startsWith('/auth/')
}
