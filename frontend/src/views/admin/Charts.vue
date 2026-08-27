<template>
  <div v-loading="loading" style="padding: 10px">
    <el-row :gutter="20" v-if="!loading">
      <el-col :span="16">
        <el-card>
          <template #header>近7天租金收入趋势</template>
          <div v-if="revenueRaw.length > 0" ref="revenueChartRef" style="height:300px"></div>
          <el-empty v-else description="暂无收入数据" :image-size="80" />
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card>
          <template #header>订单状态分布</template>
          <div v-if="statusRaw.length > 0" ref="statusChartRef" style="height:300px"></div>
          <el-empty v-else description="暂无订单数据" :image-size="80" />
        </el-card>
      </el-col>
    </el-row>
    <el-row :gutter="20" style="margin-top:20px" v-if="!loading">
      <el-col :span="12">
        <el-card>
          <template #header>器材租赁统计</template>
          <div v-if="hotRaw.length > 0" ref="equipmentChartRef" style="height:260px"></div>
          <el-empty v-else description="暂无租赁记录" :image-size="80" />
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header>热门器材 Top5</template>
          <el-table v-if="hotRaw.length > 0" :data="hotList" border stripe size="small">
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

function initCharts() {
  if (revenueChartRef.value) {
    revenueChart = echarts.init(revenueChartRef.value)
  }
  if (statusChartRef.value) {
    statusChart = echarts.init(statusChartRef.value)
  }
  if (equipmentChartRef.value) {
    equipmentChart = echarts.init(equipmentChartRef.value)
  }
}

function renderCharts(trend, status, hot) {
  const sn = {PENDING:'待审核',PAID:'已支付',RENTING:'租赁中',COMPLETED:'已完成',CANCELLED:'已取消'}
  const sc = {PENDING:'#909399',PAID:'#409eff',RENTING:'#e6a23c',COMPLETED:'#67c23a',CANCELLED:'#f56c6c'}

  if (revenueChart) {
    revenueChart.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: trend.map(x => x.date) },
      yAxis: { type: 'value' },
      series: [{ type: 'line', smooth: true, areaStyle: {}, data: trend.map(x => Number(x.revenue) || 0) }]
    }, true)
  }
  if (statusChart) {
    statusChart.setOption({
      tooltip: { trigger: 'item' },
      legend: { bottom: '5%' },
      series: [{ type: 'pie', radius: ['40%','70%'], data: status.map(x => ({ name: sn[x.status]||x.status, value: Number(x.count)||0, itemStyle:{color:sc[x.status]||'#409eff'} })) }]
    }, true)
  }
  if (equipmentChart) {
    equipmentChart.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: hot.map(x => x.equipment_name) },
      yAxis: { type: 'value' },
      series: [{ type: 'bar', data: hot.map(x => Number(x.total_rent)||0) }]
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

    console.log('[debug] trend:', JSON.stringify(trend))
    console.log('[debug] status:', JSON.stringify(status))
    console.log('[debug] hot:', JSON.stringify(hot))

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