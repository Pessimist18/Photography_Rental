<template>
  <div v-loading="loading" class="page-container">
    <el-card class="detail-card" shadow="never">
      <el-row :gutter="40">
        <!-- 左侧图片 -->
        <el-col :span="10">
          <div class="img-wrapper">
            <el-image
              v-if="equipment.images && getImageUrl(equipment.images)"
              :src="getImageUrl(equipment.images)"
              fit="cover"
              style="width:100%;height:400px;border-radius:12px"
            />
            <div v-else class="img-placeholder-large">📷</div>
          </div>
        </el-col>

        <!-- 右侧信息 -->
        <el-col :span="14">
          <div class="detail-info">
            <h1 class="equip-title">{{ equipment.name }}</h1>
            <p class="equip-brand">{{ equipment.brand }} · {{ equipment.model }}</p>

            <div class="price-row">
              <span class="price">¥{{ equipment.dailyPrice }}</span>
              <span class="price-unit">/天</span>
            </div>

            <div class="deposit-row">
              <span class="label">押金：</span>
              <span class="value">¥{{ equipment.deposit }}</span>
            </div>

            <div class="stock-row">
              <span class="label">可用库存：</span>
              <el-tag :type="equipment.availableStock > 0 ? 'success' : 'danger'">
                {{ equipment.availableStock }} 台
              </el-tag>
            </div>

            <div class="desc-row">
              <span class="label">器材描述：</span>
              <p class="desc">{{ equipment.description || '暂无描述' }}</p>
            </div>

            <el-divider />

            <!-- 预约表单 -->
            <h3 class="form-title">预约租赁</h3>
            <el-form :model="form" label-width="90px" class="rent-form">
              <el-form-item label="开始时间">
                <el-date-picker
                  v-model="form.startTime"
                  type="datetime"
                  placeholder="选择开始时间"
                  style="width:100%"
                  format="YYYY-MM-DD HH:mm"
                  value-format="YYYY-MM-DD HH:mm:ss"
                />
              </el-form-item>
              <el-form-item label="结束时间">
                <el-date-picker
                  v-model="form.endTime"
                  type="datetime"
                  placeholder="选择结束时间"
                  style="width:100%"
                  format="YYYY-MM-DD HH:mm"
                  value-format="YYYY-MM-DD HH:mm:ss"
                />
              </el-form-item>
              <el-form-item label="数量">
                <el-input-number
                  v-model="form.quantity"
                  :min="1"
                  :max="equipment.availableStock"
                  style="width:120px"
                />
              </el-form-item>
              <el-form-item label="备注">
                <el-input
                  v-model="form.remark"
                  type="textarea"
                  placeholder="选填"
                  :rows="2"
                />
              </el-form-item>
              <el-form-item>
                <el-button
                  type="primary"
                  :loading="submitting"
                  size="large"
                  @click="handleCreateOrder"
                >
                  立即预约
                </el-button>
              </el-form-item>
            </el-form>
          </div>
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { getEquipmentDetail, createOrder } from '@/api'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const router = useRouter()
const route = useRoute()
const loading = ref(true)
const submitting = ref(false)
const equipment = ref({})

const form = reactive({
  startTime: null,
  endTime: null,
  quantity: 1,
  remark: ''
})

function getImageUrl(images) {
  if (!images) return ''
  try {
    const urls = JSON.parse(images)
    return urls && urls[0] ? urls[0] : ''
  } catch {
    return ''
  }
}

async function handleCreateOrder() {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录后再预约')
    router.push('/login')
    return
  }
  if (!form.startTime || !form.endTime) {
    ElMessage.warning('请选择租赁时间')
    return
  }
  if (form.startTime >= form.endTime) {
    ElMessage.warning('开始时间必须早于结束时间')
    return
  }
  submitting.value = true
  try {
    await createOrder({
      startTime: form.startTime,
      endTime: form.endTime,
      remark: form.remark,
      items: [{
        resourceType: 'EQUIPMENT',
        resourceId: equipment.value.id,
        quantity: form.quantity
      }]
    })
    ElMessage.success('预约成功！')
    router.push('/orders')
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '预约失败，请重试')
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  try {
    const res = await getEquipmentDetail(route.params.id)
    equipment.value = res.data || {}
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '器材信息加载失败')
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.page-container {
  padding: 30px 40px;
  max-width: 1200px;
  margin: 0 auto;
}

.detail-card {
  background: rgba(255,255,255,0.05) !important;
  border: 1px solid rgba(255,255,255,0.08) !important;
}

:deep(.el-card__body) {
  padding: 30px;
}

.img-wrapper {
  border-radius: 12px;
  overflow: hidden;
}

.img-placeholder-large {
  width: 100%;
  height: 400px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255,255,255,0.05);
  border-radius: 12px;
  font-size: 80px;
}

.detail-info {
  padding: 10px 0;
}

.equip-title {
  font-size: 28px;
  font-weight: 700;
  color: #fff;
  margin: 0 0 8px 0;
}

.equip-brand {
  color: rgba(255,255,255,0.5);
  font-size: 14px;
  margin-bottom: 20px;
}

.price-row {
  display: flex;
  align-items: baseline;
  margin-bottom: 12px;
}

.price {
  font-size: 36px;
  font-weight: 700;
  color: #f59e0b;
}

.price-unit {
  color: rgba(255,255,255,0.5);
  font-size: 14px;
  margin-left: 4px;
}

.deposit-row,
.stock-row,
.desc-row {
  display: flex;
  align-items: flex-start;
  margin-bottom: 12px;
  color: rgba(255,255,255,0.7);
  font-size: 14px;
}

.deposit-row .label,
.stock-row .label,
.desc-row .label {
  color: rgba(255,255,255,0.5);
  min-width: 80px;
}

.deposit-row .value {
  color: #fff;
  font-weight: 600;
}

.desc {
  margin: 0;
  color: rgba(255,255,255,0.6);
  line-height: 1.6;
}

.form-title {
  font-size: 18px;
  font-weight: 600;
  color: #fff;
  margin: 24px 0 16px;
}

:deep(.el-divider) {
  border-color: rgba(255,255,255,0.1);
  margin: 20px 0;
}

:deep(.el-form-item__label) {
  color: rgba(255,255,255,0.7);
}

:deep(.el-button--primary) {
  background: #3b82f6;
  border-color: #3b82f6;
}

:deep(.el-button--primary:hover) {
  background: #2563eb;
  border-color: #2563eb;
}
</style>
