<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { stockWarning, stockAdjust } from '@/api/inventory'
import { pageWarehouses } from '@/api/base/warehouse'
import { materialTypeOptions, materialTypeLabel } from '@/utils/dict'

const loading = ref(false)
const tableData = ref([])

async function loadData() {
  loading.value = true
  try {
    const res = await stockWarning()
    tableData.value = Array.isArray(res) ? res : (res?.records || [])
  } finally {
    loading.value = false
  }
}

// 快捷调整
const warehouseOptions = ref([])
const adjustVisible = ref(false)
const adjustSubmitting = ref(false)
const adjustForm = ref({ materialId: null, materialName: '', warehouseId: null, newStock: null, adjustRemark: '' })

async function loadWarehouses() {
  const res = await pageWarehouses({ pageNum: 1, pageSize: 1000 })
  warehouseOptions.value = res?.records || []
}

function openAdjust(row) {
  adjustForm.value = {
    materialId: row.id,
    materialName: row.materialName,
    warehouseId: null,
    newStock: null,
    adjustRemark: ''
  }
  adjustVisible.value = true
}

async function submitAdjust() {
  const f = adjustForm.value
  if (!f.warehouseId) { ElMessage.warning('请选择仓库'); return }
  if (f.newStock === null) { ElMessage.warning('请输入调整后库存'); return }
  if (!f.adjustRemark) { ElMessage.warning('请输入调整原因'); return }
  adjustSubmitting.value = true
  try {
    await stockAdjust({
      materialId: f.materialId,
      warehouseId: f.warehouseId,
      newStock: f.newStock,
      adjustRemark: f.adjustRemark
    })
    ElMessage.success('调整成功')
    adjustVisible.value = false
    await loadData()
  } finally {
    adjustSubmitting.value = false
  }
}

onMounted(() => {
  loadData()
  loadWarehouses()
})
</script>

<template>
  <div class="page">
    <div class="card">
      <div class="toolbar">
        <span class="title">库存预警</span>
        <el-button @click="loadData"><el-icon><Refresh /></el-icon> 刷新</el-button>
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
        <el-table-column prop="safetyStock" label="安全库存" width="110" align="right" />
        <el-table-column prop="currentStock" label="当前库存" width="110" align="right" />
        <el-table-column label="缺口" width="110" align="right">
          <template #default="{ row }">
            <span style="color:var(--color-danger);font-weight:600">
              {{ ((row.safetyStock ?? 0) - (row.currentStock ?? 0)).toFixed(4) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <div style="display:flex; gap:4px; align-items:center; flex-wrap:nowrap">
              <el-button v-permission="'inventory:warning:set'" size="small" type="primary" @click="openAdjust(row)">补货</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="!loading && !tableData.length" style="text-align:center;padding:40px;color:var(--text-secondary)">
        暂无预警物料
      </div>
    </div>

    <el-dialog v-model="adjustVisible" title="补货调整" width="500px" destroy-on-close>
      <el-form :model="adjustForm" label-width="110px">
        <el-form-item label="物料">
          <el-input :model-value="adjustForm.materialName" disabled />
        </el-form-item>
        <el-form-item label="仓库" required>
          <el-select v-model="adjustForm.warehouseId" placeholder="选择仓库" style="width:100%">
            <el-option v-for="w in warehouseOptions" :key="w.id" :label="w.warehouseName" :value="w.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="调整后库存" required>
          <el-input-number v-model="adjustForm.newStock" :precision="4" :min="0" controls-position="right" style="width:100%" />
        </el-form-item>
        <el-form-item label="调整原因" required>
          <el-input v-model="adjustForm.adjustRemark" type="textarea" :rows="3" placeholder="请说明补货原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="adjustVisible = false">取消</el-button>
        <el-button type="primary" :loading="adjustSubmitting" @click="submitAdjust">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.page { display: flex; flex-direction: column; gap: 16px; }
.card { background: var(--bg-surface); border: 1px solid var(--border-base); border-radius: var(--radius-lg); padding: 16px 20px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.toolbar .title { font-size: 15px; font-weight: 500; color: var(--text-primary); }
</style>
