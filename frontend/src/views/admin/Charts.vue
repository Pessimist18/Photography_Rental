<template>
  <div v-loading="loading" class="admin-page">
    <el-row :gutter="20" v-if="!loading">
      <el-col :xs="24" :md="16">
        <el-card class="chart-card" shadow="never">
          <template #header>
            <span class="card-title">近7天创建且已完成订单的租金及服务费（扣优惠，不含押金）</span>
          </template>
          <div v-if="revenueRaw.length > 0" ref="revenueChartRef" style="height:300px"></div>
          <el-empty v-else description="暂无已完成订单数据" :image-size="80" />
        </el-card>
      </el-col>
      <el-col :xs="24" :md="8">
        <el-card class="chart-card" shadow="never">
          <template #header><span class="card-title">订单状态分布</span></template>
          <div v-if="statusRaw.length > 0" ref="statusChartRef" style="height:300px"></div>
          <el-empty v-else description="暂无订单数据" :image-size="80" />
        </el-card>
      </el-col>
    </el-row>
    <el-row :gutter="20" class="second-row" v-if="!loading">
      <el-col :xs="24" :md="12">
        <el-card class="chart-card" shadow="never">
          <template #header><span class="card-title">器材租赁统计</span></template>
          <div v-if="hotRaw.length > 0" ref="equipmentChartRef" style="height:260px"></div>
          <el-empty v-else description="暂无租赁记录" :image-size="80" />
        </el-card>
      </el-col>
      <el-col :xs="24" :md="12">
        <el-card class="chart-card" shadow="never">
          <template #header><span class="card-title">热门器材 Top5</span></template>
          <el-table v-if="hotRaw.length > 0" :data="hotList" size="small" class="admin-table">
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
// 按需引入 echarts：仅注册本页实际使用的图表与组件，避免打进整包（约 1.1MB -> 300KB 以内）
import * as echarts from 'echarts/core'
import { BarChart, LineChart, PieChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { getCharts } from '@/api'

echarts.use([
  BarChart,
  LineChart,
  PieChart,
  GridComponent,
  LegendComponent,
  TooltipComponent,
  CanvasRenderer
])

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

const textColor = '#777168'
const splitLineColor = '#ded8ce'

function initCharts() {
  if (revenueChartRef.value) revenueChart = echarts.init(revenueChartRef.value)
  if (statusChartRef.value) statusChart = echarts.init(statusChartRef.value)
  if (equipmentChartRef.value) equipmentChart = echarts.init(equipmentChartRef.value)
}

function renderCharts(trend, status, hot) {
  const sn = {PENDING:'待审核',PAID:'已支付',RENTING:'租赁中',COMPLETED:'已完成',CANCELLED:'已取消',OVERDUE:'已逾期'}
  const sc = {PENDING:'#a4691c',PAID:'#6d5a48',RENTING:'#4d6472',COMPLETED:'#387651',CANCELLED:'#b23a35',OVERDUE:'#96552f'}

  const tooltipBase = {
    backgroundColor: '#ffffff',
    borderColor: '#ded8ce',
    textStyle: { color: '#292824', fontSize: 13 },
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
        axisLine: { lineStyle: { color: splitLineColor } },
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
        areaStyle: { color: 'rgba(109, 90, 72, 0.12)' },
        lineStyle: { color: '#6d5a48' },
        itemStyle: { color: '#6d5a48' },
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
          itemStyle: { color: sc[x.status] || '#a58d78' }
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
        axisLine: { lineStyle: { color: splitLineColor } },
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
        itemStyle: { color: '#a58d78', borderRadius: [4, 4, 0, 0] },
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
.chart-card {
  background: var(--color-surface) !important;
  border: var(--border-width) solid var(--color-border) !important;
  border-radius: var(--radius-md);
}

.second-row {
  margin-top: var(--space-5);
}

.card-title {
  font-size: var(--text-sm);
  font-weight: 600;
  color: var(--color-text);
}

:deep(.el-card__header) {
  border-bottom: var(--border-width) solid var(--color-border);
  padding: var(--space-4) var(--space-5);
}

:deep(.el-card__body) {
  padding: var(--space-4) var(--space-5);
}
</style>
