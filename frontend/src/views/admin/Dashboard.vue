<template>
  <div v-loading="loading" class="page-container">
    <!-- 统计卡片 -->
    <el-row :gutter="20" class="stat-row">
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-icon" style="background:rgba(59,130,246,0.15)">
            <span>📦</span>
          </div>
          <div class="stat-value">{{ data.totalEquipment }}</div>
          <div class="stat-label">器材总数</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-icon" style="background:rgba(34,197,94,0.15)">
            <span>📋</span>
          </div>
          <div class="stat-value">{{ data.totalOrders }}</div>
          <div class="stat-label">订单总数</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-icon" style="background:rgba(168,85,247,0.15)">
            <span>👥</span>
          </div>
          <div class="stat-value">{{ data.totalUsers }}</div>
          <div class="stat-label">用户总数</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-icon" style="background:rgba(245,158,11,0.15)">
            <span>⏳</span>
          </div>
          <div class="stat-value">{{ pendingCount }}</div>
          <div class="stat-label">待审核订单</div>
        </div>
      </el-col>
    </el-row>

    <!-- 快捷入口 -->
    <el-row :gutter="20" class="shortcut-row">
      <el-col :span="12">
        <div class="shortcut-card" @click="$router.push('/admin/equipment')">
          <div class="shortcut-icon" style="background:rgba(59,130,246,0.15)">📷</div>
          <div class="shortcut-text">
            <div class="shortcut-title">器材管理</div>
            <div class="shortcut-desc">查看、上架/下架器材</div>
          </div>
        </div>
      </el-col>
      <el-col :span="12">
        <div class="shortcut-card" @click="$router.push('/admin/orders')">
          <div class="shortcut-icon" style="background:rgba(34,197,94,0.15)">📝</div>
          <div class="shortcut-text">
            <div class="shortcut-title">订单管理</div>
            <div class="shortcut-desc">审批、查看全部订单</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 最近订单 -->
    <el-card class="recent-card" shadow="never">
      <template #header>
        <span class="card-title">最近订单</span>
      </template>
      <el-table :data="data.recentOrders" border stripe>
        <el-table-column prop="orderNo" label="订单号" min-width="200">
          <template #default="{ row }">
            {{ row.orderNo || '#' + row.id }}
          </template>
        </el-table-column>
        <el-table-column prop="userId" label="用户ID" min-width="80" />
        <el-table-column prop="actualAmount" label="实付" min-width="100">
          <template #default="{ row }">¥{{ row.actualAmount }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" min-width="100">
          <template #default="{ row }">
            <el-tag :type="{ PENDING:'warning',PAID:'primary',RENTING:'info',COMPLETED:'success',CANCELLED:'danger' }[row.status]">
              {{ statusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="startTime" label="开始时间" min-width="160">
          <template #default="{ row }">{{ row.startTime?.slice(0,16) }}</template>
        </el-table-column>
        <el-table-column prop="endTime" label="结束时间" min-width="160">
          <template #default="{ row }">{{ row.endTime?.slice(0,16) }}</template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getDashboard } from '@/api'

const loading = ref(true)
const data = ref({ totalEquipment: 0, totalOrders: 0, totalUsers: 0, recentOrders: [] })

const pendingCount = computed(() =>
  (data.value.recentOrders || []).filter(o => o.status === 'PENDING').length
)

function statusText(status) {
  const map = { PENDING: '待审核', PAID: '已支付', RENTING: '租赁中', COMPLETED: '已完成', CANCELLED: '已取消' }
  return map[status] || status
}

onMounted(async () => {
  const res = await getDashboard()
  data.value = res.data
  loading.value = false
})
</script>

<style scoped>
.page-container {
  padding: 30px;
  max-width: 1400px;
  margin: 0 auto;
}

.stat-row {
  margin-bottom: 20px;
}

.stat-card {
  background: rgba(255,255,255,0.05);
  border: 1px solid rgba(255,255,255,0.08);
  border-radius: 12px;
  padding: 24px;
  display: flex;
  align-items: center;
  gap: 16px;
}

.stat-icon {
  width: 52px;
  height: 52px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  flex-shrink: 0;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  color: #fff;
}

.stat-label {
  font-size: 13px;
  color: rgba(255,255,255,0.5);
  margin-top: 4px;
}

.shortcut-row {
  margin-bottom: 20px;
}

.shortcut-card {
  background: rgba(255,255,255,0.05);
  border: 1px solid rgba(255,255,255,0.08);
  border-radius: 12px;
  padding: 24px;
  display: flex;
  align-items: center;
  gap: 16px;
  cursor: pointer;
  transition: all 0.2s;
}

.shortcut-card:hover {
  border-color: #3b82f6;
  background: rgba(59,130,246,0.08);
}

.shortcut-icon {
  width: 52px;
  height: 52px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  flex-shrink: 0;
}

.shortcut-title {
  font-size: 16px;
  font-weight: 600;
  color: #fff;
}

.shortcut-desc {
  font-size: 13px;
  color: rgba(255,255,255,0.5);
  margin-top: 4px;
}

.recent-card {
  background: rgba(255,255,255,0.05) !important;
  border: 1px solid rgba(255,255,255,0.08) !important;
}

:deep(.el-card__header) {
  border-bottom: 1px solid rgba(255,255,255,0.08);
  padding: 16px 20px;
}

.card-title {
  font-size: 16px;
  font-weight: 600;
  color: #fff;
}

:deep(.el-table) {
  background: transparent !important;
  --el-table-tr-bg-color: transparent;
  --el-table-header-bg-color: rgba(255,255,255,0.05);
  --el-table-border-color: rgba(255,255,255,0.08);
}

:deep(.el-table th.el-table__cell) {
  background: rgba(255,255,255,0.05) !important;
  color: rgba(255,255,255,0.7) !important;
}

:deep(.el-table td.el-table__cell) {
  background: transparent !important;
  color: rgba(255,255,255,0.8) !important;
}

:deep(.el-table .el-table__row) {
  background: transparent !important;
}

:deep(.el-table--striped .el-table__row:nth-child(even)) {
  background: rgba(255,255,255,0.02) !important;
}

:deep(.el-table th.el-table__cell:first-child),
:deep(.el-table td.el-table__cell:first-child) {
  padding-left: 0 !important;
}
</style>
