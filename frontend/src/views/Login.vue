<template>
  <div class="login-page">
    <div class="login-left">
      <div class="brand">
        <span class="brand-icon">📷</span>
        <span class="brand-name">Spring摄影租赁</span>
      </div>
      <p class="brand-slogan">专业器材 · 实惠价格 · 便捷预约</p>
    </div>

    <div class="login-right">
      <div class="login-box">
        <!-- 登录表单 -->
        <div v-if="!showRegister">
          <h2 class="form-title">登录</h2>
          <el-form ref="formRef" :model="form" :rules="rules" label-width="0">
            <el-form-item prop="username">
              <el-input
                v-model="form.username"
                placeholder="用户名"
                prefix-icon="User"
                size="large"
                class="input-field"
              />
            </el-form-item>
            <el-form-item prop="password">
              <el-input
                v-model="form.password"
                type="password"
                placeholder="密码"
                prefix-icon="Lock"
                size="large"
                show-password
                class="input-field"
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
              <el-link type="primary" @click="showRegister = true">去注册</el-link>
            </div>
          </el-form>
        </div>

        <!-- 注册表单 -->
        <div v-else>
          <h2 class="form-title">注册账号</h2>
          <el-form ref="regFormRef" :model="regForm" :rules="regRules" label-width="0">
            <el-form-item prop="username">
              <el-input
                v-model="regForm.username"
                placeholder="用户名"
                prefix-icon="User"
                size="large"
                class="input-field"
              />
            </el-form-item>
            <el-form-item prop="password">
              <el-input
                v-model="regForm.password"
                type="password"
                placeholder="密码"
                prefix-icon="Lock"
                size="large"
                show-password
                class="input-field"
              />
            </el-form-item>
            <el-form-item prop="realName">
              <el-input
                v-model="regForm.realName"
                placeholder="真实姓名"
                prefix-icon="Avatar"
                size="large"
                class="input-field"
              />
            </el-form-item>
            <el-form-item prop="phone">
              <el-input
                v-model="regForm.phone"
                placeholder="手机号"
                prefix-icon="Phone"
                size="large"
                class="input-field"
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
              <el-link type="primary" @click="showRegister = false">去登录</el-link>
            </div>
          </el-form>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { ElMessage } from 'element-plus'

const router = useRouter()
const userStore = useUserStore()

const showRegister = ref(false)
const loading = ref(false)
const regLoading = ref(false)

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
/* 全页面布局 */
.login-page {
  display: flex;
  height: 100vh;
  overflow: hidden;
}

/* 左侧品牌区 */
.login-left {
  flex: 1;
  background: linear-gradient(135deg, #0f172a 0%, #1e3a5f 60%, #0f172a 100%);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 20px;
  color: #fff;
}

.brand {
  display: flex;
  align-items: center;
  gap: 14px;
}

.brand-icon {
  font-size: 48px;
}

.brand-name {
  font-size: 32px;
  font-weight: 800;
  letter-spacing: 2px;
}

.brand-slogan {
  font-size: 16px;
  color: rgba(255,255,255,0.6);
  letter-spacing: 4px;
}

/* 右侧登录区 */
.login-right {
  width: 480px;
  background: #0f172a;
  display: flex;
  align-items: center;
  justify-content: center;
}

.login-box {
  width: 360px;
}

.form-title {
  font-size: 26px;
  font-weight: 700;
  color: #fff;
  text-align: center;
  margin-bottom: 32px;
}

.input-field {
  margin-bottom: 20px;
}

:deep(.el-input__wrapper) {
  background: rgba(255,255,255,0.06) !important;
  border-color: rgba(255,255,255,0.15) !important;
  box-shadow: none !important;
}

:deep(.el-input__wrapper:hover),
:deep(.el-input__wrapper.is-focus) {
  border-color: #3b82f6 !important;
}

:deep(.el-input__inner) {
  color: #fff !important;
}

.submit-btn {
  width: 100%;
  margin-top: 8px;
  background: #3b82f6;
  border-color: #3b82f6;
  height: 48px;
  font-size: 16px;
  border-radius: 8px;
}

.submit-btn:hover {
  background: #2563eb;
  border-color: #2563eb;
}

.form-footer {
  text-align: center;
  margin-top: 20px;
  color: rgba(255,255,255,0.5);
  font-size: 14px;
}
</style>
