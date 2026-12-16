import { defineStore } from 'pinia'
import { ref, watch } from 'vue'
import { useUserStore } from '@/store/user'

// 收藏按登录账号保存在浏览器本地；后续有后端收藏表时可在此替换为接口读写
const storageKey = userId => `spring_favorites_${userId ?? 'guest'}`

function readIds(userId) {
  try {
    const raw = localStorage.getItem(storageKey(userId))
    const parsed = raw ? JSON.parse(raw) : []
    if (!Array.isArray(parsed)) return []
    const ids = parsed.map(Number).filter(id => Number.isFinite(id) && id > 0)
    return [...new Set(ids)]
  } catch {
    return []
  }
}

export const useFavoritesStore = defineStore('favorites', () => {
  const userStore = useUserStore()
  const ids = ref(readIds(userStore.userId))

  function persist() {
    try {
      localStorage.setItem(storageKey(userStore.userId), JSON.stringify(ids.value))
    } catch {
      // 本地存储不可用时仅保留内存态，不影响当前会话浏览
    }
  }

  watch(() => userStore.userId, userId => {
    ids.value = readIds(userId)
  })
  watch(ids, persist, { deep: true })

  function isFavorite(id) {
    const numericId = Number(id)
    return Number.isFinite(numericId) && ids.value.includes(numericId)
  }

  function toggle(id) {
    const numericId = Number(id)
    if (!Number.isFinite(numericId) || numericId <= 0) return false
    if (ids.value.includes(numericId)) {
      ids.value = ids.value.filter(item => item !== numericId)
      return false
    }
    ids.value = [numericId, ...ids.value]
    return true
  }

  return { ids, isFavorite, toggle }
})
