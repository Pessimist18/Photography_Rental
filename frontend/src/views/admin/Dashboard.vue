<template>
  <div v-loading="loading" class="admin-page">
    <el-row :gutter="20" class="stat-row">
      <el-col :xs="24" :sm="12" :md="6">
        <div class="stat-card">
          <div class="stat-icon">
            <el-icon :size="24"><Box /></el-icon>
          </div>
          <div>
            <div class="stat-value numeric">{{ data.totalEquipment }}</div>
            <div class="stat-label">器材总数</div>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <div class="stat-card">
          <div class="stat-icon">
            <el-icon :size="24"><Tickets /></el-icon>
          </div>
          <div>
            <div class="stat-value numeric">{{ data.totalOrders }}</div>
            <div class="stat-label">订单总数</div>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <div class="stat-card">
          <div class="stat-icon">
            <el-icon :size="24"><User /></el-icon>
          </div>
          <div>
            <div class="stat-value numeric">{{ data.totalUsers }}</div>
            <div class="stat-label">用户总数</div>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <div class="stat-card">
          <div class="stat-icon">
            <el-icon :size="24"><Clock /></el-icon>
          </div>
          <div>
            <div class="stat-value numeric">{{ data.pendingOrders }}</div>
            <div class="stat-label">待审核订单</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="shortcut-row">
      <el-col :xs="24" :sm="12">
        <div class="shortcut-card" @click="$router.push('/admin/equipment')">
          <div class="shortcut-icon">
            <el-icon :size="24"><Camera /></el-icon>
          </div>
          <div class="shortcut-text">
            <div class="shortcut-title">器材管理</div>
            <div class="shortcut-desc">查看、上架/下架器材</div>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :sm="12">
        <div class="shortcut-card" @click="$router.push('/admin/orders')">
          <div class="shortcut-icon">
            <el-icon :size="24"><Document /></el-icon>
          </div>
          <div class="shortcut-text">
            <div class="shortcut-title">订单管理</div>
            <div class="shortcut-desc">审批、查看全部订单</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <div class="table-card">
      <div class="table-header">
        <span class="card-title">订单列表</span>
      </div>
      <el-table :data="data.recentOrders" border stripe class="admin-table">
        <el-table-column label="类型" min-width="90">
          <template #default="{ row }">{{ getOrderResourceTypesText(row) }}</template>
        </el-table-column>
        <el-table-column label="名称" min-width="180">
          <template #default="{ row }">{{ getOrderResourceNamesText(row) }}</template>
        </el-table-column>
        <el-table-column prop="userId" label="用户ID" min-width="80" />
        <el-table-column prop="actualAmount" label="含押金应付" min-width="120">
          <template #default="{ row }">¥{{ row.actualAmount }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" min-width="100">
          <template #default="{ row }">
            <StatusTag :status="row.status" />
          </template>
        </el-table-column>
        <el-table-column prop="startTime" label="开始时间" min-width="160">
          <template #default="{ row }">{{ row.startTime?.slice(0,16) }}</template>
        </el-table-column>
        <el-table-column prop="endTime" label="结束时间" min-width="160">
          <template #default="{ row }">{{ row.endTime?.slice(0,16) }}</template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Box, Camera, Clock, Document, Tickets, User } from '@element-plus/icons-vue'
import { getDashboard } from '@/api'
import StatusTag from '@/components/StatusTag.vue'
import { getOrderResourceNamesText, getOrderResourceTypesText } from '@/utils/orderRules'

const loading = ref(true)
const data = ref({ totalEquipment: 0, totalOrders: 0, totalUsers: 0, pendingOrders: 0, recentOrders: [] })

onMounted(async () => {
  const res = await getDashboard()
  data.value = res.data
  loading.value = false
})
</script>

<style scoped>
.stat-row {
  margin-bottom: var(--space-5);
}

.stat-card {
  height: 100%;
  background: var(--color-surface);
  border: var(--border-width) solid var(--color-border);
  border-radius: var(--radius-md);
  padding: var(--space-5);
  display: flex;
  align-items: center;
  gap: var(--space-4);
}

.stat-icon {
  width: 52px;
  height: 52px;
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--color-primary-soft);
  color: var(--color-primary);
  flex-shrink: 0;
}

.stat-value {
  font-size: var(--text-2xl);
  font-weight: 700;
  color: var(--color-text);
}

.stat-label {
  font-size: var(--text-sm);
  color: var(--color-text-secondary);
  margin-top: var(--space-1);
}

.shortcut-row {
  margin-bottom: var(--space-5);
}

.shortcut-card {
  height: 100%;
  background: var(--color-surface);
  border: var(--border-width) solid var(--color-border);
  border-radius: var(--radius-md);
  padding: var(--space-5);
  display: flex;
  align-items: center;
  gap: var(--space-4);
  cursor: pointer;
  transition: border-color 0.2s ease, background-color 0.2s ease;
}

.shortcut-card:hover {
  border-color: var(--color-accent);
  background: var(--color-primary-soft);
}

.shortcut-icon {
  width: 52px;
  height: 52px;
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--color-primary-soft);
  color: var(--color-primary);
  flex-shrink: 0;
}

.shortcut-title {
  font-size: var(--text-md);
  font-weight: 600;
  color: var(--color-text);
}

.shortcut-desc {
  font-size: var(--text-sm);
  color: var(--color-text-secondary);
  margin-top: var(--space-1);
}

.table-header {
  padding: var(--space-4) var(--space-5);
  border-bottom: var(--border-width) solid var(--color-border);
}

.card-title {
  font-size: var(--text-md);
  font-weight: 600;
  color: var(--color-text);
}
</style>
