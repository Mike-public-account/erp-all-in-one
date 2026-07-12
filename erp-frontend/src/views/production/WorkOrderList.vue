<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePagination } from '@/composables/usePagination'
import {
  pageWorkOrders, createWorkOrder, pickMaterial, finishWorkOrder,
  cancelWorkOrder, batchCancelWorkOrders, exportWorkOrders, getWorkOrder,
  pagePendingWorkOrders
} from '@/api/production'
import { pageMaterials } from '@/api/base/material'
import { pageWarehouses } from '@/api/base/warehouse'
import { workOrderStatusOptions, workOrderStatusLabel } from '@/utils/dict'

const query = reactive({ workOrderNo: '', productId: null, orderStatus: null, startTime: null, endTime: null })
const { loading, tableData, pagination, loadData, handleSearch, handlePageChange, handleSizeChange } =
  usePagination((q) => pageWorkOrders({ ...q, ...query }))

function handleReset() {
  query.workOrderNo = ''
  query.productId = null
  query.orderStatus = null
  query.startTime = null
  query.endTime = null
  handleSearch()
}

const productMap = ref({})
const productOptions = ref([])
const warehouseOptions = ref([])
const selectedIds = ref([])

async function loadOptions() {
  const [matRes, whRes] = await Promise.all([
    pageMaterials({ pageNum: 1, pageSize: 1000 }),
    pageWarehouses({ pageNum: 1, pageSize: 1000 })
  ])
  productOptions.value = (matRes?.records || []).filter((m) => m.materialType === 3)
  warehouseOptions.value = whRes?.records || []
  ;(matRes?.records || []).forEach((m) => (productMap.value[m.id] = m.materialName))
}

function handleSelectionChange(rows) {
  selectedIds.value = rows.map((r) => r.id)
}

// 新增
const dialogVisible = ref(false)
const submitting = ref(false)
const form = reactive(getDefaultForm())

function getDefaultForm() {
  return {
    productId: null,
    planQty: null,
    warehouseId: null,
    planStartTime: null,
    planEndTime: null,
    remark: '',
    saleOrderId: null,
    saleOrderNo: ''
  }
}

function openAdd() {
  Object.assign(form, getDefaultForm())
  dialogVisible.value = true
}

async function handleSubmit() {
  if (!form.productId || !form.planQty || !form.warehouseId) {
    ElMessage.warning('请完整填写必填项')
    return
  }
  submitting.value = true
  try {
    await createWorkOrder({ ...form })
    ElMessage.success('新增成功')
    dialogVisible.value = false
    await loadData()
  } catch (error) {
    // 错误已在响应拦截器中弹出
  } finally {
    submitting.value = false
  }
}

// 从销售订单创建工单
const saleOrderVisible = ref(false)
const saleOrderLoading = ref(false)
const saleOrderQuery = reactive({ orderNo: '' })
const saleOrderList = ref([])
const saleOrderPagination = reactive({ pageNum: 1, pageSize: 10, total: 0 })

async function openSaleOrder() {
  saleOrderVisible.value = true
  saleOrderQuery.orderNo = ''
  saleOrderPagination.pageNum = 1
  await loadSaleOrderList()
}

async function loadSaleOrderList() {
  saleOrderLoading.value = true
  try {
    const res = await pagePendingWorkOrders({ ...saleOrderPagination, ...saleOrderQuery })
    saleOrderList.value = res?.records || []
    saleOrderPagination.total = res?.total || 0
  } finally {
    saleOrderLoading.value = false
  }
}

function selectSaleOrder(order) {
  // 自动填充工单表单
  const firstItem = order.itemList?.[0]
  if (firstItem) {
    form.productId = firstItem.materialId
    form.planQty = firstItem.planQty
  }
  form.warehouseId = order.warehouseId
  form.saleOrderId = order.id
  form.saleOrderNo = order.orderNo
  saleOrderVisible.value = false
  dialogVisible.value = true
}

// 领料
const pickVisible = ref(false)
const pickSubmitting = ref(false)
const pickForm = reactive({ workOrderId: null, productId: null, itemList: [] })

async function openPick(row) {
  if (!row.id) {
    ElMessage.warning('工单ID无效')
    return
  }
  pickForm.workOrderId = row.id
  pickForm.itemList = []
  pickVisible.value = true
  try {
    // 调用工单详情接口，获取已预计算好的原料明细
    const orderDetail = await getWorkOrder(row.id)
    const materialList = orderDetail?.materialList || []
    pickForm.itemList = materialList.map((m) => ({
      rawMaterialId: m.rawMaterialId,
      materialName: m.rawMaterialName || m.rawMaterialCode || '未知原料',
      qtyPerUnit: null, // 不再需要，工单详情已包含计算好的数量
      planQty: m.requireQty,
      pickQty: m.pickQty && m.pickQty > 0 ? m.pickQty : null // 如果已有领料记录，显示已有数量
    }))
  } catch (e) {
    ElMessage.warning('加载工单原料明细失败')
    pickForm.itemList = []
  }
}

