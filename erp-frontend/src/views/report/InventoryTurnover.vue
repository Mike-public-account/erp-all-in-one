<script setup>
import { ref, reactive, onMounted, onBeforeUnmount, nextTick, watch } from 'vue'
import * as echarts from 'echarts'
import { inventoryTurnover } from '@/api/report'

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
    const res = await inventoryTurnover({ ...query })
    list.value = res?.itemList || []
    renderChart()
  } finally {
    loading.value = false
  }
}

function renderChart() {
  if (!chartRef.value) return
  if (!chartInstance) chartInstance = echarts.init(chartRef.value, 'dark')
  const sorted = [...list.value].sort((a, b) => (Number(b.turnoverRate) || 0) - (Number(a.turnoverRate) || 0)).slice(0, 15)
  const names = sorted.map((i) => i.materialName)
  const rates = sorted.map((i) => Number(i.turnoverRate) || 0)
  chartInstance.setOption({
    backgroundColor: 'transparent',
    grid: { left: 120, right: 30, top: 20, bottom: 30 },
    tooltip: { trigger: 'axis' },
    xAxis: {
      type: 'value',
      name: '周转率',
      nameTextStyle: { color: '#8b949e' },
      axisLine: { show: false },
      axisLabel: { color: '#8b949e' },
      splitLine: { lineStyle: { color: '#21262d' } }
    },
    yAxis: {
      type: 'category',
      data: names,
      axisLine: { lineStyle: { color: '#30363d' } },
      axisLabel: { color: '#8b949e' }
    },
    series: [{
      type: 'bar',
      data: rates,
      itemStyle: {
        color: new echarts.graphic.LinearGradient(1, 0, 0, 0, [
          { offset: 0, color: 'rgba(59, 130, 246, 0.85)' },
          { offset: 1, color: 'rgba(59, 130, 246, 0.2)' }
        ]),
        borderRadius: [0, 4, 4, 0]
      },
      barMaxWidth: 22
    }]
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
      <div class="toolbar"><span class="title">库存周转率</span></div>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-table v-loading="loading" :data="list" stripe size="small">
            <el-table-column prop="materialName" label="物料" min-width="160" />
            <el-table-column prop="avgStock" label="平均库存" width="120" align="right" />
            <el-table-column prop="outQty" label="期间出库" width="120" align="right" />
            <el-table-column prop="turnoverRate" label="周转率" width="110" align="right">
              <template #default="{ row }">
                <span style="color:var(--color-primary);font-weight:600">{{ row.turnoverRate }}</span>
              </template>
            </el-table-column>
          </el-table>
        </el-col>
        <el-col :span="12">
          <div ref="chartRef" style="width:100%;height:400px"></div>
        </el-col>
      </el-row>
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
