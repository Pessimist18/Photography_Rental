import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '../router'
import {
  getResponseMessage,
  isAuthRequest,
  markErrorHandled
} from './requestError'

const request = axios.create({
  baseURL: '/api',
  timeout: 10000
})

request.interceptors.request.use(
  config => {
    const token = localStorage.getItem('token')
    if (token && !config.url?.startsWith('/auth/')) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  error => Promise.reject(error)
)

request.interceptors.response.use(
  response => {
    const res = response.data
    // 兼容 code=200 或 success=true 两种返回结构
    if (res.code === 200 || res.success === true) {
      return res
    }
    const message = res.message || '请求失败'
    const error = markErrorHandled(new Error(message), message)
    ElMessage.error(message)
    return Promise.reject(error)
  },
  error => {
    const status = error.response?.status
    const authRequest = isAuthRequest(error)
    let message = getResponseMessage(error)

    if (status === 401) {
      // 只有受保护请求的 401 才清理登录态并跳转，登录失败不会触发循环跳转
      if (localStorage.getItem('token') && !authRequest) {
        localStorage.removeItem('token')
        localStorage.removeItem('userId')
        localStorage.removeItem('role')
        localStorage.removeItem('username')
        localStorage.removeItem('realName')
        window.dispatchEvent(new CustomEvent('auth-expired'))
        message = error.response?.data?.message || '登录已过期，请重新登录'
        if (router.currentRoute.value.path !== '/login') {
          router.push('/login').catch(() => {})
        }
      }
    } else if (!status) {
      message = '网络错误，请稍后重试'
    }

    ElMessage.error(message)
    return Promise.reject(markErrorHandled(error, message))
  }
)

export default request