async function submitPick() {
  // 防御性校验：workOrderId 必须有效
  if (!pickForm.workOrderId || pickForm.workOrderId === 'undefined') {
    ElMessage.warning('工单ID无效')
    return
  }
  if (pickForm.itemList.some((i) => !i.rawMaterialId || i.pickQty === null || i.pickQty <= 0)) {
    ElMessage.warning('请完整填写领料数量，数量必须大于0')
    return
  }
  pickSubmitting.value = true
  try {
    await pickMaterial(pickForm.workOrderId, {
      workOrderId: pickForm.workOrderId,
      itemList: pickForm.itemList.map((i) => ({ rawMaterialId: i.rawMaterialId, pickQty: i.pickQty }))
    })
    ElMessage.success('领料成功')
    pickVisible.value = false
    await loadData()
  } finally {
    pickSubmitting.value = false
  }
}

// 完工
const finishVisible = ref(false)
const finishSubmitting = ref(false)
const finishForm = reactive({ workOrderId: null, actualQty: null })

function openFinish(row) {
  finishForm.workOrderId = row.id
  finishForm.actualQty = null
  finishVisible.value = true
}

async function submitFinish() {
  if (finishForm.actualQty === null) { ElMessage.warning('请输入完工数量'); return }
  finishSubmitting.value = true
  try {
    await finishWorkOrder(finishForm.workOrderId, {
      workOrderId: finishForm.workOrderId,
      actualQty: finishForm.actualQty
    })
    ElMessage.success('完工成功')
    finishVisible.value = false
    await loadData()
  } finally {
    finishSubmitting.value = false
  }
}

// 取消
async function handleCancel(row) {
  await ElMessageBox.confirm(`确定取消工单「${row.workOrderNo}」吗？`, '提示', { type: 'warning' })
  await cancelWorkOrder(row.id)
  ElMessage.success('取消成功')
  await loadData()
}

async function handleBatchCancel() {
  if (!selectedIds.value.length) { ElMessage.warning('请先选择工单'); return }
  await ElMessageBox.confirm(`确定批量取消 ${selectedIds.value.length} 个工单吗？`, '提示', { type: 'warning' })
  await batchCancelWorkOrders(selectedIds.value)
  ElMessage.success('批量取消成功')
  await loadData()
}

async function handleExport() {
  try {
    await exportWorkOrders({ ...query, pageNum: 1, pageSize: 1000 })
    ElMessage.success('导出成功')
  } catch (e) { /* 错误已处理 */ }
}

onMounted(() => {
  loadOptions()
  loadData()
})
</script>

