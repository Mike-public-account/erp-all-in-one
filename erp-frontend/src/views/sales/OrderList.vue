<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePagination } from '@/composables/usePagination'
import {
  pageOrders, getOrder, createOrder, cancelOrder, shipOrder, shipOrderFull, paymentOrder,
  creditWarning, exportOrders, getGross, importOrders
} from '@/api/sales'
import { pageCustomers } from '@/api/base/customer'
import { pageWarehouses } from '@/api/base/warehouse'
import { pageMaterials } from '@/api/base/material'
import { salesStatusOptions, salesStatusLabel, paymentStatusOptions, paymentStatusLabel } from '@/utils/dict'

const activeTab = ref('all')
const query = reactive({ orderNo: '', customerId: null, orderStatus: null, startTime: null, endTime: null })
const { loading, tableData, pagination, loadData, handleSearch, handlePageChange, handleSizeChange } =
  usePagination((q) => {
    const fn = activeTab.value === 'credit' ? creditWarning : pageOrders
    return fn({ ...q, ...query })
  })

function handleReset() {
  query.orderNo = ''
  query.customerId = null
  query.orderStatus = null
  query.startTime = null
  query.endTime = null
  handleSearch()
}

function switchTab(tab) {
  activeTab.value = tab
  handleSearch()
}

const customerMap = ref({})
const customerOptions = ref([])
const warehouseOptions = ref([])
const materialOptions = ref([])

async function loadOptions() {
  const [cusRes, whRes, matRes] = await Promise.all([
    pageCustomers({ pageNum: 1, pageSize: 1000 }),
    pageWarehouses({ pageNum: 1, pageSize: 1000 }),
    pageMaterials({ pageNum: 1, pageSize: 1000 })
  ])
  customerOptions.value = cusRes?.records || []
  warehouseOptions.value = whRes?.records || []
  materialOptions.value = matRes?.records || []
  customerOptions.value.forEach((c) => (customerMap.value[c.id] = c.customerName))
}

// 新增
const dialogVisible = ref(false)
const submitting = ref(false)
const form = reactive(getDefaultForm())

function getDefaultForm() {
  return {
    customerId: null,
    warehouseId: null,
    discountAmount: null,
    remark: '',
    itemList: [{ materialId: null, planQty: null, unitPrice: null, taxRate: null, remark: '' }]
  }
}

function openAdd() {
  Object.assign(form, getDefaultForm())
  dialogVisible.value = true
}

function addItem() {
  form.itemList.push({ materialId: null, planQty: null, unitPrice: null, taxRate: null, remark: '' })
}

function removeItem(idx) {
  form.itemList.splice(idx, 1)
}

async function handleSubmit() {
  if (!form.customerId || !form.warehouseId) { ElMessage.warning('请选择客户和仓库'); return }
  if (!form.itemList.length || form.itemList.some((i) => !i.materialId || !i.planQty || !i.unitPrice)) {
    ElMessage.warning('请完整填写明细')
    return
  }
  submitting.value = true
  try {
    await createOrder({ ...form })
    ElMessage.success('新增成功')
    dialogVisible.value = false
    await loadData()
  } catch (error) {
    // 错误已在响应拦截器中弹出
  } finally {
    submitting.value = false
  }
}

async function handleCancel(row) {
  try {
    await ElMessageBox.confirm(`确定取消订单「${row.orderNo}」吗？`, '提示', { type: 'warning' })
    await cancelOrder(row.id)
    ElMessage.success('取消成功')
    await loadData()
  } catch (error) {
    // 错误已在响应拦截器中弹出
  }
}

// 发货
const shipVisible = ref(false)
const shipSubmitting = ref(false)
const shipForm = reactive({ orderId: null, warehouseId: null, logisticsCompany: '', trackingNo: '', freightAmount: null, itemList: [] })

async function openShip(row) {
  shipForm.orderId = row.id
  shipForm.warehouseId = null
  shipForm.logisticsCompany = ''
  shipForm.trackingNo = ''
  shipForm.freightAmount = null
  shipForm.itemList = []
  // 获取订单详情，构建出库明细
  try {
    const detail = await getOrder(row.id)
    const items = detail.itemList || []
    shipForm.itemList = items.map(item => ({
      itemId: item.id,
      shipQty: item.planQty - (item.shippedQty || 0)
    }))
    // 默认使用订单的仓库
    if (detail.warehouseId) {
      shipForm.warehouseId = detail.warehouseId
    }
  } catch (e) {
    ElMessage.warning('加载订单明细失败')
  }
  shipVisible.value = true
}

