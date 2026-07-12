<script setup>
import { ref, reactive, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePagination } from '@/composables/usePagination'
import {
  pageOrders, getOrder, createOrder, submitOrder, receiptOrder, cancelOrder,
  auditOrder, listAuditLogs, prepay, pagePrepay, writeOffPrepay, importOrders,
  getSupplierMaterial, calcPurchaseTotal
} from '@/api/purchase'
import { pageSuppliers } from '@/api/base/supplier'
import { pageWarehouses } from '@/api/base/warehouse'
import { purchaseStatusOptions, purchaseStatusLabels } from '@/utils/dict'

const query = reactive({ orderNo: '', supplierId: null, orderStatus: null, startTime: null, endTime: null })
const { loading, tableData, pagination, loadData, handleSearch, handlePageChange, handleSizeChange } =
  usePagination((q) => pageOrders({ ...q, ...query }))

function handleReset() {
  query.orderNo = ''
  query.supplierId = null
  query.orderStatus = null
  query.startTime = null
  query.endTime = null
  handleSearch()
}

const supplierMap = ref({})
const warehouseMap = ref({})
const supplierOptions = ref([])
const warehouseOptions = ref([])
const materialOptions = ref([])
const supplierMaterialMap = ref({})

async function loadOptions() {
  const [supRes, whRes] = await Promise.all([
    pageSuppliers({ pageNum: 1, pageSize: 1000 }),
    pageWarehouses({ pageNum: 1, pageSize: 1000 })
  ])
  supplierOptions.value = supRes?.records || []
  warehouseOptions.value = whRes?.records || []
  supplierOptions.value.forEach((s) => (supplierMap.value[s.id] = s.supplierName))
  warehouseOptions.value.forEach((w) => (warehouseMap.value[w.id] = w.warehouseName))
}

const dialogVisible = ref(false)
const submitting = ref(false)
const isEdit = ref(false)
const form = reactive(getDefaultForm())

function getDefaultForm() {
  return {
    id: null, supplierId: null, warehouseId: null,
    remark: '', freightAmount: null,
    itemList: [{ materialId: null, planQty: null, unitPrice: null, taxRate: null, remark: '', itemAmount: null, shareFreight: null, actualUnitCost: null }]
  }
}

const calcResult = reactive({
  itemTotalAmount: 0,
  freightAmount: 0,
  totalAmount: 0
})

function formatNum(val, decimals = 2) {
  return Number(val || 0).toFixed(decimals)
}

function calcTotal() {
  let itemTotal = 0
  form.itemList.forEach(row => {
    const qty = Number(row.planQty || 0)
    const price = Number(row.unitPrice || 0)
    row.itemAmount = formatNum(qty * price, 4)
    itemTotal += qty * price
  })
  const freight = Number(form.freightAmount || 0)
  form.itemList.forEach(row => {
    const qty = Number(row.planQty || 0)
    const price = Number(row.unitPrice || 0)
    const amount = qty * price
    if (itemTotal === 0) {
      row.shareFreight = formatNum(0, 4)
    } else {
      row.shareFreight = formatNum(freight * (amount / itemTotal), 4)
    }
    if (qty > 0) {
      row.actualUnitCost = formatNum(price + Number(row.shareFreight) / qty, 6)
    } else {
      row.actualUnitCost = formatNum(0, 6)
    }
  })
  calcResult.itemTotalAmount = formatNum(itemTotal, 2)
  calcResult.freightAmount = formatNum(freight, 2)
  calcResult.totalAmount = formatNum(itemTotal + freight, 2)
}

