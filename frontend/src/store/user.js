import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login as loginApi, register as registerApi, getUserInfo as getUserInfoApi } from '@/api'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userId = ref(Number(localStorage.getItem('userId')) || null)
  const role = ref(localStorage.getItem('role') || 'USER')
  const username = ref(localStorage.getItem('username') || '')
  const realName = ref(localStorage.getItem('realName') || '')
  const userInfo = ref(null)

  const isLogin = computed(() => !!token.value)
  const isAdmin = computed(() => role.value === 'ADMIN')

  if (typeof window !== 'undefined') {
    window.addEventListener('auth-expired', logout)
  }

  async function login(loginForm) {
    const res = await loginApi(loginForm)
    const data = res.data
    token.value = data.token
    userId.value = data.userId
    role.value = data.role
    username.value = data.username
    realName.value = data.realName || ''
    localStorage.setItem('token', data.token)
    localStorage.setItem('userId', data.userId)
    localStorage.setItem('role', data.role)
    localStorage.setItem('username', data.username)
    localStorage.setItem('realName', data.realName || '')
    return data
  }

  async function register(registerForm) {
    return await registerApi(registerForm)
  }

  async function fetchUserInfo() {
    const res = await getUserInfoApi()
    userInfo.value = res.data
    return res.data
  }

  function logout() {
    token.value = ''
    userId.value = null
    role.value = 'USER'
    username.value = ''
    realName.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('userId')
    localStorage.removeItem('role')
    localStorage.removeItem('username')
    localStorage.removeItem('realName')
  }

  return { token, userId, role, username, realName, userInfo, isLogin, isAdmin, login, register, fetchUserInfo, logout }
})
