<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePagination } from '@/composables/usePagination'
import { stockList, stockAdjust, batchAdjust } from '@/api/inventory'
import { pageMaterials } from '@/api/base/material'
import { pageWarehouses } from '@/api/base/warehouse'
import { materialTypeOptions, materialTypeLabel } from '@/utils/dict'

const query = reactive({ keyword: '', materialType: null, warnFlag: null })
const { loading, tableData, pagination, loadData, handleSearch, handlePageChange, handleSizeChange } =
  usePagination((q) => stockList({ ...q, ...query }))

function handleReset() {
  query.keyword = ''
  query.materialType = null
  query.warnFlag = null
  handleSearch()
}

// 仓库选项
const warehouseOptions = ref([])
async function loadWarehouses() {
  const res = await pageWarehouses({ pageNum: 1, pageSize: 1000 })
  warehouseOptions.value = res?.records || []
}

// 单条调整
const adjustVisible = ref(false)
const adjustSubmitting = ref(false)
const adjustForm = reactive({ materialId: null, materialName: '', warehouseId: null, currentStock: 0, newStock: null, adjustRemark: '' })

function openAdjust(row) {
  adjustForm.materialId = row.id
  adjustForm.materialName = row.materialName
  adjustForm.warehouseId = null
  adjustForm.currentStock = row.currentStock ?? 0
  adjustForm.newStock = null
  adjustForm.adjustRemark = ''
  adjustVisible.value = true
}

async function submitAdjust() {
  if (!adjustForm.warehouseId) { ElMessage.warning('请选择仓库'); return }
  if (adjustForm.newStock === null || adjustForm.newStock === '') { ElMessage.warning('请输入调整后库存'); return }
  if (!adjustForm.adjustRemark) { ElMessage.warning('请输入调整原因'); return }
  adjustSubmitting.value = true
  try {
    await stockAdjust({
      materialId: adjustForm.materialId,
      warehouseId: adjustForm.warehouseId,
      newStock: adjustForm.newStock,
      adjustRemark: adjustForm.adjustRemark
    })
    ElMessage.success('调整成功')
    adjustVisible.value = false
    await loadData()
  } finally {
    adjustSubmitting.value = false
  }
}

// 批量盘点
const batchVisible = ref(false)
const batchSubmitting = ref(false)
const batchRemark = ref('')
const batchItems = ref([])
const materialOptions = ref([])

async function loadMaterials() {
  const res = await pageMaterials({ pageNum: 1, pageSize: 1000 })
  materialOptions.value = res?.records || []
}

function openBatch() {
  batchRemark.value = ''
  batchItems.value = [{ materialId: null, warehouseId: null, realStock: null, adjustQty: null, remark: '' }]
  batchVisible.value = true
}

function addBatchItem() {
  batchItems.value.push({ materialId: null, warehouseId: null, realStock: null, adjustQty: null, remark: '' })
}

function removeBatchItem(idx) {
  batchItems.value.splice(idx, 1)
}

async function submitBatch() {
  const valid = batchItems.value.every((i) => i.materialId && i.warehouseId && i.realStock !== null)
  if (!valid) { ElMessage.warning('请完整填写盘点明细'); return }
  if (!batchRemark.value) { ElMessage.warning('请输入调整原因'); return }
  batchSubmitting.value = true
  try {
    await batchAdjust({
      itemList: batchItems.value,
      adjustRemark: batchRemark.value
    })
    ElMessage.success('批量盘点成功')
    batchVisible.value = false
    await loadData()
  } finally {
    batchSubmitting.value = false
  }
}

onMounted(() => {
  loadData()
  loadWarehouses()
  loadMaterials()
})
</script>

