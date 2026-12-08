<template>
  <div v-loading="loading" class="page-container">
    <el-row :gutter="20" v-if="!loading">
      <el-col :span="16">
        <el-card class="dark-card">
          <template #header><span class="card-title">近7天租金收入趋势</span></template>
          <div v-if="revenueRaw.length > 0" ref="revenueChartRef" style="height:300px"></div>
          <el-empty v-else description="暂无收入数据" :image-size="80" />
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card class="dark-card">
          <template #header><span class="card-title">订单状态分布</span></template>
          <div v-if="statusRaw.length > 0" ref="statusChartRef" style="height:300px"></div>
          <el-empty v-else description="暂无订单数据" :image-size="80" />
        </el-card>
      </el-col>
    </el-row>
    <el-row :gutter="20" style="margin-top:20px" v-if="!loading">
      <el-col :span="12">
        <el-card class="dark-card">
          <template #header><span class="card-title">器材租赁统计</span></template>
          <div v-if="hotRaw.length > 0" ref="equipmentChartRef" style="height:260px"></div>
          <el-empty v-else description="暂无租赁记录" :image-size="80" />
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card class="dark-card">
          <template #header><span class="card-title">热门器材 Top5</span></template>
          <el-table v-if="hotRaw.length > 0" :data="hotList" size="small" class="dark-table">
            <el-table-column type="index" label="排名" width="50" align="center" />
            <el-table-column prop="equipment_name" label="器材名称" />
            <el-table-column prop="total_rent" label="次数" width="80" align="center" />
          </el-table>
          <el-empty v-else description="暂无数据" :image-size="80" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { getCharts } from '@/api'

const loading = ref(true)
const revenueRaw = ref([])
const statusRaw = ref([])
const hotRaw = ref([])
const hotList = ref([])

const revenueChartRef = ref(null)
const statusChartRef = ref(null)
const equipmentChartRef = ref(null)

let revenueChart = null
let statusChart = null
let equipmentChart = null

const textColor = 'rgba(255,255,255,0.7)'
const splitLineColor = 'rgba(255,255,255,0.08)'

function initCharts() {
  if (revenueChartRef.value) revenueChart = echarts.init(revenueChartRef.value)
  if (statusChartRef.value) statusChart = echarts.init(statusChartRef.value)
  if (equipmentChartRef.value) equipmentChart = echarts.init(equipmentChartRef.value)
}

function renderCharts(trend, status, hot) {
  const sn = {PENDING:'待审核',PAID:'已支付',RENTING:'租赁中',COMPLETED:'已完成',CANCELLED:'已取消',OVERDUE:'已逾期'}
  const sc = {PENDING:'#909399',PAID:'#409eff',RENTING:'#e6a23c',COMPLETED:'#67c23a',CANCELLED:'#f56c6c',OVERDUE:'#f97316'}

  const tooltipBase = {
    backgroundColor: 'rgba(15,23,42,0.92)',
    borderColor: 'rgba(255,255,255,0.1)',
    textStyle: { color: '#fff', fontSize: 13 },
    padding: [8, 12]
  }

  if (revenueChart) {
    revenueChart.setOption({
      backgroundColor: 'transparent',
      tooltip: { ...tooltipBase, trigger: 'axis' },
      grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
      xAxis: {
        type: 'category',
        data: trend.map(x => x.date),
        axisLine: { lineStyle: { color: 'rgba(255,255,255,0.15)' } },
        axisLabel: { color: textColor },
        splitLine: { show: false }
      },
      yAxis: {
        type: 'value',
        axisLine: { show: false },
        axisLabel: { color: textColor },
        splitLine: { lineStyle: { color: splitLineColor } }
      },
      series: [{
        type: 'line',
        smooth: true,
        areaStyle: { color: 'rgba(59,130,246,0.15)' },
        lineStyle: { color: '#3b82f6' },
        itemStyle: { color: '#3b82f6' },
        data: trend.map(x => Number(x.revenue) || 0)
      }]
    }, true)
  }
  if (statusChart) {
    statusChart.setOption({
      backgroundColor: 'transparent',
      tooltip: { ...tooltipBase, trigger: 'item' },
      legend: { bottom: '5%', textStyle: { color: textColor } },
      series: [{
        type: 'pie',
        radius: ['40%', '70%'],
        avoidLabelOverlap: false,
        label: { show: false },
        emphasis: { label: { show: false } },
        data: status.map(x => ({
          name: sn[x.status] || x.status,
          value: Number(x.count) || 0,
          itemStyle: { color: sc[x.status] || '#409eff' }
        }))
      }]
    }, true)
  }
  if (equipmentChart) {
    equipmentChart.setOption({
      backgroundColor: 'transparent',
      tooltip: { ...tooltipBase, trigger: 'axis' },
      grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
      xAxis: {
        type: 'category',
        data: hot.map(x => x.equipment_name),
        axisLine: { lineStyle: { color: 'rgba(255,255,255,0.15)' } },
        axisLabel: { color: textColor, rotate: 0, fontSize: 11 }
      },
      yAxis: {
        type: 'value',
        axisLine: { show: false },
        axisLabel: { color: textColor },
        splitLine: { lineStyle: { color: splitLineColor } }
      },
      series: [{
        type: 'bar',
        barWidth: '40%',
        itemStyle: { color: '#3b82f6', borderRadius: [4, 4, 0, 0] },
        data: hot.map(x => Number(x.total_rent) || 0)
      }]
    }, true)
  }
}

