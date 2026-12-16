<template>
  <div class="account-panel">
    <div class="panel-head">
      <div>
        <h2 class="panel-title">账户资料</h2>
        <p class="panel-meta">当前登录账号的基本信息，展示自账号系统</p>
      </div>
    </div>

    <AsyncSection
      :loading="loading"
      :error="loadError"
      loading-label="正在加载账户资料"
      @retry="loadProfile"
    >
      <dl v-if="profile" class="profile-grid">
        <div class="profile-item">
          <dt>用户名</dt>
          <dd>{{ profile.username || '—' }}</dd>
        </div>
        <div class="profile-item">
          <dt>真实姓名</dt>
          <dd>{{ profile.realName || '未填写' }}</dd>
        </div>
        <div class="profile-item">
          <dt>手机号</dt>
          <dd class="numeric">{{ profile.phone || '未填写' }}</dd>
        </div>
        <div class="profile-item">
          <dt>邮箱</dt>
          <dd>{{ profile.email || '未填写' }}</dd>
        </div>
        <div class="profile-item">
          <dt>账户角色</dt>
          <dd>{{ roleLabel }}</dd>
        </div>
        <div class="profile-item">
          <dt>账号状态</dt>
          <dd>{{ statusLabel }}</dd>
        </div>
        <div class="profile-item">
          <dt>注册时间</dt>
          <dd class="numeric">{{ formatTime(profile.createdAt) }}</dd>
        </div>
      </dl>
      <p class="profile-note">如需修改手机号、邮箱等资料，请联系管理员在后台维护。</p>
    </AsyncSection>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { getUserInfo } from '@/api'
import { getResponseMessage } from '@/api/requestError'
import AsyncSection from '@/components/AsyncSection.vue'

const loading = ref(false)
const loadError = ref(null)
const profile = ref(null)

const roleLabel = computed(() => {
  if (profile.value?.role === 'ADMIN') return '管理员'
  if (profile.value?.role === 'USER') return '普通用户'
  return profile.value?.role || '—'
})

const statusLabel = computed(() => {
  if (profile.value?.status === 1) return '正常'
  if (profile.value?.status === 0) return '已禁用'
  return '—'
})

function formatTime(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 16)
}

async function loadProfile() {
  loading.value = true
  loadError.value = null
  try {
    const res = await getUserInfo()
    profile.value = res.data || null
  } catch (error) {
    loadError.value = new Error(getResponseMessage(error, '账户资料加载失败'))
  } finally {
    loading.value = false
  }
}

onMounted(loadProfile)
</script>

<style scoped>
.account-panel {
  min-width: 0;
}

.panel-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--space-4);
  padding-bottom: var(--space-4);
  margin-bottom: var(--space-5);
  border-bottom: 1px solid var(--color-line);
}

.panel-title {
  margin: 0;
  color: var(--color-ink);
  font-size: 16px;
  font-weight: 500;
  line-height: 1.4;
  letter-spacing: 0.04em;
}

.panel-meta {
  margin: 4px 0 0;
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.6;
  letter-spacing: 0.04em;
}

.profile-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 var(--space-8);
  margin: 0;
  border-top: 1px solid var(--color-line);
  background: var(--color-paper);
  padding: var(--space-2) var(--space-5);
}

.profile-item {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-4);
  padding: var(--space-4) 0;
  border-bottom: 1px solid var(--color-line);
}

.profile-item dt {
  flex-shrink: 0;
  color: var(--color-muted);
  font-size: 12px;
  letter-spacing: 0.08em;
}

.profile-item dd {
  margin: 0;
  color: var(--color-ink);
  font-size: 14px;
  text-align: right;
  word-break: break-all;
}

.profile-note {
  margin: var(--space-4) 0 0;
  color: var(--color-muted);
  font-size: 12px;
  line-height: 1.8;
}

@media (max-width: 720px) {
  .profile-grid {
    grid-template-columns: minmax(0, 1fr);
    padding-inline: var(--space-4);
  }
}
</style>
