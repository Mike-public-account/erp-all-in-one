<script setup>
import { ref, reactive, onMounted, onBeforeUnmount, nextTick, watch } from 'vue'
import * as echarts from 'echarts'
import { purchaseSummary } from '@/api/report'

const query = reactive({
  startDate: '',
  endDate: ''
})
const loading = ref(false)
const totalAmount = ref(0)
const totalFreightAmount = ref(0)
const list = ref([])
const chartRef = ref(null)
let chartInstance = null

function getDefaultRange() {
  const end = new Date()
  const start = new Date()
  start.setMonth(start.getMonth() - 1)
  query.startDate = start.toISOString().slice(0, 10)
  query.endDate = end.toISOString().slice(0, 10)
}

async function loadData() {
  if (!query.startDate || !query.endDate) {
    return
  }
  loading.value = true
  try {
    const res = await purchaseSummary({ ...query })
    totalAmount.value = res?.totalAmount ?? 0
    totalFreightAmount.value = res?.totalFreightAmount ?? 0
    list.value = res?.list || []
    renderChart()
  } finally {
    loading.value = false
  }
}

function renderChart() {
  if (!chartRef.value) return
  if (!chartInstance) {
    chartInstance = echarts.init(chartRef.value, 'dark')
  }
  const names = list.value.map((i) => i.groupName)
  const amounts = list.value.map((i) => Number(i.amount) || 0)
  chartInstance.setOption({
    backgroundColor: 'transparent',
    grid: { left: 60, right: 30, top: 30, bottom: 40 },
    tooltip: { trigger: 'axis' },
    xAxis: {
      type: 'category',
      data: names,
      axisLine: { lineStyle: { color: '#30363d' } },
      axisLabel: { color: '#8b949e', interval: 0, rotate: names.length > 5 ? 30 : 0 }
    },
    yAxis: {
      type: 'value',
      name: '采购金额',
      nameTextStyle: { color: '#8b949e' },
      axisLine: { show: false },
      axisLabel: { color: '#8b949e' },
      splitLine: { lineStyle: { color: '#21262d' } }
    },
    series: [{
      type: 'bar',
      data: amounts,
      itemStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(59, 130, 246, 0.85)' },
          { offset: 1, color: 'rgba(59, 130, 246, 0.2)' }
        ]),
        borderRadius: [4, 4, 0, 0]
      },
      barMaxWidth: 40
    }]
  })
}

function handleResize() {
  chartInstance?.resize()
}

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

    <div class="stats-row">
      <div class="stat-card">
        <div class="stat-title">采购总金额（不含运费）</div>
        <div class="stat-value">¥ {{ totalAmount }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-title">运费总额</div>
        <div class="stat-value" style="color:#d29922">¥ {{ totalFreightAmount }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-title">应付总金额</div>
        <div class="stat-value" style="color:#ec4899">¥ {{ (Number(totalAmount) + Number(totalFreightAmount)).toFixed(2) }}</div>
      </div>
    </div>

    <div class="card">
      <div class="toolbar"><span class="title">采购汇总（按供应商）</span></div>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-table v-loading="loading" :data="list" stripe size="small">
            <el-table-column prop="groupName" label="供应商" min-width="160" />
            <el-table-column prop="qty" label="采购数量" width="120" align="right" />
            <el-table-column prop="amount" label="采购金额" width="140" align="right" />
            <el-table-column prop="freightAmount" label="分摊运费" width="130" align="right" />
            <el-table-column label="应付总额" width="140" align="right">
              <template #default="{ row }">
                <span style="font-weight:500;color:var(--color-primary)">
                  ¥ {{ (Number(row.amount) + Number(row.freightAmount)).toFixed(2) }}
                </span>
              </template>
            </el-table-column>
          </el-table>
        </el-col>
        <el-col :span="12">
          <div ref="chartRef" style="width:100%;height:360px"></div>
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
.stats-row { display: flex; gap: 16px; }
.stat-card {
  flex: 1;
  background: var(--bg-surface);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
  padding: 18px 22px;
}
.stat-title { font-size: 13px; color: var(--text-secondary); margin-bottom: 8px; }
.stat-value { font-size: 26px; font-weight: 600; color: var(--color-primary); }
</style>
