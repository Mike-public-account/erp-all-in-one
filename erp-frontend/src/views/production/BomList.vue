<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  addBom, updateBom, deleteBom, listBomByProduct, calcCost,
  listProductsWithBomStatus
} from '@/api/production'
import { pageMaterials } from '@/api/base/material'

const loading = ref(false)
const tableData = ref([])

const materialMap = ref({})
const materialOptions = ref([]) // 原料

async function loadMaterials() {
  const res = await pageMaterials({ pageNum: 1, pageSize: 1000 })
  const all = res?.records || []
  materialOptions.value = all.filter((m) => m.materialType === 1)
  all.forEach((m) => {
    materialMap.value[m.id] = m.materialName
    if (m.materialCode) {
      materialMap.value[`code_${m.id}`] = m.materialCode
    }
  })
}

async function loadData() {
  loading.value = true
  try {
    const res = await listProductsWithBomStatus()
    tableData.value = Array.isArray(res) ? res : (res?.records || [])
  } finally {
    loading.value = false
  }
}

// 详情/编辑弹窗
const detailVisible = ref(false)
const detailLoading = ref(false)
const currentProduct = ref(null)
const detailBomList = ref([])
const detailBomCost = ref(null)
const detailSubmitting = ref(false)

function getDefaultBomRow() {
  return { id: null, materialId: null, qtyPerUnit: null, lossRate: null, remark: '', rawMaterialName: '', rawMaterialCode: '' }
}

async function openDetail(row) {
  currentProduct.value = row
  detailVisible.value = true
  detailLoading.value = true
  detailBomList.value = []
  detailBomCost.value = null
  try {
    const [list, cost] = await Promise.all([
      listBomByProduct(row.productId),
      calcCost(row.productId).catch(() => null)
    ])
    const bomList = Array.isArray(list) ? list : (list?.records || [])
    // 转换后端字段名到前端使用的字段名
    detailBomList.value = bomList.map(bom => ({
      id: bom.id,
      materialId: bom.rawMaterialId || bom.materialId,
      qtyPerUnit: bom.perUnitQty || bom.qtyPerUnit,
      lossRate: bom.lossRate,
      remark: bom.remark,
      rawMaterialName: bom.rawMaterialName,
      rawMaterialCode: bom.rawMaterialCode
    }))
    detailBomCost.value = cost
  } finally {
    detailLoading.value = false
  }
}

function addBomRow() {
  detailBomList.value.push(getDefaultBomRow())
}

function removeBomRow(idx) {
  const row = detailBomList.value[idx]
  if (row.id) {
    // 已有ID的行需要确认删除
    ElMessageBox.confirm('确定删除该原料吗？', '提示', { type: 'warning' }).then(async () => {
      await deleteBom(row.id)
      detailBomList.value.splice(idx, 1)
      ElMessage.success('删除成功')
    }).catch(() => {})
  } else {
    // 新增的行直接删除
    detailBomList.value.splice(idx, 1)
  }
}

async function saveBomRow(row) {
  if (!row.materialId || !row.qtyPerUnit || Number(row.qtyPerUnit) <= 0) {
    ElMessage.warning('请选择原料并输入有效的用量')
    return
  }
  detailSubmitting.value = true
  try {
    if (row.id) {
      await updateBom(row.id, { ...row })
      ElMessage.success('修改成功')
    } else {
      await addBom({ ...row, productId: currentProduct.value.productId })
      ElMessage.success('添加成功')
      // 重新加载列表
      await loadData()
      await openDetail(currentProduct.value)
    }
  } finally {
    detailSubmitting.value = false
  }
}

onMounted(() => {
  loadMaterials()
  loadData()
})
</script>

<template>
  <div class="page">
    <div class="card">
      <div class="toolbar">
        <span class="title">BOM 管理</span>
        <el-button type="primary" @click="loadData"><el-icon><Refresh /></el-icon> 刷新</el-button>
      </div>
      <el-table v-loading="loading" :data="tableData" stripe>
        <el-table-column prop="productCode" label="成品编码" min-width="140" />
        <el-table-column prop="productName" label="成品名称" min-width="160" />
        <el-table-column label="BOM状态" width="130">
          <template #default="{ row }">
            <el-tag v-if="row.hasBom" type="success" size="small">已配置</el-tag>
            <el-tag v-else type="warning" size="small">未配置BOM</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="原料数量" width="100" align="center">
          <template #default="{ row }">{{ row.bomCount || 0 }}</template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <div style="display:flex; gap:4px; align-items:center; flex-wrap:nowrap">
              <el-button v-permission="'production:bom:detail'" size="small" type="primary" @click="openDetail(row)">
                {{ row.hasBom ? '详情' : '添加BOM' }}
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="!loading && !tableData.length" style="text-align:center;padding:40px;color:var(--text-secondary)">
        暂无成品物料
      </div>
    </div>

    <!-- BOM详情/编辑弹窗 -->
    <el-dialog v-model="detailVisible" :title="`BOM管理 - ${currentProduct?.productCode} ${currentProduct?.productName}`" width="900px" destroy-on-close>
      <div v-loading="detailLoading">
        <div style="margin-bottom:16px;padding:12px;background:var(--bg-surface);border-radius:var(--radius-md)">
          <el-alert
            v-if="detailBomCost !== null"
            type="success"
            :title="`BOM 总成本：¥ ${detailBomCost}`"
            :closable="false"
          />
          <el-alert
            v-else-if="detailBomList.length"
            type="info"
            title="BOM成本计算功能待完善"
            :closable="false"
          />
          <el-alert
            v-else
            type="warning"
            title="该成品尚未配置BOM配方，请添加原料"
            :closable="false"
          />
        </div>
        <el-table :data="detailBomList" border size="small">
          <el-table-column label="原料ID" width="80" align="center">
            <template #default="{ row }">{{ row.materialId || '-' }}</template>
          </el-table-column>
          <el-table-column label="原料编码" width="120">
            <template #default="{ row }">{{ materialMap[`code_${row.materialId}`] || '-' }}</template>
          </el-table-column>
          <el-table-column label="原料名称" min-width="160">
            <template #default="{ row }">
              <el-select v-model="row.materialId" placeholder="选择原料" filterable style="width:100%" size="small">
                <el-option v-for="m in materialOptions" :key="m.id" :label="`${m.materialCode} - ${m.materialName}`" :value="m.id" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="单件用量" width="120">
            <template #default="{ row }">
              <el-input-number v-model="row.qtyPerUnit" :precision="4" :min="0" controls-position="right" size="small" style="width:100%" />
            </template>
          </el-table-column>
          <el-table-column label="损耗率" width="100">
            <template #default="{ row }">
              <el-input-number v-model="row.lossRate" :precision="4" :min="0" controls-position="right" size="small" style="width:100%" />
            </template>
          </el-table-column>
          <el-table-column label="备注" min-width="120">
            <template #default="{ row }">
              <el-input v-model="row.remark" size="small" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="140" fixed="right">
            <template #default="{ row, $index }">
              <div style="display:flex; gap:4px; align-items:center; flex-wrap:nowrap">
                <el-button v-permission="'production:bom:edit'" size="small" type="success" @click="saveBomRow(row)">
                  {{ row.id ? '保存' : '添加' }}
                </el-button>
                <el-button v-permission="'production:bom:delete'" size="small" type="danger" @click="removeBomRow($index)">删除</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
        <el-button v-permission="'production:bom:add'" style="margin-top:8px" size="small" @click="addBomRow"><el-icon><Plus /></el-icon> 添加原料</el-button>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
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