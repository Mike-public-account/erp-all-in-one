<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePagination } from '@/composables/usePagination'
import {
  pageMaterials, addMaterial, updateMaterial, deleteMaterial,
  getStockSummary, importMaterials, exportMaterials
} from '@/api/base/material'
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

// 新增/编辑
const dialogVisible = ref(false)
const submitting = ref(false)
const isEdit = ref(false)
const form = reactive(getDefaultForm())

function getDefaultForm() {
  return { id: null, materialCode: '', materialName: '', materialType: null, unit: '', spec: '', lastPurchasePrice: null, safetyStock: null, status: 1 }
}

function openAdd() {
  isEdit.value = false
  Object.assign(form, getDefaultForm())
  dialogVisible.value = true
}

function openEdit(row) {
  isEdit.value = true
  Object.assign(form, {
    id: row.id, materialCode: row.materialCode, materialName: row.materialName,
    materialType: row.materialType, unit: row.unit, spec: row.spec,
    lastPurchasePrice: row.lastPurchasePrice, safetyStock: row.safetyStock, status: row.status
  })
  dialogVisible.value = true
}

async function handleSubmit() {
  submitting.value = true
  try {
    if (isEdit.value) {
      await updateMaterial(form.id, { ...form })
      ElMessage.success('修改成功')
    } else {
      await addMaterial({ ...form })
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    await loadData()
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

// 库存摘要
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

// 导入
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

// 导出
async function handleExport() {
  try {
    await exportMaterials({ ...query, pageNum: 1, pageSize: 1000 })
    ElMessage.success('导出成功')
  } catch (e) {
    // 错误已处理
  }
}

onMounted(() => loadData())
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
          <el-button @click="handleExport"><el-icon><Download /></el-icon> 导出</el-button>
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
        <el-table-column prop="safetyStock" label="安全库存" width="100" align="right" />
        <el-table-column prop="avgCost" label="加权成本" width="110" align="right" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'info'">{{ statusLabel(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openStock(row)">库存</el-button>
            <el-button v-permission="'base:material:edit'" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-permission="'base:material:remove'" link type="danger" @click="handleDelete(row)">删除</el-button>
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
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑物料' : '新增物料'" width="560px" destroy-on-close>
      <el-form :model="form" label-width="100px">
        <el-form-item label="物料编码" required><el-input v-model="form.materialCode" /></el-form-item>
        <el-form-item label="物料名称" required><el-input v-model="form.materialName" /></el-form-item>
        <el-form-item label="物料类型" required>
          <el-select v-model="form.materialType" placeholder="请选择" style="width:100%">
            <el-option v-for="t in materialTypeOptions" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="规格"><el-input v-model="form.spec" /></el-form-item>
        <el-form-item label="计量单位" required><el-input v-model="form.unit" /></el-form-item>
        <el-form-item label="最近采购价"><el-input-number v-model="form.lastPurchasePrice" :precision="4" :min="0" controls-position="right" style="width:100%" /></el-form-item>
        <el-form-item label="安全库存"><el-input-number v-model="form.safetyStock" :precision="4" :min="0" controls-position="right" style="width:100%" /></el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio v-for="s in statusOptions" :key="s.value" :value="s.value">{{ s.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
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
          <el-descriptions-item label="可用库存"><span style="color:var(--color-success)">{{ stockData.availableStock }}</span></el-descriptions-item>
          <el-descriptions-item label="安全库存">{{ stockData.safetyStock }}</el-descriptions-item>
          <el-descriptions-item label="加权成本">{{ stockData.avgCost }}</el-descriptions-item>
          <el-descriptions-item label="累计入库">{{ stockData.totalInQty }}</el-descriptions-item>
          <el-descriptions-item label="累计出库">{{ stockData.totalOutQty }}</el-descriptions-item>
        </el-descriptions>
      </div>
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
