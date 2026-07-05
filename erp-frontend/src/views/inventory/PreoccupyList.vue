<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { preoccupyList, preOccupy, releaseSingle, releaseByRef } from '@/api/inventory'
import { pageMaterials } from '@/api/base/material'
import { pageWarehouses } from '@/api/base/warehouse'
import { preoccupyStatusOptions } from '@/utils/dict'

const preoccupyTypeOptions = [
  { value: 1, label: '采购预占', type: 'primary' },
  { value: 2, label: '生产预出库', type: 'warning' },
  { value: 3, label: '销售预出库', type: 'success' }
]
const refTypeOptions = [
  { value: 'PUR_ORDER', label: '采购订单' },
  { value: 'PROD_ORDER', label: '生产工单' },
  { value: 'SALE_ORDER', label: '销售订单' }
]

const loading = ref(false)
const allData = ref([])
const query = reactive({ preoccupyType: null, preoccupyStatus: null })

const materialMap = ref({})
const warehouseMap = ref({})

async function loadData() {
  loading.value = true
  try {
    const [list, matRes, whRes] = await Promise.all([
      preoccupyList(),
      pageMaterials({ pageNum: 1, pageSize: 1000 }),
      pageWarehouses({ pageNum: 1, pageSize: 1000 })
    ])
    allData.value = Array.isArray(list) ? list : (list?.records || [])
    ;(matRes?.records || []).forEach((m) => (materialMap.value[m.id] = m.materialName))
    ;(whRes?.records || []).forEach((w) => (warehouseMap.value[w.id] = w.warehouseName))
  } finally {
    loading.value = false
  }
}

const tableData = computed(() => {
  return allData.value.filter((i) => {
    if (query.preoccupyType !== null && i.preoccupyType !== query.preoccupyType) return false
    if (query.preoccupyStatus !== null && i.preoccupyStatus !== query.preoccupyStatus) return false
    return true
  })
})

// 新增预占
const addVisible = ref(false)
const addSubmitting = ref(false)
const materialOptions = ref([])
const warehouseOptions = ref([])
const form = reactive(getDefaultForm())

function getDefaultForm() {
  return {
    materialId: null,
    warehouseId: null,
    qty: null,
    preoccupyType: 1,
    refType: 'PUR_ORDER',
    refId: null,
    timeoutTime: null,
    operatorId: null
  }
}

async function openAdd() {
  Object.assign(form, getDefaultForm())
  if (!materialOptions.value.length) {
    const matRes = await pageMaterials({ pageNum: 1, pageSize: 1000 })
    materialOptions.value = matRes?.records || []
  }
  if (!warehouseOptions.value.length) {
    const whRes = await pageWarehouses({ pageNum: 1, pageSize: 1000 })
    warehouseOptions.value = whRes?.records || []
  }
  addVisible.value = true
}

async function submitAdd() {
  if (!form.materialId || !form.warehouseId || !form.qty || !form.refId || !form.operatorId) {
    ElMessage.warning('请完整填写必填项')
    return
  }
  addSubmitting.value = true
  try {
    await preOccupy({ ...form })
    ElMessage.success('预占成功')
    addVisible.value = false
    await loadData()
  } finally {
    addSubmitting.value = false
  }
}

async function handleRelease(row) {
  await ElMessageBox.confirm(`确定释放该预占记录吗？`, '提示', { type: 'warning' })
  await releaseSingle(row)
  ElMessage.success('释放成功')
  await loadData()
}

async function handleReleaseByRef() {
  const result = await ElMessageBox.prompt('请输入单据ID', '按单据释放', { inputPattern: /^\d+$/, inputErrorMessage: '请输入数字ID' })
  const refId = result.value
  const refTypeRes = await ElMessageBox.prompt('请输入单据类型(PUR_ORDER/PROD_ORDER/SALE_ORDER)', '单据类型', {
    inputPattern: /^(PUR_ORDER|PROD_ORDER|SALE_ORDER)$/,
    inputErrorMessage: '请输入正确的单据类型'
  })
  await releaseByRef(refId, refTypeRes.value)
  ElMessage.success('释放成功')
  await loadData()
}

