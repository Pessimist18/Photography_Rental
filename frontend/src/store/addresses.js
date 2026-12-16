import { defineStore } from 'pinia'
import { ref, watch } from 'vue'
import { useUserStore } from '@/store/user'

// 收货地址簿按登录账号保存在浏览器本地；后续有后端地址表时可在此替换为接口读写
const storageKey = userId => `spring_addresses_${userId ?? 'guest'}`

function readAddresses(userId) {
  try {
    const raw = localStorage.getItem(storageKey(userId))
    const parsed = raw ? JSON.parse(raw) : []
    if (!Array.isArray(parsed)) return []
    return parsed.filter(item => item && typeof item === 'object' && item.id && item.recipient)
  } catch {
    return []
  }
}

// 保证列表非空时恰好有一个默认地址（没有默认时取第一个）
function normalize(list) {
  let defaultFound = false
  const next = list.map(item => {
    if (item.isDefault && !defaultFound) {
      defaultFound = true
      return { ...item, isDefault: true }
    }
    return { ...item, isDefault: false }
  })
  if (next.length && !defaultFound) {
    next[0] = { ...next[0], isDefault: true }
  }
  return next
}

export const useAddressesStore = defineStore('addresses', () => {
  const userStore = useUserStore()
  const list = ref(normalize(readAddresses(userStore.userId)))

  function persist() {
    try {
      localStorage.setItem(storageKey(userStore.userId), JSON.stringify(list.value))
    } catch {
      // 本地存储不可用时仅保留内存态
    }
  }

  watch(() => userStore.userId, userId => {
    list.value = normalize(readAddresses(userId))
  })
  watch(list, persist, { deep: true })

  function add(payload) {
    const isDefault = Boolean(payload.isDefault) || list.value.length === 0
    const item = {
      id: `${Date.now()}-${Math.floor(Math.random() * 1000)}`,
      recipient: payload.recipient,
      phone: payload.phone,
      region: payload.region,
      detail: payload.detail,
      isDefault
    }
    const base = isDefault ? list.value.map(address => ({ ...address, isDefault: false })) : list.value
    list.value = normalize([...base, item])
  }

  function update(id, payload) {
    const next = list.value.map(address => {
      if (address.id === id) {
        return { ...address, ...payload, id: address.id }
      }
      return payload.isDefault ? { ...address, isDefault: false } : address
    })
    list.value = normalize(next)
  }

  function remove(id) {
    list.value = normalize(list.value.filter(address => address.id !== id))
  }

  function setDefault(id) {
    list.value = normalize(list.value.map(address => ({
      ...address,
      isDefault: address.id === id
    })))
  }

  return { list, add, update, remove, setDefault }
})