onMounted(async () => {
  try {
    const res = await getCharts()
    const d = res.data || {}
    const trend = d.revenueTrend || []
    const status = d.orderStatus || []
    const hot = d.hotEquipment || []

    revenueRaw.value = trend
    statusRaw.value = status
    hotRaw.value = hot
    hotList.value = hot
  } catch(e) {
    console.error('图表加载失败', e)
  } finally {
    loading.value = false
    await nextTick()
    initCharts()
    renderCharts(revenueRaw.value, statusRaw.value, hotRaw.value)
  }
})

onUnmounted(() => {
  revenueChart?.dispose()
  statusChart?.dispose()
  equipmentChart?.dispose()
})
</script>

<style scoped>
.page-container {
  padding: 24px;
  max-width: 1400px;
  margin: 0 auto;
}

.dark-card {
  background: rgba(255,255,255,0.05) !important;
  border: 1px solid rgba(255,255,255,0.08) !important;
  border-radius: 12px;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
  color: #fff !important;
}

:deep(.el-card__header) {
  border-bottom: 1px solid rgba(255,255,255,0.08) !important;
  padding: 16px 20px;
  background: transparent !important;
}

:deep(.el-card__body) {
  padding: 16px 20px;
}

/* ── 热门器材 Top5 表格 ── */
.dark-table {
  width: 100%;
}

.dark-table :deep(.el-table) {
  background: rgba(15, 23, 42, 0.95) !important;
  border: 1px solid rgba(255,255,255,0.08) !important;
  border-radius: 8px;
  overflow: hidden;
  --el-table-border-color: rgba(255,255,255,0.06) !important;
  --el-table-header-bg-color: rgba(15, 23, 42, 0.95) !important;
  --el-table-bg-color: rgba(15, 23, 42, 0.95) !important;
  --el-table-tr-bg-color: rgba(15, 23, 42, 0.95) !important;
  --el-table-expanded-cell-bg-color: rgba(15, 23, 42, 0.95) !important;
}

.dark-table :deep(.el-table__header-wrapper) {
  background: rgba(15, 23, 42, 0.95) !important;
}

.dark-table :deep(.el-table__header-wrapper table) {
  background: rgba(15, 23, 42, 0.95) !important;
}

.dark-table :deep(.el-table__header-wrapper th.el-table__cell) {
  background: rgba(15, 23, 42, 0.95) !important;
  color: rgba(255, 255, 255, 0.9) !important;
  border-color: rgba(255, 255, 255, 0.06) !important;
  font-weight: 600;
}

.dark-table :deep(.el-table__body-wrapper) {
  background: rgba(15, 23, 42, 0.95) !important;
}

.dark-table :deep(.el-table__body-wrapper table) {
  background: rgba(15, 23, 42, 0.95) !important;
}

.dark-table :deep(.el-table__body-wrapper .el-table__row) {
  background: rgba(15, 23, 42, 0.95) !important;
}

.dark-table :deep(.el-table__body-wrapper td.el-table__cell) {
  background: rgba(15, 23, 42, 0.95) !important;
  color: rgba(255, 255, 255, 0.8) !important;
  border-color: rgba(255, 255, 255, 0.06) !important;
}

.dark-table :deep(.el-table__body-wrapper .cell) {
  color: rgba(255, 255, 255, 0.8) !important;
}

.dark-table :deep(.el-table--striped .el-table__body-wrapper .el-table__row:nth-child(even)) {
  background: rgba(255, 255, 255, 0.04) !important;
}

.dark-table :deep(.el-table__fixed-right-patch) {
  background: rgba(15, 23, 42, 0.95) !important;
}

.dark-table :deep(.el-table__inner-wrapper) {
  background: rgba(15, 23, 42, 0.95) !important;
}
</style>
