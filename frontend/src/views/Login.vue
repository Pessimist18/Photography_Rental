<template>
  <div class="login-page">
    <div class="login-letterbox" aria-hidden="true"></div>
    <div class="login-stage">
    <link
      rel="preload"
      :href="loginBackgroundDesktop"
      as="image"
      type="image/webp"
      fetchpriority="high"
      media="(min-width: 768px)"
    />
    <link
      rel="preload"
      :href="loginBackgroundMobile"
      as="image"
      type="image/webp"
      media="(max-width: 767px)"
    />
      <picture v-if="!backgroundFailed" class="login-media" aria-hidden="true">
      <source
        media="(max-width: 767px)"
        :srcset="loginBackgroundMobile"
        type="image/webp"
        width="1080"
        height="1920"
      />
      <img
        class="login-media-image"
        :src="loginBackgroundDesktop"
        alt=""
        aria-hidden="true"
        width="2400"
        height="1350"
        fetchpriority="high"
        decoding="async"
        @error="backgroundFailed = true"
      />
    </picture>
      <div v-if="!backgroundFailed" class="login-scrim" aria-hidden="true"></div>
      <div v-if="!backgroundFailed" class="login-film" aria-hidden="true"></div>

      <main class="login-panel">
      <span class="login-wordmark">SPRING</span>
      <p class="login-tagline">摄影器材与影像服务</p>

      <div v-if="!showRegister" class="login-form-block">
        <h1 class="form-title">登录</h1>
        <el-form ref="formRef" :model="form" :rules="rules" label-width="0">
          <el-form-item prop="username">
            <el-input
              v-model="form.username"
              aria-label="用户名"
              placeholder="用户名"
              autocomplete="username"
              :prefix-icon="User"
              size="large"
              @keyup.enter="handleLogin"
            />
          </el-form-item>
          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              aria-label="密码"
              placeholder="密码"
              autocomplete="current-password"
              :prefix-icon="Lock"
              size="large"
              show-password
              @keyup.enter="handleLogin"
            />
          </el-form-item>
          <el-button
            type="primary"
            size="large"
            :loading="loading"
            class="submit-btn"
            @click="handleLogin"
          >
            登录
          </el-button>
          <div class="form-footer">
            还没有账号？
            <el-link type="primary" underline="never" @click="showRegister = true">去注册</el-link>
          </div>
        </el-form>
      </div>

      <div v-else class="login-form-block">
        <h1 class="form-title">注册账号</h1>
        <el-form ref="regFormRef" :model="regForm" :rules="regRules" label-width="0">
          <el-form-item prop="username">
            <el-input
              v-model="regForm.username"
              aria-label="用户名"
              placeholder="用户名"
              autocomplete="new-username"
              :prefix-icon="User"
              size="large"
              @keyup.enter="handleRegister"
            />
          </el-form-item>
          <el-form-item prop="password">
            <el-input
              v-model="regForm.password"
              type="password"
              aria-label="密码"
              placeholder="密码"
              autocomplete="new-password"
              :prefix-icon="Lock"
              size="large"
              show-password
            />
          </el-form-item>
          <el-form-item prop="realName">
            <el-input
              v-model="regForm.realName"
              aria-label="真实姓名"
              placeholder="真实姓名"
              autocomplete="name"
              :prefix-icon="Avatar"
              size="large"
              @keyup.enter="handleRegister"
            />
          </el-form-item>
          <el-form-item prop="phone">
            <el-input
              v-model="regForm.phone"
              aria-label="手机号"
              placeholder="手机号"
              autocomplete="tel"
              :prefix-icon="Phone"
              size="large"
              @keyup.enter="handleRegister"
            />
          </el-form-item>
          <el-button
            type="primary"
            size="large"
            :loading="regLoading"
            class="submit-btn"
            @click="handleRegister"
          >
            注册
          </el-button>
          <div class="form-footer">
            已有账号？
            <el-link type="primary" underline="never" @click="showRegister = false">去登录</el-link>
          </div>
        </el-form>
      </div>
      </main>
    </div>
    <div class="login-letterbox" aria-hidden="true"></div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { Avatar, Lock, Phone, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import loginBackgroundDesktop from '@/assets/images/login/login--bg--winter--desktop.webp'
import loginBackgroundMobile from '@/assets/images/login/login--bg--winter--mobile.webp'

const router = useRouter()
const userStore = useUserStore()

const showRegister = ref(false)
const loading = ref(false)
const regLoading = ref(false)
const backgroundFailed = ref(false)

const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少6位', trigger: 'blur' }
  ]
}
const formRef = ref(null)

const regForm = reactive({ username: '', password: '', realName: '', phone: '' })
const regRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少6位', trigger: 'blur' }
  ],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }]
}
const regFormRef = ref(null)

async function handleLogin() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  userStore.logout()
  loading.value = true
  try {
    await userStore.login(form)
    ElMessage.success('登录成功')
    router.push('/home')
  } catch (e) {
    // axios拦截器已处理错误提示
  } finally {
    loading.value = false
  }
}

async function handleRegister() {
  const valid = await regFormRef.value.validate().catch(() => false)
  if (!valid) return
  regLoading.value = true
  try {
    await userStore.register(regForm)
    ElMessage.success('注册成功，请登录')
    showRegister.value = false
  } catch (e) {
    // axios拦截器已处理错误提示
  } finally {
    regLoading.value = false
  }
}
</script>

<style scoped>
.login-page {
  --login-letterbox-height: clamp(24px, 6vh, 72px);

  position: relative;
  height: 100dvh;
  display: grid;
  grid-template-rows: var(--login-letterbox-height) minmax(0, 1fr) var(--login-letterbox-height);
  background: var(--color-bg);
  isolation: isolate;
}