<template>
  <div class="page">
    <div class="card search-bar">
      <el-form inline>
        <el-form-item label="工单号">
          <el-input v-model="query.workOrderNo" placeholder="工单编号" clearable style="width:180px" @keyup.enter="handleSearch()" />
        </el-form-item>
        <el-form-item label="成品">
          <el-select v-model="query.productId" placeholder="全部" clearable filterable style="width:180px">
            <el-option v-for="p in productOptions" :key="p.id" :label="p.materialName" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.orderStatus" placeholder="全部" clearable style="width:130px">
            <el-option v-for="s in workOrderStatusOptions" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间">
          <el-date-picker v-model="query.startTime" type="datetime" placeholder="开始时间" value-format="YYYY-MM-DDTHH:mm:ss" style="width:200px" />
          <span style="margin:0 4px">~</span>
          <el-date-picker v-model="query.endTime" type="datetime" placeholder="结束时间" value-format="YYYY-MM-DDTHH:mm:ss" style="width:200px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch()">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card">
      <div class="toolbar">
        <span class="title">生产工单</span>
        <div>
          <el-button v-permission="'production:workorder:add'" type="primary" @click="openAdd"><el-icon><Plus /></el-icon> 自主创建</el-button>
          <el-button v-permission="'production:workorder:add'" type="success" @click="openSaleOrder"><el-icon><Plus /></el-icon> 从销售订单创建</el-button>
          <el-button v-permission="'production:workorder:submit'" @click="handleBatchCancel">批量取消</el-button>
          <el-button v-permission="'production:workorder:detail'" @click="handleExport"><el-icon><Download /></el-icon> 导出</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="tableData" stripe @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" />
        <el-table-column prop="workOrderNo" label="工单号" min-width="160" />
        <el-table-column label="成品" min-width="150">
          <template #default="{ row }">{{ productMap[row.productId] || row.productId }}</template>
        </el-table-column>
        <el-table-column prop="planQty" label="计划量" width="100" align="right" />
        <el-table-column prop="actualQty" label="实际量" width="100" align="right" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="workOrderStatusOptions.find(i=>i.value===row.orderStatus)?.type" size="small">{{ workOrderStatusLabel(row.orderStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="planStartTime" label="计划开始" min-width="160" />
        <el-table-column prop="planEndTime" label="计划结束" min-width="160" />
        <el-table-column prop="actualEndTime" label="实际完工" min-width="160" />
        <el-table-column prop="unitMaterialCost" label="单位成本" width="110" align="right" />
        <el-table-column prop="totalMaterialCost" label="总成本" width="110" align="right" />
        <el-table-column label="操作" fixed="right">
          <template #default="{ row }">
            <div style="display:flex; gap:4px; align-items:center; flex-wrap:nowrap">
              <el-button v-if="row.orderStatus === 1" v-permission="'production:workorder:start'" size="small" type="primary" @click="openPick(row)">领料</el-button>
              <el-button v-if="row.orderStatus === 2" v-permission="'production:workorder:complete'" size="small" type="success" @click="openFinish(row)">完工</el-button>
              <el-button v-if="[1,2].includes(row.orderStatus)" v-permission="'production:workorder:submit'" size="small" type="danger" @click="handleCancel(row)">取消</el-button>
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

    <!-- 新增 -->
    <el-dialog v-model="dialogVisible" title="新增工单" width="560px" destroy-on-close>
      <el-form :model="form" label-width="100px">
        <el-form-item label="成品" required>
          <el-select v-model="form.productId" placeholder="选择成品" filterable style="width:100%">
            <el-option v-for="p in productOptions" :key="p.id" :label="`${p.materialCode} - ${p.materialName}`" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="计划数量" required>
          <el-input-number v-model="form.planQty" :precision="4" :min="0" controls-position="right" style="width:100%" />
        </el-form-item>
        <el-form-item label="入库仓库" required>
          <el-select v-model="form.warehouseId" placeholder="选择仓库" style="width:100%">
            <el-option v-for="w in warehouseOptions" :key="w.id" :label="w.warehouseName" :value="w.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="计划开始">
          <el-date-picker v-model="form.planStartTime" type="datetime" placeholder="选择时间" value-format="YYYY-MM-DDTHH:mm:ss" style="width:100%" />
        </el-form-item>
        <el-form-item label="计划结束">
          <el-date-picker v-model="form.planEndTime" type="datetime" placeholder="选择时间" value-format="YYYY-MM-DDTHH:mm:ss" style="width:100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item v-if="form.saleOrderId" label="来源销售单">
          <el-input :value="form.saleOrderNo" disabled style="width:100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 选择销售订单弹窗 -->
    <el-dialog v-model="saleOrderVisible" title="选择销售订单" width="800px" destroy-on-close>
      <el-form inline style="margin-bottom:12px">
        <el-form-item label="订单号">
          <el-input v-model="saleOrderQuery.orderNo" placeholder="订单编号" clearable style="width:200px" @keyup.enter="loadSaleOrderList" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadSaleOrderList">查询</el-button>
        </el-form-item>
      </el-form>
      <el-table v-loading="saleOrderLoading" :data="saleOrderList" border size="small">
        <el-table-column prop="orderNo" label="订单号" min-width="160" />
        <el-table-column prop="customerName" label="客户" min-width="120" />
        <el-table-column prop="warehouseName" label="仓库" width="120" />
        <el-table-column prop="totalAmount" label="总金额" width="120" align="right" />
        <el-table-column prop="workOrderStatusText" label="工单状态" width="120" />
        <el-table-column prop="createTime" label="创建时间" min-width="160" />
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button link type="primary" @click="selectSaleOrder(row)">选择</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        class="pagination"
        v-model:current-page="saleOrderPagination.pageNum"
        v-model:page-size="saleOrderPagination.pageSize"
        :total="saleOrderPagination.total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        @current-change="loadSaleOrderList"
        @size-change="loadSaleOrderList"
      />
    </el-dialog>

    <!-- 领料 -->
    <el-dialog v-model="pickVisible" title="工单领料" width="780px" destroy-on-close>
      <el-alert type="info" :closable="false" style="margin-bottom:16px">
        BOM 自动推导的领料明细，请填写实际领料数量
      </el-alert>
      <el-table :data="pickForm.itemList" border size="small">
        <el-table-column prop="materialName" label="原料" min-width="160" />
        <el-table-column prop="planQty" label="应领数量" width="110" align="right" />
        <el-table-column label="实际领料" width="160">
          <template #default="{ row }">
            <el-input-number v-model="row.pickQty" :precision="4" :min="0" :max="row.planQty" controls-position="right" size="small" style="width:100%" />
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="pickVisible = false">取消</el-button>
        <el-button type="primary" :loading="pickSubmitting" @click="submitPick">确认领料</el-button>
      </template>
    </el-dialog>

    <!-- 完工 -->
    <el-dialog v-model="finishVisible" title="工单完工" width="440px" destroy-on-close>
      <el-form :model="finishForm" label-width="100px">
        <el-form-item label="完工数量" required>
          <el-input-number v-model="finishForm.actualQty" :precision="4" :min="0" controls-position="right" style="width:100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="finishVisible = false">取消</el-button>
        <el-button type="primary" :loading="finishSubmitting" @click="submitFinish">确认完工</el-button>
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
.pagination { margin-top: 16px; justify-content: flex-end; }
</style>
