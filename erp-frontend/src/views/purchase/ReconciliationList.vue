<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePagination } from '@/composables/usePagination'
import {
  pageReconciliation, createReconciliation, confirmReconciliation, getReconciliation
} from '@/api/purchase'
import { pageSuppliers } from '@/api/base/supplier'
import { pageOrders } from '@/api/purchase'

const query = reactive({ supplierId: null, reconcileStatus: null, startDate: null, endDate: null })
const { loading, tableData, pagination, loadData, handleSearch, handlePageChange, handleSizeChange } =
  usePagination((q) => pageReconciliation({ ...q, ...query }))

function handleReset() {
  query.supplierId = null
  query.reconcileStatus = null
  query.startDate = null
  query.endDate = null
  handleSearch()
}

const supplierMap = ref({})
const supplierOptions = ref([])
const reconcileStatusOptions = [
  { value: 1, label: '待确认', type: 'warning' },
  { value: 2, label: '已完成', type: 'success' }
]

async function loadSuppliers() {
  const res = await pageSuppliers({ pageNum: 1, pageSize: 1000 })
  supplierOptions.value = res?.records || []
  supplierOptions.value.forEach((s) => (supplierMap.value[s.id] = s.supplierName))
}

// 新增
const dialogVisible = ref(false)
const submitting = ref(false)
const form = reactive(getDefaultForm())
const orderOptions = ref([])

function getDefaultForm() {
  return {
    supplierId: null,
    startDate: null,
    endDate: null,
    totalAmount: null,
    deductPrepayAmount: null,
    payableAmount: null,
    remark: '',
    orderIdList: []
  }
}

function openAdd() {
  Object.assign(form, getDefaultForm())
  dialogVisible.value = true
}

async function loadOrdersForSupplier(supplierId) {
  if (!supplierId) { orderOptions.value = []; return }
  const res = await pageOrders({ supplierId, pageNum: 1, pageSize: 200 })
  orderOptions.value = (res?.records || []).filter((o) => [3, 4, 5].includes(o.orderStatus))
}

async function handleSubmit() {
  if (!form.supplierId || !form.startDate || !form.endDate) { ElMessage.warning('请完整填写必填项'); return }
  submitting.value = true
  try {
    await createReconciliation({ ...form })
    ElMessage.success('创建成功')
    dialogVisible.value = false
    await loadData()
  } catch (error) {
    // 错误已在响应拦截器中弹出
  } finally {
    submitting.value = false
  }
}

async function handleConfirm(row) {
  try {
    await ElMessageBox.confirm(`确定确认该对账单吗？`, '提示', { type: 'warning' })
    await confirmReconciliation(row.id)
    ElMessage.success('确认成功')
    await loadData()
  } catch (error) {
    // 错误已在响应拦截器中弹出
  }
}

// 详情
const detailVisible = ref(false)
const detailLoading = ref(false)
const detailData = ref(null)

async function openDetail(row) {
  detailVisible.value = true
  detailLoading.value = true
  try {
    detailData.value = await getReconciliation(row.id)
  } finally {
    detailLoading.value = false
  }
}

onMounted(() => {
  loadSuppliers()
  loadData()
})
</script>