.login-letterbox {
  background: var(--color-bg);
}

.login-stage {
  position: relative;
  display: grid;
  place-items: center;
  overflow: hidden;
  isolation: isolate;
}

.login-stage::before,
.login-stage::after {
  content: "";
  position: absolute;
  top: 0;
  bottom: 0;
  left: 0;
  right: 0;
  z-index: 3;
  pointer-events: none;
}

.login-stage::before {
  background: radial-gradient(circle at center, transparent 58%, rgba(20, 20, 20, 0.10) 100%);
}

.login-stage::after {
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 240 240'%3E%3Cfilter id='login-grain'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.8' numOctaves='2' stitchTiles='stitch'/%3E%3CfeColorMatrix type='saturate' values='0'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23login-grain)'/%3E%3C/svg%3E");
  background-size: 240px 240px;
  opacity: 0.028;
}

.login-media {
  position: absolute;
  inset: 0;
  z-index: 1;
  pointer-events: none;
}

.login-media-image {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: 50% 58%;
}

.login-scrim {
  position: absolute;
  inset: 0;
  z-index: 2;
  background: rgba(20, 20, 20, 0.32);
}

.login-panel {
  position: relative;
  z-index: 4;
  width: min(440px, calc(100% - 40px));
  max-height: calc(100% - 24px);
  padding: 48px 40px;
  overflow-y: auto;
  overscroll-behavior: contain;
  background: rgba(247, 245, 240, 0.6);
  border: 1px solid rgba(20, 20, 20, 0.14);
  border-radius: 0;
  box-shadow: none;
  text-align: center;
}

.login-media,
.login-scrim,
.login-film {
  pointer-events: none;
}

.login-film {
  position: absolute;
  inset: 0;
  z-index: 3;
}

.login-wordmark {
  font-family: var(--font-display);
  font-size: 30px;
  font-weight: 600;
  letter-spacing: 0.18em;
  text-indent: 0.18em;
  color: var(--color-ink);
}

.login-tagline {
  margin: var(--space-2) 0 var(--space-12);
  color: var(--color-ink-soft);
  font-size: 11px;
  letter-spacing: 0.3em;
  text-indent: 0.3em;
  text-transform: uppercase;
}

.form-title {
  margin: 0 0 var(--space-6);
  color: var(--color-ink);
  font-size: 26px;
  font-weight: 400;
  text-align: center;
}

.login-form-block :deep(.el-form-item) {
  margin-bottom: 24px;
}

.login-form-block :deep(.el-form-item__error) {
  color: #8b3a32;
}

.login-form-block :deep(.el-input__wrapper) {
  height: 48px;
  padding: 0 15px;
  background-color: rgba(251, 250, 247, 0.85);
  border: 1px solid rgba(20, 20, 20, 0.14);
  border-radius: 0;
  box-shadow: none;
  transition: border-color 200ms ease, opacity 200ms ease;
}

.login-form-block :deep(.el-input__wrapper:hover) {
  border-color: rgba(20, 20, 20, 0.32);
  box-shadow: none;
}

.login-form-block :deep(.el-input__wrapper.is-focus) {
  border-color: var(--color-ink);
  box-shadow: none;
}

.login-form-block :deep(.el-input__inner) {
  height: calc(48px - 2px);
  color: var(--color-ink);
  caret-color: var(--color-ink);
  font-size: 15px;
}

.login-form-block :deep(.el-input__inner::placeholder),
.login-form-block :deep(.el-input__inner::-webkit-input-placeholder) {
  color: var(--color-ink-soft);
  opacity: 1;
}

.login-form-block :deep(.el-input__prefix),
.login-form-block :deep(.el-input__suffix),
.login-form-block :deep(.el-input__icon) {
  color: var(--color-ink);
}

.login-form-block :deep(.el-input__inner:-webkit-autofill),
.login-form-block :deep(.el-input__inner:-webkit-autofill:hover),
.login-form-block :deep(.el-input__inner:-webkit-autofill:focus) {
  -webkit-text-fill-color: var(--color-ink);
  -webkit-box-shadow: 0 0 0 1000px rgba(251, 250, 247, 0.85) inset;
  caret-color: var(--color-ink);
  transition: background-color 999999s ease-in-out 0s;
}

.submit-btn {
  width: 100%;
  height: 48px;
  margin-top: var(--space-2);
  background-color: var(--color-ink);
  border-color: var(--color-ink);
  font-size: 15px;
  letter-spacing: 0.12em;
  transition: opacity 200ms ease;
}

.submit-btn:hover,
.submit-btn:focus-visible {
  background-color: var(--color-ink);
  border-color: var(--color-ink);
  color: #fff;
  opacity: 0.88;
}

.form-footer {
  margin-top: var(--space-6);
  color: var(--color-ink-soft);
  font-size: 14px;
  text-align: center;
}

.form-footer :deep(.el-link) {
  color: var(--color-ink);
  text-decoration: underline;
  text-decoration-color: var(--color-ink);
  text-underline-offset: 4px;
  border-radius: 0;
}

.form-footer :deep(.el-link:hover) {
  color: var(--color-ink);
  opacity: 0.88;
}

@media (max-width: 767px) {
  .login-page {
    --login-letterbox-height: clamp(16px, 4vh, 32px);
  }

  .login-media-image {
    object-position: 50% 52%;
  }

  .login-panel {
    max-height: calc(100% - 16px);
    padding: 32px 24px;
  }

  .login-tagline {
    margin-bottom: var(--space-8);
  }

  .form-title {
    margin-bottom: var(--space-4);
  }

  .login-form-block :deep(.el-form-item) {
    margin-bottom: 16px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .login-form-block :deep(.el-input__wrapper),
  .submit-btn,
  .form-footer :deep(.el-link) {
    transition: none;
  }
}
</style>