async function submitShip() {
  if (!shipForm.warehouseId) { ElMessage.warning('请选择仓库'); return }
  if (!shipForm.logisticsCompany) { ElMessage.warning('请输入物流公司'); return }
  if (!shipForm.itemList.length) { ElMessage.warning('订单无出库明细'); return }
  shipSubmitting.value = true
  try {
    await shipOrderFull(shipForm)
    ElMessage.success('发货成功')
    shipVisible.value = false
    await loadData()
  } catch (error) {
    // 拦截器已处理错误提示，此处不需要重复提示
    console.error('submitShip error:', error)
  } finally {
    shipSubmitting.value = false
  }
}

// 收款
const payVisible = ref(false)
const paySubmitting = ref(false)
const payForm = reactive({ orderId: null, payAmount: null, remark: '' })

function openPay(row) {
  payForm.orderId = row.id
  payForm.payAmount = null
  payForm.remark = ''
  payVisible.value = true
}

async function submitPay() {
  if (!payForm.payAmount) { ElMessage.warning('请输入收款金额'); return }
  paySubmitting.value = true
  try {
    await paymentOrder(payForm.orderId, { ...payForm })
    ElMessage.success('收款成功')
    payVisible.value = false
    await loadData()
  } finally {
    paySubmitting.value = false
  }
}

// 毛利查询
async function handleGross(row) {
  const gross = await getGross(row.id)
  ElMessageBox.alert(`订单「${row.orderNo}」毛利：¥ ${gross}`, '毛利查询', { confirmButtonText: '知道了' })
}

// 导入导出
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