onMounted(loadData)
</script>

<template>
  <div class="page">
    <div class="card search-bar">
      <el-form inline>
        <el-form-item label="预占类型">
          <el-select v-model="query.preoccupyType" placeholder="全部" clearable style="width:140px">
            <el-option v-for="t in preoccupyTypeOptions" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.preoccupyStatus" placeholder="全部" clearable style="width:120px">
            <el-option v-for="s in preoccupyStatusOptions" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">刷新</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card">
      <div class="toolbar">
        <span class="title">预占记录</span>
        <div>
          <el-button v-permission="'inventory:preoccupy:add'" type="primary" @click="openAdd"><el-icon><Plus /></el-icon> 新增预占</el-button>
          <el-button v-permission="'inventory:preoccupy:release'" @click="handleReleaseByRef"><el-icon><Unlock /></el-icon> 按单据释放</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="tableData" stripe>
        <el-table-column label="物料" min-width="160">
          <template #default="{ row }">{{ materialMap[row.materialId] || row.materialId }}</template>
        </el-table-column>
        <el-table-column label="仓库" min-width="120">
          <template #default="{ row }">{{ warehouseMap[row.warehouseId] || row.warehouseId }}</template>
        </el-table-column>
        <el-table-column label="预占类型" width="120">
          <template #default="{ row }">
            <el-tag :type="preoccupyTypeOptions.find(i=>i.value===row.preoccupyType)?.type" size="small">
              {{ preoccupyTypeOptions.find(i=>i.value===row.preoccupyType)?.label || '-' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="qty" label="数量" width="100" align="right" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="preoccupyStatusOptions.find(i=>i.value===row.preoccupyStatus)?.type" size="small">
              {{ preoccupyStatusOptions.find(i=>i.value===row.preoccupyStatus)?.label || '-' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="关联单据" min-width="140">
          <template #default="{ row }">{{ row.refType }} #{{ row.refId }}</template>
        </el-table-column>
        <el-table-column prop="timeoutTime" label="超时时间" min-width="160" />
        <el-table-column prop="createTime" label="创建时间" min-width="160" />
        <el-table-column prop="releaseTime" label="释放时间" min-width="160" />
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.preoccupyStatus === 1"
              v-permission="'inventory:preoccupy:release'"
              link type="warning"
              @click="handleRelease(row)"
            >释放</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 新增预占 -->
    <el-dialog v-model="addVisible" title="新增预占" width="560px" destroy-on-close>
      <el-form :model="form" label-width="110px">
        <el-form-item label="物料" required>
          <el-select v-model="form.materialId" placeholder="选择物料" filterable style="width:100%">
            <el-option v-for="m in materialOptions" :key="m.id" :label="`${m.materialCode} - ${m.materialName}`" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="仓库" required>
          <el-select v-model="form.warehouseId" placeholder="选择仓库" style="width:100%">
            <el-option v-for="w in warehouseOptions" :key="w.id" :label="w.warehouseName" :value="w.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="预占数量" required>
          <el-input-number v-model="form.qty" :precision="4" :min="0" controls-position="right" style="width:100%" />
        </el-form-item>
        <el-form-item label="预占类型" required>
          <el-select v-model="form.preoccupyType" style="width:100%">
            <el-option v-for="t in preoccupyTypeOptions" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="单据类型" required>
          <el-select v-model="form.refType" style="width:100%">
            <el-option v-for="r in refTypeOptions" :key="r.value" :label="r.label" :value="r.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="单据ID" required>
          <el-input-number v-model="form.refId" :min="1" controls-position="right" style="width:100%" />
        </el-form-item>
        <el-form-item v-if="form.preoccupyType === 1" label="超时时间">
          <el-date-picker v-model="form.timeoutTime" type="datetime" placeholder="选择超时释放时间" style="width:100%" value-format="YYYY-MM-DDTHH:mm:ss" />
        </el-form-item>
        <el-form-item label="操作人ID" required>
          <el-input-number v-model="form.operatorId" :min="1" controls-position="right" style="width:100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addVisible = false">取消</el-button>
        <el-button type="primary" :loading="addSubmitting" @click="submitAdd">确定</el-button>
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
