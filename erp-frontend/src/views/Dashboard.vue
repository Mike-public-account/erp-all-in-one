<script setup>
import { ref, reactive, onMounted } from 'vue'
import { dashboard, operateLog } from '@/api/report'

const loading = ref(false)
const stats = ref({
  todayPurchaseCount: 0,
  todaySalesCount: 0,
  transitPurchase: 0,
  warningMaterialCount: 0,
  todayPurchaseAmount: 0,
  todaySalesAmount: 0,
  totalInventoryValue: 0,
  monthGrossProfit: 0
})

const cards = [
  { key: 'todayPurchaseCount', title: '今日采购单数', icon: 'ShoppingCart', color: '#3b82f6', type: 'count' },
  { key: 'todaySalesCount', title: '今日销售单数', icon: 'Sell', color: '#3fb950', type: 'count' },
  { key: 'transitPurchase', title: '在途采购待入库', icon: 'Van', color: '#d29922', type: 'count' },
  { key: 'warningMaterialCount', title: '库存预警物料', icon: 'Warning', color: '#f85149', type: 'count' },
  { key: 'todayPurchaseAmount', title: '今日采购金额', icon: 'Wallet', color: '#8b5cf6', type: 'amount' },
  { key: 'todaySalesAmount', title: '今日销售金额', icon: 'CreditCard', color: '#06b6d4', type: 'amount' },
  { key: 'totalInventoryValue', title: '库存总值', icon: 'Package', color: '#ec4899', type: 'amount' },
  { key: 'monthGrossProfit', title: '本月毛利', icon: 'TrendingUp', color: '#10b981', type: 'amount' }
]

const today = new Date().toLocaleDateString('zh-CN', {
  year: 'numeric', month: 'long', day: 'numeric', weekday: 'long'
})

const logLoading = ref(false)
const logs = ref([])

async function loadData() {
  loading.value = true
  try {
    const data = await dashboard()
    stats.value = { ...stats.value, ...(data || {}) }
  } finally {
    loading.value = false
  }
  logLoading.value = true
  try {
    const res = await operateLog({ pageNum: 1, pageSize: 5 })
    logs.value = res?.records || []
  } finally {
    logLoading.value = false
  }
}

onMounted(loadData)
</script>

<template>
  <div class="dashboard" v-loading="loading">
    <div class="welcome">
      <h2>欢迎回来</h2>
      <span>{{ today }}</span>
    </div>

    <div class="stats-grid">
      <div v-for="c in cards" :key="c.key" class="stat-card">
        <div class="stat-icon" :style="{ backgroundColor: `${c.color}22`, color: c.color }">
          <el-icon :size="22"><component :is="c.icon" /></el-icon>
        </div>
        <div class="stat-content">
          <div class="stat-title">{{ c.title }}</div>
          <div class="stat-value" :style="{ color: c.color }">
            {{ c.type === 'amount' ? '¥ ' : '' }}{{ stats[c.key] ?? 0 }}
          </div>
        </div>
      </div>
    </div>

    <div class="card">
      <div class="toolbar">
        <span class="title">近期操作日志</span>
        <el-button link type="primary" @click="$router.push('/system/logs')">查看全部</el-button>
      </div>
      <el-table v-loading="logLoading" :data="logs" stripe size="small">
        <el-table-column prop="operatorId" label="操作人" width="100" />
        <el-table-column prop="module" label="模块" width="120" />
        <el-table-column prop="action" label="操作" width="120" />
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
        <el-table-column prop="createTime" label="时间" min-width="160" />
      </el-table>
    </div>
  </div>
</template>

<style scoped>
.dashboard { display: flex; flex-direction: column; gap: 20px; }

.welcome {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
}
.welcome h2 {
  margin: 0;
  font-size: 20px;
  font-weight: 500;
  color: var(--text-primary);
}
.welcome span {
  color: var(--text-secondary);
  font-size: 13px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

@media (max-width: 1400px) {
  .stats-grid { grid-template-columns: repeat(3, 1fr); }
}

.stat-card {
  background-color: var(--bg-surface);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
  padding: 20px 22px;
  display: flex;
  align-items: center;
  gap: 16px;
  transition: all 0.2s;
}
.stat-card:hover {
  border-color: var(--color-primary-border);
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}

.stat-icon {
  width: 52px;
  height: 52px;
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.stat-content { flex: 1; min-width: 0; }
.stat-title {
  font-size: 13px;
  color: var(--text-secondary);
  margin-bottom: 8px;
}
.stat-value {
  font-size: 28px;
  font-weight: 600;
  line-height: 1.1;
}

.card { background: var(--bg-surface); border: 1px solid var(--border-base); border-radius: var(--radius-lg); padding: 16px 20px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.toolbar .title { font-size: 15px; font-weight: 500; color: var(--text-primary); }

@media (max-width: 1200px) {
  .stats-grid { grid-template-columns: repeat(2, 1fr); }
}
</style>