async function handleExport() {
  try {
    await exportOrders({ ...query, pageNum: 1, pageSize: 1000 })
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
        <el-form-item label="订单号">
          <el-input v-model="query.orderNo" placeholder="订单编号" clearable style="width:180px" @keyup.enter="handleSearch()" />
        </el-form-item>
        <el-form-item label="客户">
          <el-select v-model="query.customerId" placeholder="全部" clearable filterable style="width:180px">
            <el-option v-for="c in customerOptions" :key="c.id" :label="c.customerName" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="订单状态">
          <el-select v-model="query.orderStatus" placeholder="全部" clearable style="width:130px">
            <el-option v-for="s in salesStatusOptions" :key="s.value" :label="s.label" :value="s.value" />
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
        <el-tabs v-model="activeTab" @tab-change="switchTab" style="flex:1">
          <el-tab-pane label="全部订单" name="all" />
          <el-tab-pane label="信用预警" name="credit" />
        </el-tabs>
        <div>
          <el-button v-permission="'sales:order:add'" type="primary" @click="openAdd"><el-icon><Plus /></el-icon> 新增</el-button>
          <el-button v-permission="'sales:order:detail'" @click="importVisible = true"><el-icon><Upload /></el-icon> 导入</el-button>
          <el-button v-permission="'sales:order:detail'" @click="handleExport"><el-icon><Download /></el-icon> 导出</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="tableData" stripe>
        <el-table-column prop="orderNo" label="订单号" min-width="160" />
        <el-table-column label="客户" min-width="160">
          <template #default="{ row }">{{ customerMap[row.customerId] || row.customerId }}</template>
        </el-table-column>
        <el-table-column label="订单状态" width="100">
          <template #default="{ row }">
            <el-tag :type="salesStatusOptions.find(i=>i.value===row.orderStatus)?.type" size="small">{{ salesStatusLabel(row.orderStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="收款状态" width="100">
          <template #default="{ row }">
            <el-tag :type="paymentStatusOptions.find(i=>i.value===row.paymentStatus)?.type" size="small">{{ paymentStatusLabel(row.paymentStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="totalAmount" label="总金额" width="120" align="right" />
        <el-table-column prop="discountAmount" label="折扣" width="100" align="right" />
        <el-table-column prop="actualAmount" label="实付" width="120" align="right" />
        <el-table-column prop="createTime" label="创建时间" min-width="160" />
        <el-table-column label="操作" fixed="right">
          <template #default="{ row }">
            <div style="display:flex; gap:4px; align-items:center; flex-wrap:nowrap">
              <el-button v-if="row.orderStatus === 2" v-permission="'sales:order:submit'" size="small" type="primary" @click="openShip(row)">发货</el-button>
              <el-button v-if="row.orderStatus !== 6 && row.paymentStatus !== 3" v-permission="'sales:order:review'" size="small" type="success" @click="openPay(row)">收款</el-button>
              <el-button v-permission="'sales:order:detail'" size="small" type="info" @click="handleGross(row)">毛利</el-button>
              <el-button v-if="row.orderStatus === 2" v-permission="'sales:order:delete'" size="small" type="danger" @click="handleCancel(row)">取消</el-button>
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
    <el-dialog v-model="dialogVisible" title="新增销售订单" width="900px" destroy-on-close>
      <el-form :model="form" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="客户" required>
              <el-select v-model="form.customerId" placeholder="选择客户" filterable style="width:100%">
                <el-option v-for="c in customerOptions" :key="c.id" :label="c.customerName" :value="c.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发货仓库" required>
              <el-select v-model="form.warehouseId" placeholder="选择仓库" style="width:100%">
                <el-option v-for="w in warehouseOptions" :key="w.id" :label="w.warehouseName" :value="w.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="折扣金额">
              <el-input-number v-model="form.discountAmount" :precision="2" :min="0" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="销售明细">
          <el-table :data="form.itemList" border size="small">
            <el-table-column label="物料" min-width="200">
              <template #default="{ row }">
                <el-select v-model="row.materialId" placeholder="选择成品" filterable style="width:100%">
                  <el-option v-for="m in materialOptions.filter(m=>m.materialType===3)" :key="m.id" :label="`${m.materialCode} - ${m.materialName}`" :value="m.id" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="数量" width="140">
              <template #default="{ row }">
                <el-input-number v-model="row.planQty" :precision="4" :min="0" controls-position="right" size="small" style="width:100%" />
              </template>
            </el-table-column>
            <el-table-column label="单价" width="140">
              <template #default="{ row }">
                <el-input-number v-model="row.unitPrice" :precision="4" :min="0" controls-position="right" size="small" style="width:100%" />
              </template>
            </el-table-column>
            <el-table-column label="税率" width="120">
              <template #default="{ row }">
                <el-input-number v-model="row.taxRate" :precision="4" :min="0" controls-position="right" size="small" style="width:100%" />
              </template>
            </el-table-column>
            <el-table-column label="备注" min-width="120">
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
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 发货 -->
    <el-dialog v-model="shipVisible" title="订单发货" width="520px" destroy-on-close>
      <el-form :model="shipForm" label-width="100px">
        <el-form-item label="发货仓库" required>
          <el-select v-model="shipForm.warehouseId" placeholder="选择仓库" style="width:100%">
            <el-option v-for="w in warehouseOptions" :key="w.id" :label="w.warehouseName" :value="w.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="物流公司" required>
          <el-input v-model="shipForm.logisticsCompany" placeholder="请输入物流公司名称" style="width:100%" />
        </el-form-item>
        <el-form-item label="运单号">
          <el-input v-model="shipForm.trackingNo" placeholder="请输入运单号" style="width:100%" />
        </el-form-item>
        <el-form-item label="运费金额">
          <el-input-number v-model="shipForm.freightAmount" :precision="2" :min="0" controls-position="right" style="width:100%" placeholder="实际运费" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="shipVisible = false">取消</el-button>
        <el-button type="primary" :loading="shipSubmitting" @click="submitShip">确认发货</el-button>
      </template>
    </el-dialog>

    <!-- 收款 -->
    <el-dialog v-model="payVisible" title="订单收款" width="440px" destroy-on-close>
      <el-form :model="payForm" label-width="100px">
        <el-form-item label="收款金额" required>
          <el-input-number v-model="payForm.payAmount" :precision="2" :min="0.01" controls-position="right" style="width:100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="payForm.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="payVisible = false">取消</el-button>
        <el-button type="primary" :loading="paySubmitting" @click="submitPay">确认收款</el-button>
      </template>
    </el-dialog>

    <!-- 导入 -->
    <el-dialog v-model="importVisible" title="导入销售订单" width="440px" destroy-on-close>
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
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; gap: 16px; }
.toolbar .title { font-size: 15px; font-weight: 500; color: var(--text-primary); }
.pagination { margin-top: 16px; justify-content: flex-end; }
</style>