<template>
  <div class="page">
    <div class="card search-bar">
      <el-form inline>
        <el-form-item label="供应商">
          <el-select v-model="query.supplierId" placeholder="全部" clearable filterable style="width:180px">
            <el-option v-for="s in supplierOptions" :key="s.id" :label="s.supplierName" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.reconcileStatus" placeholder="全部" clearable style="width:130px">
            <el-option v-for="s in reconcileStatusOptions" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="周期">
          <el-date-picker v-model="query.startDate" type="date" placeholder="开始日期" value-format="YYYY-MM-DD" style="width:160px" />
          <span style="margin:0 4px">~</span>
          <el-date-picker v-model="query.endDate" type="date" placeholder="结束日期" value-format="YYYY-MM-DD" style="width:160px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch()">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card">
      <div class="toolbar">
        <span class="title">采购对账</span>
        <el-button v-permission="'purchase:reconciliation:add'" type="primary" @click="openAdd"><el-icon><Plus /></el-icon> 新增对账</el-button>
      </div>
      <el-table v-loading="loading" :data="tableData" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column label="供应商" min-width="160">
          <template #default="{ row }">{{ supplierMap[row.supplierId] || row.supplierId }}</template>
        </el-table-column>
        <el-table-column label="对账周期" min-width="200">
          <template #default="{ row }">{{ row.startDate }} ~ {{ row.endDate }}</template>
        </el-table-column>
        <el-table-column prop="totalAmount" label="总金额" width="120" align="right" />
        <el-table-column prop="deductPrepayAmount" label="抵扣预付" width="120" align="right" />
        <el-table-column prop="payableAmount" label="应付金额" width="120" align="right" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="reconcileStatusOptions.find(i=>i.value===row.reconcileStatus)?.type" size="small">
              {{ reconcileStatusOptions.find(i=>i.value===row.reconcileStatus)?.label || '-' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <div style="display:flex; gap:4px; align-items:center; flex-wrap:nowrap">
              <el-button v-permission="'purchase:reconciliation:detail'" size="small" type="primary" @click="openDetail(row)">详情</el-button>
              <el-button v-if="row.reconcileStatus === 1" v-permission="'purchase:reconciliation:confirm'" size="small" type="warning" @click="handleConfirm(row)">确认</el-button>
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

    <!-- 新增对账 -->
    <el-dialog v-model="dialogVisible" title="新增对账" width="640px" destroy-on-close>
      <el-form :model="form" label-width="110px">
        <el-form-item label="供应商" required>
          <el-select v-model="form.supplierId" placeholder="选择供应商" filterable style="width:100%" @change="loadOrdersForSupplier(form.supplierId)">
            <el-option v-for="s in supplierOptions" :key="s.id" :label="s.supplierName" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="对账周期" required>
          <el-date-picker v-model="form.startDate" type="date" placeholder="开始日期" value-format="YYYY-MM-DD" style="width:160px" />
          <span style="margin:0 4px">~</span>
          <el-date-picker v-model="form.endDate" type="date" placeholder="结束日期" value-format="YYYY-MM-DD" style="width:160px" />
        </el-form-item>
        <el-form-item label="总金额">
          <el-input-number v-model="form.totalAmount" :precision="2" :min="0" controls-position="right" style="width:100%" />
        </el-form-item>
        <el-form-item label="抵扣预付">
          <el-input-number v-model="form.deductPrepayAmount" :precision="2" :min="0" controls-position="right" style="width:100%" />
        </el-form-item>
        <el-form-item label="应付金额">
          <el-input-number v-model="form.payableAmount" :precision="2" :min="0" controls-position="right" style="width:100%" />
        </el-form-item>
        <el-form-item label="关联订单">
          <el-select v-model="form.orderIdList" multiple filterable placeholder="选择该供应商待对账订单" style="width:100%">
            <el-option v-for="o in orderOptions" :key="o.id" :label="`${o.orderNo} (¥${o.totalAmount})`" :value="o.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 详情 -->
    <el-drawer v-model="detailVisible" title="对账详情" size="500px">
      <div v-loading="detailLoading">
        <el-descriptions v-if="detailData" :column="1" border>
          <el-descriptions-item label="供应商">{{ supplierMap[detailData.supplierId] || detailData.supplierId }}</el-descriptions-item>
          <el-descriptions-item label="对账周期">{{ detailData.startDate }} ~ {{ detailData.endDate }}</el-descriptions-item>
          <el-descriptions-item label="总金额">¥ {{ detailData.totalAmount }}</el-descriptions-item>
          <el-descriptions-item label="抵扣预付">¥ {{ detailData.deductPrepayAmount }}</el-descriptions-item>
          <el-descriptions-item label="应付金额">¥ {{ detailData.payableAmount }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ reconcileStatusOptions.find(i=>i.value===detailData.reconcileStatus)?.label }}</el-descriptions-item>
          <el-descriptions-item label="备注">{{ detailData.remark || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>
    </el-drawer>
  </div>
</template>

<style scoped>
.page { display: flex; flex-direction: column; gap: 16px; }
.card { background: var(--bg-surface); border: 1px solid var(--border-base); border-radius: var(--radius-lg); padding: 16px 20px; }
.search-bar :deep(.el-form-item) { margin-bottom: 0; }
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.toolbar .title { font-size: 15px; font-weight: 500; color: var(--text-primary); }
.pagination { margin-top: 16px; justify-content: flex-end; }
</style>
