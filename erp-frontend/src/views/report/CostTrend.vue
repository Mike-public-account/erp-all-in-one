<script setup>
import { ref, reactive, onMounted, onBeforeUnmount, nextTick, watch } from 'vue'
import * as echarts from 'echarts'
import { costTrend } from '@/api/report'

const query = reactive({ startDate: '', endDate: '' })
const loading = ref(false)
const list = ref([])
const chartRef = ref(null)
let chartInstance = null

function getDefaultRange() {
  const end = new Date()
  const start = new Date()
  start.setMonth(start.getMonth() - 3)
  query.startDate = start.toISOString().slice(0, 10)
  query.endDate = end.toISOString().slice(0, 10)
}

async function loadData() {
  if (!query.startDate || !query.endDate) return
  loading.value = true
  try {
    const res = await costTrend({ ...query })
    list.value = res?.trendList || []
    renderChart()
  } finally {
    loading.value = false
  }
}

function renderChart() {
  if (!chartRef.value) return
  if (!chartInstance) chartInstance = echarts.init(chartRef.value, 'dark')
  const periods = list.value.map((i) => i.period)
  const unitCosts = list.value.map((i) => Number(i.unitCost) || 0)
  const totalCosts = list.value.map((i) => Number(i.totalCost) || 0)
  chartInstance.setOption({
    backgroundColor: 'transparent',
    grid: { left: 70, right: 70, top: 40, bottom: 40 },
    tooltip: { trigger: 'axis' },
    legend: { data: ['单位成本', '总成本'], textStyle: { color: '#8b949e' }, top: 0 },
    xAxis: {
      type: 'category',
      data: periods,
      axisLine: { lineStyle: { color: '#30363d' } },
      axisLabel: { color: '#8b949e' }
    },
    yAxis: [
      {
        type: 'value',
        name: '单位成本',
        nameTextStyle: { color: '#8b949e' },
        axisLine: { show: false },
        axisLabel: { color: '#8b949e' },
        splitLine: { lineStyle: { color: '#21262d' } }
      },
      {
        type: 'value',
        name: '总成本',
        nameTextStyle: { color: '#8b949e' },
        axisLine: { show: false },
        axisLabel: { color: '#8b949e' },
        splitLine: { show: false }
      }
    ],
    series: [
      {
        name: '单位成本',
        type: 'line',
        smooth: true,
        data: unitCosts,
        itemStyle: { color: '#3b82f6' },
        lineStyle: { width: 2 }
      },
      {
        name: '总成本',
        type: 'line',
        yAxisIndex: 1,
        smooth: true,
        data: totalCosts,
        itemStyle: { color: '#3fb950' },
        lineStyle: { width: 2 }
      }
    ]
  })
}

function handleResize() { chartInstance?.resize() }

onMounted(async () => {
  getDefaultRange()
  await nextTick()
  await loadData()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  chartInstance?.dispose()
})

watch(() => [query.startDate, query.endDate], () => {
  if (query.startDate && query.endDate) loadData()
})
</script>

<template>
  <div class="page">
    <div class="card search-bar">
      <el-form inline>
        <el-form-item label="开始日期">
          <el-date-picker v-model="query.startDate" type="date" placeholder="开始" value-format="YYYY-MM-DD" style="width:160px" />
        </el-form-item>
        <el-form-item label="结束日期">
          <el-date-picker v-model="query.endDate" type="date" placeholder="结束" value-format="YYYY-MM-DD" style="width:160px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">查询</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card">
      <div class="toolbar"><span class="title">成本趋势（按周）</span></div>
      <div ref="chartRef" style="width:100%;height:380px"></div>
    </div>

    <div class="card">
      <div class="toolbar"><span class="title">明细</span></div>
      <el-table v-loading="loading" :data="list" stripe size="small">
        <el-table-column prop="period" label="核算周期" min-width="140" />
        <el-table-column prop="unitCost" label="单位成本" width="140" align="right" />
        <el-table-column prop="totalCost" label="总成本" width="160" align="right" />
      </el-table>
    </div>
  </div>
</template>

<style scoped>
.page { display: flex; flex-direction: column; gap: 16px; }
.card { background: var(--bg-surface); border: 1px solid var(--border-base); border-radius: var(--radius-lg); padding: 16px 20px; }
.search-bar :deep(.el-form-item) { margin-bottom: 0; }
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.toolbar .title { font-size: 15px; font-weight: 500; color: var(--text-primary); }
</style>