async function onSupplierChange() {
  if (form.itemList.length > 1 || (form.itemList.length === 1 && form.itemList[0].materialId)) {
    const confirm = await ElMessageBox.confirm('切换供应商将清空当前明细行，确定继续吗？', '提示', { type: 'warning' })
    if (!confirm) return
  }
  form.itemList = [{ materialId: null, planQty: null, unitPrice: null, taxRate: null, remark: '', itemAmount: null, shareFreight: null, actualUnitCost: null }]
  if (form.supplierId) {
    try {
      const materials = await getSupplierMaterial(form.supplierId) || []
      materialOptions.value = materials
      supplierMaterialMap.value = {}
      materialOptions.value.forEach(m => {
        supplierMaterialMap.value[m.materialId] = m
      })
    } catch (e) {
      materialOptions.value = []
    }
  } else {
    materialOptions.value = []
  }
  calcTotal()
}

function onMaterialChange(row) {
  if (row.materialId && supplierMaterialMap.value[row.materialId]) {
    const material = supplierMaterialMap.value[row.materialId]
    row.unitPrice = material.supplyPrice
    calcTotal()
  }
}

function onPriceChange() {
  calcTotal()
}

function onQtyChange() {
  calcTotal()
}

function onFreightChange() {
  calcTotal()
}

watch(() => form.freightAmount, onFreightChange)

function openAdd() {
  isEdit.value = false
  Object.assign(form, getDefaultForm())
  materialOptions.value = []
  calcTotal()
  dialogVisible.value = true
}

async function openEdit(row) {
  isEdit.value = true
  const detail = await getOrder(row.id)
  const originalItems = detail.itemList?.length ? detail.itemList.map((i) => ({
    materialId: i.materialId,
    planQty: i.planQty,
    unitPrice: i.unitPrice,
    taxRate: i.taxRate,
    remark: i.remark || '',
    itemAmount: i.amount ?? null,
    shareFreight: i.shareFreight ?? null,
    actualUnitCost: i.actualUnitCost ?? null
  })) : [{ materialId: null, planQty: null, unitPrice: null, taxRate: null, remark: '', itemAmount: null, shareFreight: null, actualUnitCost: null }]
  Object.assign(form, {
    id: detail.id || row.id,
    supplierId: detail.supplierId ?? row.supplierId,
    warehouseId: detail.warehouseId ?? row.warehouseId,
    remark: detail.remark ?? row.remark ?? '',
    freightAmount: detail.freightAmount ?? null,
    itemList: []
  })
  if (form.supplierId) {
    try {
      const materials = await getSupplierMaterial(form.supplierId) || []
      materialOptions.value = materials
      supplierMaterialMap.value = {}
      materialOptions.value.forEach(m => {
        supplierMaterialMap.value[m.materialId] = m
      })
    } catch (e) {
      materialOptions.value = []
    }
  }
  form.itemList = originalItems
  calcTotal()
  dialogVisible.value = true
}

function addItem() {
  form.itemList.push({ materialId: null, planQty: null, unitPrice: null, taxRate: null, remark: '', itemAmount: null, shareFreight: null, actualUnitCost: null })
}

function removeItem(idx) {
  form.itemList.splice(idx, 1)
  calcTotal()
}

async function handleSubmit() {
  if (!form.supplierId) { ElMessage.warning('请选择供应商'); return }
  if (!form.warehouseId) { ElMessage.warning('请选择仓库'); return }
  if (!form.itemList.length) { ElMessage.warning('请添加采购明细'); return }
  for (let i = 0; i < form.itemList.length; i++) {
    const item = form.itemList[i]
    if (!item.materialId) { ElMessage.warning(`第${i+1}行请选择物料`); return }
    if (!item.planQty || Number(item.planQty) <= 0) { ElMessage.warning(`第${i+1}行计划数量必须大于0`); return }
    if (!item.unitPrice || Number(item.unitPrice) <= 0) { ElMessage.warning(`第${i+1}行单价必须大于0`); return }
  }
  submitting.value = true
  try {
    const submitData = {
      ...form,
      itemList: form.itemList.map(item => ({
        materialId: item.materialId,
        planQty: Number(item.planQty),
        unitPrice: Number(item.unitPrice),
        taxRate: item.taxRate ? Number(item.taxRate) : null,
        remark: item.remark,
        shareFreight: Number(item.shareFreight || 0),
        actualUnitCost: Number(item.actualUnitCost || 0)
      }))
    }
    await createOrder(submitData)
    ElMessage.success(isEdit.value ? '修改成功' : '新增成功')
    dialogVisible.value = false
    await loadData()
  } catch (error) {
    // 错误已在响应拦截器中弹出
  } finally {
    submitting.value = false
  }
}

