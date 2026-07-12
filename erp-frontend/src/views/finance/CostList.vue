<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePagination } from '@/composables/usePagination'
import { listCost, listCostByPeriod, realtimeCost, calcNow } from '@/api/finance'
import { pageMaterials } from '@/api/base/material'

const activeTab = ref('list')
const query = reactive({ materialId: null, settlePeriod: '', startDate: null, endDate: null })

const fetchFn = (q) => {
  const params = { ...q, ...query }
  return activeTab.value === 'period' ? listCostByPeriod(params) : listCost(params)
}

const { loading, tableData, pagination, loadData, handleSearch, handlePageChange, handleSizeChange } =
  usePagination(fetchFn)

function handleReset() {
  query.materialId = null
  query.settlePeriod = ''
  query.startDate = null
  query.endDate = null
  handleSearch()
}

function switchTab(tab) {
  activeTab.value = tab
  handleSearch()
}

const materialMap = ref({})
const materialOptions = ref([])

async function loadMaterials() {
  const res = await pageMaterials({ pageNum: 1, pageSize: 1000 })
  materialOptions.value = res?.records || []
  materialOptions.value.forEach((m) => (materialMap.value[m.id] = m.materialName))
}

// 实时成本
const realtimeVisible = ref(false)
const realtimeLoading = ref(false)
const realtimeValue = ref(null)
const realtimeMaterial = ref('')

async function openRealtime(row) {
  realtimeVisible.value = true
  realtimeLoading.value = true
  realtimeValue.value = null
  realtimeMaterial.value = materialMap.value[row.materialId] || row.materialId
  try {
    realtimeValue.value = await realtimeCost(row.materialId)
  } finally {
    realtimeLoading.value = false
  }
}

async function openRealtimePicker() {
  ElMessageBox.prompt('请输入物料ID', '实时成本查询', {
    inputPattern: /^\d+$/,
    inputErrorMessage: '请输入数字ID'
  }).then(async ({ value: id }) => {
    realtimeVisible.value = true
    realtimeLoading.value = true
    realtimeValue.value = null
    realtimeMaterial.value = materialMap.value[id] || `物料 #${id}`
    try {
      realtimeValue.value = await realtimeCost(id)
    } finally {
      realtimeLoading.value = false
    }
  }).catch(() => {})
}

// 立即核算
const calcMonthVisible = ref(false)
const calcMonth = ref('')

async function handleCalcNow() {
  calcMonthVisible.value = true
}

async function doCalc() {
  if (!calcMonth.value) {
    ElMessage.warning('请选择核算月份')
    return
  }
  await calcNow(calcMonth.value)
  ElMessage.success('核算完成')
  calcMonthVisible.value = false
  calcMonth.value = ''
  await loadData()
}

onMounted(() => {
  loadMaterials()
  loadData()
})
</script>

<template>
  <div class="page">
    <div class="card search-bar">
      <el-form inline>
        <el-form-item label="物料">
          <el-select v-model="query.materialId" placeholder="全部" clearable filterable style="width:200px">
            <el-option v-for="m in materialOptions" :key="m.id" :label="m.materialName" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="activeTab === 'period'" label="周期">
          <el-date-picker v-model="query.settlePeriod" type="month" placeholder="选择月份" value-format="YYYY-MM" style="width:160px" />
        </el-form-item>
        <el-form-item v-else label="日期">
          <el-date-picker v-model="query.startDate" type="date" placeholder="开始" value-format="YYYY-MM-DD" style="width:150px" />
          <span style="margin:0 4px">~</span>
          <el-date-picker v-model="query.endDate" type="date" placeholder="结束" value-format="YYYY-MM-DD" style="width:150px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch()">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card">
      <div class="toolbar">
        <el-tabs v-model="activeTab" @tab-change="switchTab" style="flex:1">
          <el-tab-pane label="按日期" name="list" />
          <el-tab-pane label="按周期" name="period" />
        </el-tabs>
        <div>
          <el-button v-permission="'finance:cost:calc'" @click="openRealtimePicker"><el-icon><Search /></el-icon> 实时成本</el-button>
          <el-button v-permission="'finance:cost:calc'" type="primary" @click="handleCalcNow"><el-icon><Tools /></el-icon> 立即核算</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="tableData" stripe>
        <el-table-column label="物料" min-width="160">
          <template #default="{ row }">{{ row.materialName || materialMap[row.materialId] || row.materialId }}</template>
        </el-table-column>
        <el-table-column prop="settlePeriod" label="核算周期" width="120" />
        <el-table-column prop="totalInputQty" label="投入总量" width="110" align="right" />
        <el-table-column prop="totalMaterialCost" label="材料总成本" width="130" align="right" />
        <el-table-column prop="unitCost" label="单位成本" width="110" align="right" />
        <el-table-column prop="saleQty" label="销售量" width="100" align="right" />
        <el-table-column prop="saleAmount" label="销售金额" width="120" align="right" />
        <el-table-column label="毛利" width="110" align="right">
          <template #default="{ row }">
            <span :style="{ color: row.grossProfit >= 0 ? 'var(--color-success)' : 'var(--color-danger)' }">{{ row.grossProfit }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="grossMargin" label="毛利率(%)" width="110" align="right" />
        <el-table-column prop="calcTime" label="核算时间" min-width="160" />
        <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <div style="display:flex; gap:4px; align-items:center; flex-wrap:nowrap">
              <el-button v-permission="'finance:cost:calc'" size="small" type="primary" @click="openRealtime(row)">实时成本</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        class="pagination"
        v-model:current-page="pagination.pageNum"
        v-model:page-size="pagination.pageSize"
        :total="pagination.total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        @current-change="handlePageChange"
        @size-change="handleSizeChange"
      />
    </div>

    <!-- 实时成本 -->
    <el-dialog v-model="realtimeVisible" title="实时成本" width="420px" destroy-on-close>
      <div v-loading="realtimeLoading" style="text-align:center;padding:24px 0">
        <div style="color:var(--text-secondary);margin-bottom:8px">{{ realtimeMaterial }}</div>
        <div style="font-size:32px;font-weight:600;color:var(--color-primary)">
          ¥ {{ realtimeValue !== null ? realtimeValue : '-' }}
        </div>
        <div style="color:var(--text-secondary);margin-top:8px;font-size:13px">来自物料加权平均成本</div>
      </div>
    </el-dialog>

    <!-- 立即核算弹窗 -->
    <el-dialog v-model="calcMonthVisible" title="立即核算" width="420px" destroy-on-close>
      <el-form label-width="80px">
        <el-form-item label="核算月份" required>
          <el-date-picker 
            v-model="calcMonth" 
            type="month" 
            placeholder="选择月份" 
            value-format="YYYY-MM" 
            style="width:100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="calcMonthVisible = false">取消</el-button>
        <el-button type="primary" @click="doCalc">确定核算</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.page { display: flex; flex-direction: column; gap: 16px; }
.card { background: var(--bg-surface); border: 1px solid var(--border-base); border-radius: var(--radius-lg); padding: 16px 20px; }
.search-bar :deep(.el-form-item) { margin-bottom: 0; }
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; gap: 16px; }
.toolbar .title { font-size: 15px; font-weight: 500; color: var(--text-primary); }
.pagination { margin-top: 16px; justify-content: flex-end; }
</style>