<template>
  <div class="page">
    <div class="card search-bar">
      <el-form inline>
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" placeholder="物料编码/名称" clearable style="width:200px" @keyup.enter="handleSearch()" />
        </el-form-item>
        <el-form-item label="物料类型">
          <el-select v-model="query.materialType" placeholder="全部" clearable style="width:130px">
            <el-option v-for="t in materialTypeOptions" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="预警">
          <el-select v-model="query.warnFlag" placeholder="全部" clearable style="width:120px">
            <el-option label="仅预警" :value="1" />
            <el-option label="非预警" :value="0" />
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
        <span class="title">库存列表</span>
        <div>
          <el-button v-permission="'inventory:stock:detail'" type="primary" @click="openBatch"><el-icon><Plus /></el-icon> 批量盘点</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="tableData" stripe>
        <el-table-column prop="materialCode" label="物料编码" min-width="130" />
        <el-table-column prop="materialName" label="物料名称" min-width="160" />
        <el-table-column label="类型" width="90">
          <template #default="{ row }">
            <el-tag :type="materialTypeOptions.find(i=>i.value===row.materialType)?.type" size="small">{{ materialTypeLabel(row.materialType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="unit" label="单位" width="70" />
        <el-table-column prop="safetyStock" label="安全库存" width="100" align="right" />
        <el-table-column prop="currentStock" label="当前库存" width="100" align="right" />
        <el-table-column label="库存差" width="100" align="right">
          <template #default="{ row }">
            <span :style="{ color: ((row.currentStock ?? 0) - (row.safetyStock ?? 0)) < 0 ? 'var(--color-danger)' : 'var(--text-primary)' }">
              {{ ((row.currentStock ?? 0) - (row.safetyStock ?? 0)).toFixed(4) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="lockedStock" label="锁定库存" width="100" align="right" />

        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <div style="display:flex; gap:4px; align-items:center; flex-wrap:nowrap">
              <el-button v-permission="'inventory:stock:detail'" size="small" type="primary" @click="openAdjust(row)">调整</el-button>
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

    <!-- 单条调整 -->
    <el-dialog v-model="adjustVisible" title="库存调整" width="520px" destroy-on-close>
      <el-form :model="adjustForm" label-width="110px">
        <el-form-item label="物料">
          <el-input :model-value="adjustForm.materialName" disabled />
        </el-form-item>
        <el-form-item label="当前库存">
          <el-input-number :model-value="adjustForm.currentStock" disabled controls-position="right" style="width:100%" />
        </el-form-item>
        <el-form-item label="仓库" required>
          <el-select v-model="adjustForm.warehouseId" placeholder="请选择仓库" style="width:100%">
            <el-option v-for="w in warehouseOptions" :key="w.id" :label="w.warehouseName" :value="w.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="调整后库存" required>
          <el-input-number v-model="adjustForm.newStock" :precision="4" :min="0" controls-position="right" style="width:100%" />
        </el-form-item>
        <el-form-item label="调整原因" required>
          <el-input v-model="adjustForm.adjustRemark" type="textarea" :rows="3" placeholder="请说明调整原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="adjustVisible = false">取消</el-button>
        <el-button type="primary" :loading="adjustSubmitting" @click="submitAdjust">确定</el-button>
      </template>
    </el-dialog>

    <!-- 批量盘点 -->
    <el-dialog v-model="batchVisible" title="批量盘点" width="900px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="调整原因" required>
          <el-input v-model="batchRemark" type="textarea" :rows="2" placeholder="请说明盘点调整原因" />
        </el-form-item>
        <el-form-item label="盘点明细">
          <el-table :data="batchItems" border size="small">
            <el-table-column label="物料" min-width="180">
              <template #default="{ row }">
                <el-select v-model="row.materialId" placeholder="选择物料" filterable style="width:100%">
                  <el-option v-for="m in materialOptions" :key="m.id" :label="`${m.materialCode} - ${m.materialName}`" :value="m.id" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="仓库" min-width="140">
              <template #default="{ row }">
                <el-select v-model="row.warehouseId" placeholder="选择仓库" style="width:100%">
                  <el-option v-for="w in warehouseOptions" :key="w.id" :label="w.warehouseName" :value="w.id" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="实际盘点" width="140">
              <template #default="{ row }">
                <el-input-number v-model="row.realStock" :precision="4" :min="0" controls-position="right" size="small" style="width:100%" />
              </template>
            </el-table-column>
            <el-table-column label="调整差值" width="140">
              <template #default="{ row }">
                <el-input-number v-model="row.adjustQty" :precision="4" controls-position="right" size="small" style="width:100%" />
              </template>
            </el-table-column>
            <el-table-column label="备注" min-width="140">
              <template #default="{ row }">
                <el-input v-model="row.remark" size="small" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80" fixed="right">
              <template #default="{ $index }">
                <el-button link type="danger" size="small" @click="removeBatchItem($index)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-button style="margin-top:8px" size="small" @click="addBatchItem"><el-icon><Plus /></el-icon> 添加行</el-button>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="batchVisible = false">取消</el-button>
        <el-button type="primary" :loading="batchSubmitting" @click="submitBatch">提交盘点</el-button>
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