async function handleSubmitOrder(row) {
  try {
    await ElMessageBox.confirm(`确定提交订单「${row.orderNo}」审批吗？`, '提示', { type: 'warning' })
    await submitOrder(row.id)
    ElMessage.success('提交成功')
    await loadData()
  } catch (error) {
    // 错误已在响应拦截器中弹出
  }
}

async function handleReceipt(row) {
  try {
    await ElMessageBox.confirm(`确定收货订单「${row.orderNo}」吗？`, '提示', { type: 'warning' })
    await receiptOrder(row.id)
    ElMessage.success('收货成功')
    await loadData()
  } catch (error) {
    // 错误已在响应拦截器中弹出
  }
}

async function handleCancel(row) {
  await ElMessageBox.confirm(`确定取消订单「${row.orderNo}」吗？`, '提示', { type: 'warning' })
  await cancelOrder(row.id)
  ElMessage.success('取消成功')
  await loadData()
}

const auditVisible = ref(false)
const auditSubmitting = ref(false)
const auditForm = reactive({ orderId: null, auditorId: null, auditStatus: 1, auditRemark: '' })

function openAudit(row) {
  auditForm.orderId = row.id
  auditForm.auditorId = null
  auditForm.auditStatus = 1
  auditForm.auditRemark = '同意'
  auditVisible.value = true
}

function onAuditStatusChange() {
  if (auditForm.auditStatus === 1) {
    auditForm.auditRemark = '同意'
  } else {
    auditForm.auditRemark = '不同意'
  }
}

async function submitAudit() {
  auditSubmitting.value = true
  try {
    await auditOrder(auditForm.orderId, { auditStatus: auditForm.auditStatus, auditRemark: auditForm.auditRemark })
    ElMessage.success('审批成功')
    auditVisible.value = false
    await loadData()
  } finally {
    auditSubmitting.value = false
  }
}

const logVisible = ref(false)
const logLoading = ref(false)
const logData = ref([])
const auditStatusOptions = [{ value: 1, label: '通过', type: 'success' }, { value: 2, label: '驳回', type: 'danger' }]

async function openLogs(row) {
  logVisible.value = true
  logLoading.value = true
  try {
    const res = await listAuditLogs(row.id)
    logData.value = Array.isArray(res) ? res : (res?.records || [])
  } finally {
    logLoading.value = false
  }
}

const prepayVisible = ref(false)
const prepaySubmitting = ref(false)
const prepayForm = reactive({ orderId: null, prepayAmount: null, remark: '' })
const prepayList = ref([])
const prepayLoading = ref(false)
const prepayTab = ref('add')
const writeOffForm = reactive({ prepayId: null, itemId: null, amount: null })

function openPrepay(row) {
  prepayForm.orderId = row.id
  prepayForm.prepayAmount = null
  prepayForm.remark = ''
  prepayTab.value = 'add'
  prepayVisible.value = true
  loadPrepayList(row.id)
}

async function loadPrepayList(orderId) {
  prepayLoading.value = true
  try {
    const res = await pagePrepay({ orderId, pageNum: 1, pageSize: 100 })
    prepayList.value = res?.records || []
  } finally {
    prepayLoading.value = false
  }
}

async function submitPrepay() {
  if (!prepayForm.prepayAmount) { ElMessage.warning('请输入预付款金额'); return }
  prepaySubmitting.value = true
  try {
    await prepay({ ...prepayForm })
    ElMessage.success('预付款登记成功')
    prepayForm.prepayAmount = null
    prepayForm.remark = ''
    await loadPrepayList(prepayForm.orderId)
  } finally {
    prepaySubmitting.value = false
  }
}

