<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePagination } from '@/composables/usePagination'
import {
  pageBom, addBom, updateBom, deleteBom, listBomByProduct, calcCost
} from '@/api/production'
import { pageMaterials } from '@/api/base/material'

const query = reactive({ materialKeyword: '', productId: null, materialId: null })
const { loading, tableData, pagination, loadData, handleSearch, handlePageChange, handleSizeChange } =
  usePagination((q) => pageBom({ ...q, ...query }))

function handleReset() {
  query.materialKeyword = ''
  query.productId = null
  query.materialId = null
  handleSearch()
}

const materialMap = ref({})
const productOptions = ref([]) // 成品
const materialOptions = ref([]) // 原料

async function loadMaterials() {
  const res = await pageMaterials({ pageNum: 1, pageSize: 1000 })
  const all = res?.records || []
  productOptions.value = all.filter((m) => m.materialType === 3)
  materialOptions.value = all.filter((m) => m.materialType === 1)
  all.forEach((m) => (materialMap.value[m.id] = m.materialName))
}

// 新增/编辑
const dialogVisible = ref(false)
const submitting = ref(false)
const isEdit = ref(false)
const form = reactive(getDefaultForm())

function getDefaultForm() {
  return { id: null, productId: null, materialId: null, qtyPerUnit: null, lossRate: null, unit: '', remark: '' }
}

function openAdd() {
  isEdit.value = false
  Object.assign(form, getDefaultForm())
  dialogVisible.value = true
}

function openEdit(row) {
  isEdit.value = true
  Object.assign(form, {
    id: row.id,
    productId: row.productId,
    materialId: row.materialId,
    qtyPerUnit: row.qtyPerUnit,
    lossRate: row.lossRate,
    unit: row.unit || '',
    remark: row.remark || ''
  })
  dialogVisible.value = true
}

async function handleSubmit() {
  if (!form.productId || !form.materialId || !form.qtyPerUnit) {
    ElMessage.warning('请完整填写必填项')
    return
  }
  submitting.value = true
  try {
    if (isEdit.value) {
      await updateBom(form.id, { ...form })
      ElMessage.success('修改成功')
    } else {
      await addBom({ ...form })
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    await loadData()
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row) {
  await ElMessageBox.confirm('确定删除该 BOM 记录吗？', '提示', { type: 'warning' })
  await deleteBom(row.id)
  ElMessage.success('删除成功')
  await loadData()
}

// 查看产品 BOM
const bomVisible = ref(false)
const bomLoading = ref(false)
const bomList = ref([])
const bomCost = ref(null)
const bomProduct = ref(null)

async function openProductBom(row) {
  bomVisible.value = true
  bomLoading.value = true
  bomProduct.value = row.productId
  bomList.value = []
  bomCost.value = null
  try {
    const [list, cost] = await Promise.all([
      listBomByProduct(row.productId),
      calcCost(row.productId).catch(() => null)
    ])
    bomList.value = Array.isArray(list) ? list : (list?.records || [])
    bomCost.value = cost
  } finally {
    bomLoading.value = false
  }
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
        <el-form-item label="物料关键词">
          <el-input v-model="query.materialKeyword" placeholder="物料名称/编码" clearable style="width:200px" @keyup.enter="handleSearch()" />
        </el-form-item>
        <el-form-item label="成品">
          <el-select v-model="query.productId" placeholder="全部" clearable filterable style="width:200px">
            <el-option v-for="m in productOptions" :key="m.id" :label="m.materialName" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="原料">
          <el-select v-model="query.materialId" placeholder="全部" clearable filterable style="width:200px">
            <el-option v-for="m in materialOptions" :key="m.id" :label="m.materialName" :value="m.id" />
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
        <span class="title">BOM 管理</span>
        <el-button v-permission="'production:bom:add'" type="primary" @click="openAdd"><el-icon><Plus /></el-icon> 新增</el-button>
      </div>
      <el-table v-loading="loading" :data="tableData" stripe>
        <el-table-column label="成品物料" min-width="160">
          <template #default="{ row }">{{ materialMap[row.productId] || row.productId }}</template>
        </el-table-column>
        <el-table-column label="原料物料" min-width="160">
          <template #default="{ row }">{{ materialMap[row.materialId] || row.materialId }}</template>
        </el-table-column>
        <el-table-column prop="qtyPerUnit" label="单件用量" width="110" align="right" />
        <el-table-column label="损耗率(%)" width="110" align="right">
          <template #default="{ row }">{{ row.lossRate != null ? row.lossRate : '-' }}</template>
        </el-table-column>
        <el-table-column prop="unit" label="单位" width="80" />
        <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="info" @click="openProductBom(row)">查看BOM</el-button>
            <el-button v-permission="'production:bom:edit'" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-permission="'production:bom:delete'" link type="danger" @click="handleDelete(row)">删除</el-button>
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
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑 BOM' : '新增 BOM'" width="520px" destroy-on-close>
      <el-form :model="form" label-width="100px">
        <el-form-item label="成品物料" required>
          <el-select v-model="form.productId" placeholder="选择成品" filterable style="width:100%">
            <el-option v-for="m in productOptions" :key="m.id" :label="`${m.materialCode} - ${m.materialName}`" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="原料物料" required>
          <el-select v-model="form.materialId" placeholder="选择原料" filterable style="width:100%">
            <el-option v-for="m in materialOptions" :key="m.id" :label="`${m.materialCode} - ${m.materialName}`" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="单件用量" required>
          <el-input-number v-model="form.qtyPerUnit" :precision="4" :min="0" controls-position="right" style="width:100%" />
        </el-form-item>
        <el-form-item label="损耗率">
          <el-input-number v-model="form.lossRate" :precision="4" :min="0" controls-position="right" style="width:100%" />
        </el-form-item>
        <el-form-item label="单位">
          <el-input v-model="form.unit" />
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

    <!-- 产品 BOM 详情 -->
    <el-drawer v-model="bomVisible" title="产品 BOM 详情" size="560px">
      <div v-loading="bomLoading">
        <el-alert
          v-if="bomCost !== null"
          type="success"
          :title="`物料 #${bomProduct} BOM 总成本：¥ ${bomCost}`"
          :closable="false"
          style="margin-bottom:16px"
        />
        <el-table :data="bomList" stripe size="small">
          <el-table-column label="原料" min-width="160">
            <template #default="{ row }">{{ materialMap[row.materialId] || row.materialId }}</template>
          </el-table-column>
          <el-table-column prop="qtyPerUnit" label="单件用量" width="110" align="right" />
          <el-table-column label="损耗率" width="100" align="right">
            <template #default="{ row }">{{ row.lossRate != null ? row.lossRate : '-' }}</template>
          </el-table-column>
          <el-table-column prop="unit" label="单位" width="80" />
        </el-table>
        <div v-if="!bomLoading && !bomList.length" style="text-align:center;padding:40px;color:var(--text-secondary)">
          暂无 BOM 数据
        </div>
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
