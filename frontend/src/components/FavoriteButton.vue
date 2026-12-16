<template>
  <button
    type="button"
    class="favorite-button"
    :class="{ 'is-active': favorited }"
    :aria-pressed="favorited"
    :aria-label="favorited ? '取消收藏' : '收藏'"
    :title="favorited ? '取消收藏' : '收藏'"
    @click.stop.prevent="handleClick"
  >
    <svg
      class="favorite-icon"
      viewBox="0 0 24 24"
      aria-hidden="true"
      focusable="false"
    >
      <path
        d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"
      />
    </svg>
  </button>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import { useFavoritesStore } from '@/store/favorites'

const props = defineProps({
  equipmentId: {
    type: [Number, String],
    required: true
  }
})

const router = useRouter()
const userStore = useUserStore()
const favoritesStore = useFavoritesStore()

const favorited = computed(() => favoritesStore.isFavorite(props.equipmentId))

function handleClick() {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录后收藏器材')
    router.push('/login')
    return
  }
  const added = favoritesStore.toggle(props.equipmentId)
  ElMessage.success(added ? '已加入收藏' : '已取消收藏')
}
</script>

<style scoped>
.favorite-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  min-height: 28px;
  padding: 0;
  border: 0;
  border-radius: 0;
  background: transparent;
  color: var(--color-muted);
  line-height: 1;
  cursor: pointer;
  transition: color 240ms var(--ease);
}

.favorite-icon {
  display: block;
  width: 15px;
  height: 15px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.6;
  stroke-linecap: round;
  stroke-linejoin: round;
  transition: fill 240ms var(--ease), transform 240ms var(--ease);
}

.favorite-button:hover {
  color: var(--color-danger);
}

.favorite-button.is-active {
  color: var(--color-danger);
}

.favorite-button.is-active .favorite-icon {
  fill: currentColor;
  transform: scale(1.06);
}

.favorite-button:focus-visible {
  outline: 1px solid var(--color-ink);
  outline-offset: 2px;
}
</style>