async function submitWriteOff() {
  if (!writeOffForm.prepayId || !writeOffForm.itemId || !writeOffForm.amount) {
    ElMessage.warning('请完整填写核销信息')
    return
  }
  await writeOffPrepay(writeOffForm.prepayId, writeOffForm.amount, writeOffForm.itemId)
  ElMessage.success('核销成功')
  writeOffForm.prepayId = null
  writeOffForm.itemId = null
  writeOffForm.amount = null
  await loadPrepayList(prepayForm.orderId)
}

const importVisible = ref(false)
const importFile = ref(null)
const importing = ref(false)

function handleFileChange(file) {
  importFile.value = file.raw
}

async function handleImport() {
  if (!importFile.value) { ElMessage.warning('请先选择文件'); return }
  importing.value = true
  try {
    await importOrders(importFile.value)
    ElMessage.success('导入成功')
    importVisible.value = false
    importFile.value = null
    await loadData()
  } finally {
    importing.value = false
  }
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
        <el-form-item label="订单号">
          <el-input v-model="query.orderNo" placeholder="订单编号" clearable style="width:180px" @keyup.enter="handleSearch()" />
        </el-form-item>
        <el-form-item label="供应商">
          <el-select v-model="query.supplierId" placeholder="全部" clearable filterable style="width:180px">
            <el-option v-for="s in supplierOptions" :key="s.id" :label="s.supplierName" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.orderStatus" placeholder="全部" clearable style="width:130px">
            <el-option v-for="s in purchaseStatusOptions" :key="s.value" :label="s.label" :value="s.value" />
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
        <span class="title">采购订单</span>
        <div>
          <el-button v-permission="'purchase:order:add'" type="primary" @click="openAdd"><el-icon><Plus /></el-icon> 新增</el-button>
          <el-button v-permission="'purchase:order:import'" @click="importVisible = true"><el-icon><Upload /></el-icon> 导入</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="tableData" stripe>
        <el-table-column prop="orderNo" label="订单号" min-width="160" />
        <el-table-column label="供应商" min-width="160">
          <template #default="{ row }">{{ supplierMap[row.supplierId] || row.supplierId }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="purchaseStatusOptions.find(i=>i.value===row.orderStatus)?.type" size="small">{{ purchaseStatusLabels(row.orderStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="totalAmount" label="总金额" width="120" align="right" />
        <el-table-column prop="estimatedArrivalTime" label="预计到货" min-width="160" />
        <el-table-column prop="createTime" label="创建时间" min-width="160" />
        <el-table-column label="操作" fixed="right">
          <template #default="{ row }">
            <div style="display:flex; gap:4px; align-items:center; flex-wrap:nowrap">
              <el-button v-if="row.orderStatus === 1" v-permission="'purchase:order:submit'" size="small" type="primary" @click="handleSubmitOrder(row)">提交</el-button>
              <el-button v-if="row.orderStatus === 1" v-permission="'purchase:order:edit'" size="small" type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button v-if="row.orderStatus === 2" v-permission="'purchase:order:review'" size="small" type="warning" @click="openAudit(row)">审批</el-button>
              <el-button v-if="row.orderStatus === 3" v-permission="'purchase:order:review'" size="small" type="success" @click="handleReceipt(row)">收货</el-button>
              <el-button v-if="row.orderStatus === 3" v-permission="'purchase:order:detail'" size="small" type="primary" @click="openPrepay(row)">预付款</el-button>
              <el-button v-permission="'purchase:order:detail'" size="small" type="info" @click="openLogs(row)">审批记录</el-button>
              <el-button v-if="[1,2,3].includes(row.orderStatus)" v-permission="'purchase:order:delete'" size="small" type="danger" @click="handleCancel(row)">取消</el-button>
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

    <!-- 新增/编辑 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑采购订单' : '新增采购订单'" width="980px" destroy-on-close>
      <el-form :model="form" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="供应商" required>
              <el-select v-model="form.supplierId" placeholder="选择供应商" filterable style="width:100%" @change="onSupplierChange">
                <el-option v-for="s in supplierOptions" :key="s.id" :label="s.supplierName" :value="s.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="仓库" required>
              <el-select v-model="form.warehouseId" placeholder="选择仓库" style="width:100%">
                <el-option v-for="w in warehouseOptions" :key="w.id" :label="w.warehouseName" :value="w.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="物流费用">
              <el-input-number v-model="form.freightAmount" :precision="2" :min="0" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="采购明细">
          <el-table :data="form.itemList" border size="small">
            <el-table-column label="物料" min-width="220">
              <template #default="{ row }">
                <el-select v-model="row.materialId" placeholder="选择物料" filterable style="width:100%" @change="onMaterialChange(row)">
                  <el-option v-for="m in materialOptions" :key="m.materialId" :label="`${m.materialCode} - ${m.materialName}`" :value="m.materialId" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="计划数量" width="120">
              <template #default="{ row }">
                <el-input-number v-model="row.planQty" :precision="4" :min="0" controls-position="right" size="small" style="width:100%" @change="onQtyChange" />
              </template>
            </el-table-column>
            <el-table-column label="单价" width="120">
              <template #default="{ row }">
                <el-input-number v-model="row.unitPrice" :precision="4" :min="0" controls-position="right" size="small" style="width:100%" @change="onPriceChange" />
              </template>
            </el-table-column>
            <el-table-column label="物料小计" width="130" align="right">
              <template #default="{ row }">
                <span style="color:var(--color-primary);font-weight:500">{{ row.itemAmount || 0 }}</span>
              </template>
            </el-table-column>
            <el-table-column label="分摊物流" width="120" align="right">
              <template #default="{ row }">
                <span>{{ row.shareFreight || 0 }}</span>
              </template>
            </el-table-column>
            <el-table-column label="实际入库成本" width="140" align="right">
              <template #default="{ row }">
                <span style="color:var(--color-success);font-weight:500">{{ row.actualUnitCost || 0 }}</span>
              </template>
            </el-table-column>
            <el-table-column label="税率" width="100">
              <template #default="{ row }">
                <el-input-number v-model="row.taxRate" :precision="4" :min="0" controls-position="right" size="small" style="width:100%" />
              </template>
            </el-table-column>
            <el-table-column label="备注" min-width="100">
              <template #default="{ row }">
                <el-input v-model="row.remark" size="small" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80" fixed="right">
              <template #default="{ $index }">
                <el-button link type="danger" size="small" @click="removeItem($index)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-button style="margin-top:8px" size="small" @click="addItem"><el-icon><Plus /></el-icon> 添加行</el-button>
        </el-form-item>
        <div style="padding:12px;background:var(--bg-surface);border-radius:var(--radius-md);margin-top:8px">
          <el-row :gutter="32">
            <el-col :span="8" style="text-align:right">
              <span style="color:var(--text-secondary);margin-right:8px">物料合计：</span>
              <span style="font-size:16px;font-weight:600;color:var(--text-primary)">¥ {{ calcResult.itemTotalAmount }}</span>
            </el-col>
            <el-col :span="8" style="text-align:right">
              <span style="color:var(--text-secondary);margin-right:8px">物流费：</span>
              <span style="font-size:16px;font-weight:600;color:var(--text-primary)">¥ {{ calcResult.freightAmount }}</span>
            </el-col>
            <el-col :span="8" style="text-align:right">
              <span style="color:var(--text-secondary);margin-right:8px">应付总金额：</span>
              <span style="font-size:20px;font-weight:700;color:var(--color-primary)">¥ {{ calcResult.totalAmount }}</span>
            </el-col>
          </el-row>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 审批 -->
    <el-dialog v-model="auditVisible" title="订单审批" width="480px" destroy-on-close>
      <el-form :model="auditForm" label-width="100px">
        <el-form-item label="审批结果" required>
          <el-radio-group v-model="auditForm.auditStatus" @change="onAuditStatusChange">
            <el-radio v-for="s in auditStatusOptions" :key="s.value" :value="s.value">{{ s.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审批意见">
          <el-input v-model="auditForm.auditRemark" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="auditVisible = false">取消</el-button>
        <el-button type="primary" :loading="auditSubmitting" @click="submitAudit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 审批记录 -->
    <el-drawer v-model="logVisible" title="审批记录" size="500px">
      <el-timeline v-loading="logLoading">
        <el-timeline-item
          v-for="log in logData"
          :key="log.id"
          :timestamp="log.auditTime"
          :type="log.auditStatus === 1 ? 'success' : 'danger'"
        >
          <h4>审批人 {{ log.auditorName || '系统用户' }} - {{ auditStatusOptions.find(i=>i.value===log.auditStatus)?.label }}</h4>
          <p v-if="log.auditRemark">{{ log.auditRemark }}</p>
        </el-timeline-item>
      </el-timeline>
      <div v-if="!logLoading && !logData.length" style="text-align:center;color:var(--text-secondary)">
        暂无审批记录
      </div>
    </el-drawer>

    <!-- 预付款 -->
    <el-dialog v-model="prepayVisible" title="预付款管理" width="780px" destroy-on-close>
      <el-tabs v-model="prepayTab">
        <el-tab-pane label="新增预付款" name="add">
          <el-form :model="prepayForm" label-width="110px">
            <el-form-item label="预付款金额" required>
              <el-input-number v-model="prepayForm.prepayAmount" :precision="2" :min="0.01" controls-position="right" style="width:100%" />
            </el-form-item>
            <el-form-item label="备注">
              <el-input v-model="prepayForm.remark" type="textarea" :rows="2" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="prepaySubmitting" @click="submitPrepay">登记</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
        <el-tab-pane label="预付款列表" name="list">
          <el-table v-loading="prepayLoading" :data="prepayList" stripe size="small">
            <el-table-column prop="id" label="ID" width="60" />
            <el-table-column prop="prepayAmount" label="预付金额" width="120" align="right" />
            <el-table-column prop="writeOffAmount" label="已核销" width="120" align="right" />
            <el-table-column prop="prepayStatus" label="状态" width="100" />
            <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
          </el-table>
          <div style="margin-top:16px;padding-top:16px;border-top:1px solid var(--border-base)">
            <h4 style="margin-bottom:12px;color:var(--text-primary)">核销操作</h4>
            <el-form :model="writeOffForm" label-width="100px" inline>
              <el-form-item label="预付款ID">
                <el-input-number v-model="writeOffForm.prepayId" :min="1" controls-position="right" style="width:140px" />
              </el-form-item>
              <el-form-item label="明细ID">
                <el-input-number v-model="writeOffForm.itemId" :min="1" controls-position="right" style="width:140px" />
              </el-form-item>
              <el-form-item label="核销金额">
                <el-input-number v-model="writeOffForm.amount" :precision="2" :min="0.01" controls-position="right" style="width:140px" />
              </el-form-item>
              <el-form-item>
                <el-button v-permission="'purchase:order:detail'" type="primary" @click="submitWriteOff">核销</el-button>
              </el-form-item>
            </el-form>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>

    <!-- 导入 -->
    <el-dialog v-model="importVisible" title="导入采购订单" width="440px" destroy-on-close>
      <el-upload :auto-upload="false" :limit="1" accept=".xlsx,.xls" :on-change="handleFileChange" drag>
        <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
        <div class="el-upload__text">将文件拖到此处，或<em>点击选择</em></div>
        <template #tip><div class="el-upload__tip">仅支持 .xlsx / .xls 格式</div></template>
      </el-upload>
      <template #footer>
        <el-button @click="importVisible = false">取消</el-button>
        <el-button type="primary" :loading="importing" @click="handleImport">开始导入</el-button>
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
