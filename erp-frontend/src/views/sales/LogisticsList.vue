<script setup>
import { ref, reactive, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listLogistics, reconcileLogistics, listAllLogistics } from '@/api/sales'
import { pageOrders } from '@/api/sales'
import { freightStatusOptions, freightStatusLabel } from '@/utils/dict'

const orderId = ref(null)
const orderOptions = ref([])
const loading = ref(false)
const tableData = ref([])

async function loadOrderOptions() {
  const res = await pageOrders({ pageNum: 1, pageSize: 1000 })
  orderOptions.value = res?.records || []
}

async function loadLogistics() {
  loading.value = true
  try {
    let res
    if (orderId.value) {
      res = await listLogistics(orderId.value)
    } else {
      res = await listAllLogistics()
    }
    tableData.value = Array.isArray(res) ? res : (res?.records || [])
  } finally {
    loading.value = false
  }
}

watch(orderId, loadLogistics)

// 对账
const reconcileVisible = ref(false)
const reconcileSubmitting = ref(false)
const reconcileForm = reactive({ logisticsId: null, reconcileRemark: '' })

function openReconcile(row) {
  reconcileForm.logisticsId = row.id
  reconcileForm.reconcileRemark = ''
  reconcileVisible.value = true
}

async function submitReconcile() {
  if (!reconcileForm.reconcileRemark) { ElMessage.warning('请输入对账备注'); return }
  reconcileSubmitting.value = true
  try {
    await reconcileLogistics({ ...reconcileForm })
    ElMessage.success('对账成功')
    reconcileVisible.value = false
    await loadLogistics()
  } finally {
    reconcileSubmitting.value = false
  }
}

onMounted(async () => {
  await loadOrderOptions()
  await loadLogistics()
})
</script>

<template>
  <div class="page">
    <div class="card search-bar">
      <el-form inline>
        <el-form-item label="销售订单">
          <el-select
            v-model="orderId"
            placeholder="选择订单查看物流"
            filterable
            clearable
            style="width:300px"
          >
            <el-option
              v-for="o in orderOptions"
              :key="o.id"
              :label="`#${o.id} ${o.orderNo}`"
              :value="o.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadLogistics">查询</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card">
      <div class="toolbar">
        <span class="title">物流对账</span>
        <span v-if="orderId" style="color:var(--text-secondary);font-size:13px">
          共 {{ tableData.length }} 条物流记录
        </span>
      </div>
      <el-table v-loading="loading" :data="tableData" stripe>
        <el-table-column prop="logisticsCompany" label="物流公司" min-width="120" />
        <el-table-column prop="trackingNo" label="运单号" min-width="160" />
        <el-table-column prop="estimatedFreight" label="预估运费" width="110" align="right" />
        <el-table-column prop="freightAmount" label="实际运费" width="110" align="right" />
        <el-table-column label="运费差异" width="120" align="right">
          <template #default="{ row }">
            <span :style="{ color: Number(row.freightDifference) > 0 ? '#f85149' : (Number(row.freightDifference) < 0 ? '#3fb950' : '#8b949e') }">
              {{ Number(row.freightDifference) > 0 ? '+' : '' }}{{ row.freightDifference }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="freightStatusOptions.find(i=>i.value===row.freightStatus)?.type" size="small">
              {{ freightStatusLabel(row.freightStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="shipTime" label="发货时间" min-width="160" />
        <el-table-column prop="expectedArriveTime" label="预计到达" min-width="160" />
        <el-table-column prop="actualArriveTime" label="实际到达" min-width="160" />
        <el-table-column prop="distanceKm" label="距离(km)" width="100" align="right" />
        <el-table-column prop="reconcileRemark" label="对账备注" min-width="140" show-overflow-tooltip />
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <div style="display:flex; gap:4px; align-items:center; flex-wrap:nowrap">
              <el-button
                v-if="row.freightStatus !== 2"
                v-permission="'sales:logistics:edit'" size="small" type="primary"
                @click="openReconcile(row)"
              >对账</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="!orderId" style="text-align:center;padding:40px;color:var(--text-secondary)">
        请先选择销售订单查看物流记录
      </div>
    </div>

    <!-- 对账 -->
    <el-dialog v-model="reconcileVisible" title="物流对账" width="480px" destroy-on-close>
      <el-form :model="reconcileForm" label-width="100px">
        <el-form-item label="物流ID">
          <el-input :model-value="reconcileForm.logisticsId" disabled />
        </el-form-item>
        <el-form-item label="对账备注" required>
          <el-input v-model="reconcileForm.reconcileRemark" type="textarea" :rows="3" placeholder="说明对账情况" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reconcileVisible = false">取消</el-button>
        <el-button type="primary" :loading="reconcileSubmitting" @click="submitReconcile">确认对账</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.page { display: flex; flex-direction: column; gap: 16px; }
.card { background: var(--bg-surface); border: 1px solid var(--border-base); border-radius: var(--radius-lg); padding: 16px 20px; }
.search-bar :deep(.el-form-item) { margin-bottom: 0; }
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.toolbar .title { font-size: 15px; font-weight: 500; color: var(--text-primary); }
</style>
