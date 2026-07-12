<script setup>
import { ref, reactive, onMounted, nextTick, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as echarts from 'echarts'
import { usePagination } from '@/composables/usePagination'
import {
  pageMaterials, addMaterial, updateMaterial, deleteMaterial,
  getStockSummary, importMaterials, exportMaterials,
  getMaterialSuppliers, bindMaterialSuppliers,
  getMaterialPriceTrend
} from '@/api/base/material'
import { pageSuppliers } from '@/api/base/supplier'
import { materialTypeOptions, materialTypeLabel, statusOptions, statusLabel } from '@/utils/dict'

const query = reactive({ keyword: '', materialType: null, status: null })
const { loading, tableData, pagination, loadData, handleSearch, handlePageChange, handleSizeChange } =
  usePagination((q) => pageMaterials({ ...q, ...query }))

function handleReset() {
  query.keyword = ''
  query.materialType = null
  query.status = null
  handleSearch()
}

const supplierOptions = ref([])
const supplierMap = ref({})

async function loadSupplierOptions() {
  const res = await pageSuppliers({ pageNum: 1, pageSize: 1000 })
  supplierOptions.value = res?.records || []
  supplierOptions.value.forEach((s) => (supplierMap.value[s.id] = s.supplierName))
}

const dialogVisible = ref(false)
const detailDialogVisible = ref(false)
const submitting = ref(false)
const isEdit = ref(false)
const form = reactive(getDefaultForm())
const detailForm = reactive(getDefaultForm())

function getDefaultForm() {
  return {
    id: null, materialCode: '', materialName: '', materialType: null, unit: '', spec: '',
    safetyStock: null, status: 1, supplierList: []
  }
}

function getDefaultSupplierRow() {
  return { supplierId: null, leadDay: null, minOrderQty: null, isMain: 0, remark: '' }
}

function openAdd() {
  isEdit.value = false
  Object.assign(form, getDefaultForm())
  dialogVisible.value = true
}

async function openDetail(row) {
  try {
    const res = await getMaterialSuppliers(row.id) || []
    Object.assign(detailForm, {
      id: row.id, materialCode: row.materialCode, materialName: row.materialName,
      materialType: row.materialType, unit: row.unit, spec: row.spec,
      safetyStock: row.safetyStock, status: row.status,
      supplierList: res.map(s => ({
        supplierId: s.supplierId,
        supplierName: s.supplierName,
        supplierCode: s.supplierCode,
        leadDay: s.leadDay,
        minOrderQty: s.minOrderQty,
        isMain: s.isMain,
        remark: s.remark || ''
      }))
    })
    detailDialogVisible.value = true
  } catch (e) {
    ElMessage.error('获取详情失败')
  }
}

async function openEdit(row) {
  isEdit.value = true
  Object.assign(form, {
    id: row.id, materialCode: row.materialCode, materialName: row.materialName,
    materialType: row.materialType, unit: row.unit, spec: row.spec,
    safetyStock: row.safetyStock, status: row.status,
    supplierList: []
  })
  try {
      const suppliers = await getMaterialSuppliers(row.id) || []
      form.supplierList = suppliers.map(s => ({
        supplierId: s.supplierId,
        leadDay: s.leadDay,
        minOrderQty: s.minOrderQty,
        isMain: s.isMain,
        remark: s.remark || ''
      }))
    } catch (e) {
      form.supplierList = []
    }
  dialogVisible.value = true
}

function addSupplierRow() {
  form.supplierList.push(getDefaultSupplierRow())
}

function removeSupplierRow(idx) {
  form.supplierList.splice(idx, 1)
}

async function handleSubmit() {
  submitting.value = true
  try {
    if (isEdit.value) {
      await updateMaterial(form.id, { ...form })
      if (form.supplierList.length) {
        await bindMaterialSuppliers(form.id, { list: form.supplierList })
      }
      ElMessage.success('修改成功')
    } else {
      const res = await addMaterial({ ...form })
      if (form.supplierList.length) {
        await bindMaterialSuppliers(res, { list: form.supplierList })
      }
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    await loadData()
  } catch (error) {
    // 错误已在响应拦截器中弹出，此处只需阻止错误向上传播
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确定删除物料「${row.materialName}」吗？`, '提示', { type: 'warning' })
  await deleteMaterial(row.id)
  ElMessage.success('删除成功')
  await loadData()
}

const stockVisible = ref(false)
const stockLoading = ref(false)
const stockData = ref(null)

async function openStock(row) {
  stockVisible.value = true
  stockLoading.value = true
  try {
    stockData.value = { materialName: row.materialName, materialCode: row.materialCode, ...(await getStockSummary(row.id)) }
  } finally {
    stockLoading.value = false
  }
}

const priceVisible = ref(false)
const priceLoading = ref(false)
const priceData = ref([])
const currentMaterial = ref(null)
const chartRef = ref(null)
let chartInstance = null

async function openPrice(row) {
  currentMaterial.value = row
  priceVisible.value = true
  priceLoading.value = true
  try {
    const res = await getMaterialPriceTrend(row.id)
    priceData.value = Array.isArray(res) ? res : (res?.records || [])
  } finally {
    priceLoading.value = false
  }
}

function initChart() {
  if (!chartRef.value) return
  if (chartInstance) {
    chartInstance.dispose()
  }
  chartInstance = echarts.init(chartRef.value)
  updateChart()
}

function updateChart() {
  if (!chartInstance || !priceData.value.length) return

  // 按客户/供应商分组
  const partners = [...new Set(priceData.value.map(item => item.supplierName))]
  const dates = [...new Set(priceData.value.map(item => item.date))].sort()

  const series = partners.map(partner => {
    const data = dates.map(date => {
      const item = priceData.value.find(d => d.date === date && d.supplierName === partner)
      return item ? Number(item.avgUnitPrice) : null
    })
    return {
      name: partner,
      type: 'line',
      data: data,
      smooth: true,
      symbol: 'circle',
      symbolSize: 6,
      lineStyle: { width: 2 },
      emphasis: { focus: 'series' }
    }
  })

  const option = {
    tooltip: {
      trigger: 'axis',
      formatter: function(params) {
        let result = `<div style="font-weight:bold;margin-bottom:8px">${params[0].axisValue}</div>`
        params.forEach(param => {
          if (param.value !== null) {
            result += `<div style="display:flex;align-items:center;margin:4px 0">
              <span style="display:inline-block;width:10px;height:10px;border-radius:50%;background:${param.color};margin-right:8px"></span>
              <span>${param.seriesName}: ¥${param.value}</span>
            </div>`
          }
        })
        return result
      }
    },
    legend: {
      data: partners,
      bottom: 0,
      type: 'scroll'
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '15%',
      top: '10%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: dates,
      axisLabel: {
        rotate: 45,
        fontSize: 11
      }
    },
    yAxis: {
      type: 'value',
      axisLabel: {
        formatter: '¥{value}'
      }
    },
    series: series
  }

  chartInstance.setOption(option)
}

watch(priceData, () => {
  nextTick(() => {
    initChart()
  })
}, { deep: true })

watch(priceVisible, (val) => {
  if (val) {
    nextTick(() => {
      initChart()
    })
  } else {
    if (chartInstance) {
      chartInstance.dispose()
      chartInstance = null
    }
  }
})

const importVisible = ref(false)
const importFile = ref(null)
const importing = ref(false)

function handleFileChange(file) {
  importFile.value = file.raw
}

async function handleImport() {
  if (!importFile.value) {
    ElMessage.warning('请先选择文件')
    return
  }
  importing.value = true
  try {
    await importMaterials(importFile.value)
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
    await exportMaterials({ ...query, pageNum: 1, pageSize: 1000 })
    ElMessage.success('导出成功')
  } catch (e) {
    ElMessage.error('导出失败，请重试')
  }
}

onMounted(() => {
  loadData()
  loadSupplierOptions()
})
</script>

<template>
  <div class="page">
    <div class="card search-bar">
      <el-form inline>
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" placeholder="编码/名称" clearable style="width:200px" @keyup.enter="handleSearch()" />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="query.materialType" placeholder="全部" clearable style="width:120px">
            <el-option v-for="t in materialTypeOptions" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width:120px">
            <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch()">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card">
      <div class="toolbar">
        <span class="title">物料列表</span>
        <div>
          <el-button v-permission="'base:material:add'" type="primary" @click="openAdd"><el-icon><Plus /></el-icon> 新增</el-button>
          <el-button v-permission="'base:material:add'" @click="importVisible = true"><el-icon><Upload /></el-icon> 导入</el-button>
          <el-button v-permission="'base:material:export'" @click="handleExport"><el-icon><Download /></el-icon> 导出</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="tableData" stripe>
        <el-table-column prop="materialCode" label="物料编码" min-width="130" />
        <el-table-column prop="materialName" label="物料名称" min-width="160" />
        <el-table-column label="类型" width="90">
          <template #default="{ row }"><el-tag :type="materialTypeOptions.find(i=>i.value===row.materialType)?.type" size="small">{{ materialTypeLabel(row.materialType) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="spec" label="规格" min-width="140" show-overflow-tooltip />
        <el-table-column prop="unit" label="单位" width="70" />
        <el-table-column prop="currentStock" label="当前库存" width="100" align="right" />
        <el-table-column prop="lockedStock" label="锁定库存" width="100" align="right" />
        <el-table-column prop="safetyStock" label="安全库存" width="110" align="right" />
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'info'">{{ statusLabel(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="320" fixed="right">
          <template #default="{ row }">
            <div style="display:flex; gap:4px; align-items:center; flex-wrap:nowrap">
              <el-button v-permission="'base:material:detail'" size="small" type="primary" @click="openDetail(row)">详情</el-button>
              <el-button v-permission="'base:material:stock'" size="small" type="info" @click="openStock(row)">库存</el-button>
              <el-button v-permission="'base:material:price'" size="small" type="info" @click="openPrice(row)">价格趋势</el-button>
              <el-button v-permission="'base:material:edit'" size="small" type="success" @click="openEdit(row)">编辑</el-button>
              <el-button v-permission="'base:material:delete'" size="small" type="danger" @click="handleDelete(row)">删除</el-button>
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
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑物料' : '新增物料'" width="700px" destroy-on-close>
      <el-form :model="form" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="物料编码" required><el-input v-model="form.materialCode" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="物料名称" required><el-input v-model="form.materialName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="物料类型" required>
            <el-select v-model="form.materialType" placeholder="请选择" style="width:100%">
              <el-option v-for="t in materialTypeOptions" :key="t.value" :label="t.label" :value="t.value" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="计量单位" required><el-input v-model="form.unit" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="规格"><el-input v-model="form.spec" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="安全库存"><el-input-number v-model="form.safetyStock" :precision="4" :min="0" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="状态">
            <el-radio-group v-model="form.status">
              <el-radio v-for="s in statusOptions" :key="s.value" :value="s.value">{{ s.label }}</el-radio>
            </el-radio-group>
          </el-form-item></el-col>
        </el-row>
        <el-form-item label="供货供应商">
          <el-table :data="form.supplierList" border size="small">
            <el-table-column label="供应商" min-width="160">
              <template #default="{ row }">
                <el-select v-model="row.supplierId" placeholder="选择供应商" filterable style="width:100%" size="small">
                  <el-option v-for="s in supplierOptions" :key="s.id" :label="s.supplierName" :value="s.id" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="交期(天)" width="100">
              <template #default="{ row }">
                <el-input-number v-model="row.leadDay" :min="0" controls-position="right" size="small" style="width:100%" />
              </template>
            </el-table-column>
            <el-table-column label="最小起订量" width="120">
              <template #default="{ row }">
                <el-input-number v-model="row.minOrderQty" :precision="4" :min="0" controls-position="right" size="small" style="width:100%" />
              </template>
            </el-table-column>
            <el-table-column label="主供应商" width="100">
              <template #default="{ row }">
                <el-radio-group v-model="row.isMain">
                  <el-radio :value="1">是</el-radio>
                  <el-radio :value="0">否</el-radio>
                </el-radio-group>
              </template>
            </el-table-column>
            <el-table-column label="备注" min-width="120">
              <template #default="{ row }">
                <el-input v-model="row.remark" size="small" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80" fixed="right">
              <template #default="{ $index }">
                <el-button link type="danger" size="small" @click="removeSupplierRow($index)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-button style="margin-top:8px" size="small" @click="addSupplierRow"><el-icon><Plus /></el-icon> 添加供应商</el-button>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">保存</el-button>
      </template>
    </el-dialog>

    <!-- 库存摘要 -->
    <el-dialog v-model="stockVisible" title="库存摘要" width="560px" destroy-on-close>
      <div v-loading="stockLoading">
        <el-descriptions v-if="stockData" :column="2" border>
          <el-descriptions-item label="物料编码">{{ stockData.materialCode }}</el-descriptions-item>
          <el-descriptions-item label="物料名称">{{ stockData.materialName }}</el-descriptions-item>
          <el-descriptions-item label="当前库存">{{ stockData.currentStock }}</el-descriptions-item>
          <el-descriptions-item label="锁定库存">{{ stockData.lockedStock }}</el-descriptions-item>
          <el-descriptions-item label="可用库存"><span style="color:var(--color-success)">{{ (stockData.currentStock || 0) - (stockData.lockedStock || 0) }}</span></el-descriptions-item>
          <el-descriptions-item label="安全库存">{{ stockData.safetyStock }}</el-descriptions-item>
          <el-descriptions-item label="累计入库">{{ stockData.totalInQty }}</el-descriptions-item>
          <el-descriptions-item label="累计出库">{{ stockData.totalOutQty }}</el-descriptions-item>
        </el-descriptions>
      </div>
    </el-dialog>

    <!-- 价格趋势 -->
    <el-dialog v-model="priceVisible" :title="`价格趋势 - ${currentMaterial?.materialName}`" width="900px" destroy-on-close>
      <div v-loading="priceLoading">
        <div v-if="priceData.length">
          <!-- 价格趋势图表 -->
          <div ref="chartRef" style="height:350px;margin-bottom:16px"></div>
          <el-table :data="priceData" stripe size="small">
            <el-table-column prop="date" :label="currentMaterial?.materialType === 3 ? '销售日期' : '采购日期'" min-width="120" />
            <el-table-column prop="supplierName" :label="currentMaterial?.materialType === 3 ? '客户名称' : '供应商名称'" min-width="160" />
            <el-table-column prop="supplierAddress" :label="currentMaterial?.materialType === 3 ? '客户地址' : '供应商地址'" min-width="200" show-overflow-tooltip />
            <el-table-column prop="avgUnitPrice" label="平均单价" width="120" align="right">
              <template #default="{ row }">¥ {{ row.avgUnitPrice }}</template>
            </el-table-column>
            <el-table-column prop="totalQty" :label="currentMaterial?.materialType === 3 ? '销售数量' : '采购数量'" width="120" align="right" />
          </el-table>
        </div>
        <div v-else style="text-align:center;color:var(--text-secondary);padding:40px">
          {{ currentMaterial?.materialType === 3 ? '暂无销售记录' : '暂无采购记录' }}，价格数据将从{{ currentMaterial?.materialType === 3 ? '销售订单' : '采购订单' }}历史自动计算
        </div>
      </div>
    </el-dialog>

    <!-- 详情 -->
    <el-dialog v-model="detailDialogVisible" title="物料详情" width="700px" destroy-on-close>
      <el-form :model="detailForm" label-width="100px" disabled>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="物料编码"><el-input v-model="detailForm.materialCode" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="物料名称"><el-input v-model="detailForm.materialName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="物料类型">
            <el-tag :type="materialTypeOptions.find(i=>i.value===detailForm.materialType)?.type" size="small">{{ materialTypeLabel(detailForm.materialType) }}</el-tag>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="计量单位"><el-input v-model="detailForm.unit" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="规格"><el-input v-model="detailForm.spec" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="安全库存"><el-input-number v-model="detailForm.safetyStock" :precision="4" :min="0" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="状态">
            <el-tag :type="detailForm.status === 1 ? 'success' : 'info'">{{ statusLabel(detailForm.status) }}</el-tag>
          </el-form-item></el-col>
        </el-row>
        <el-form-item label="供货供应商">
          <el-table :data="detailForm.supplierList" border size="small">
            <el-table-column label="供应商编码" width="120"><template #default="{ row }">{{ row.supplierCode || '-' }}</template></el-table-column>
            <el-table-column label="供应商名称" min-width="160"><template #default="{ row }">{{ row.supplierName || '-' }}</template></el-table-column>
            <el-table-column label="交期(天)" width="100" align="center"><template #default="{ row }">{{ row.leadDay || '-' }}</template></el-table-column>
            <el-table-column label="最小起订量" width="120" align="right"><template #default="{ row }">{{ row.minOrderQty || '-' }}</template></el-table-column>
            <el-table-column label="主供应商" width="100" align="center">
              <template #default="{ row }"><el-tag :type="row.isMain === 1 ? 'success' : 'info'" size="small">{{ row.isMain === 1 ? '是' : '否' }}</el-tag></template>
            </el-table-column>
            <el-table-column label="备注" min-width="120"><template #default="{ row }">{{ row.remark || '-' }}</template></el-table-column>
          </el-table>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="detailDialogVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 导入 -->
    <el-dialog v-model="importVisible" title="导入物料" width="440px" destroy-on-close>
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
