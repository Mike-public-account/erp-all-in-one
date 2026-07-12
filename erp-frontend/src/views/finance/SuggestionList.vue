<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePagination } from '@/composables/usePagination'
import { listSuggestion, refreshSuggestion } from '@/api/finance'
import { pageMaterials } from '@/api/base/material'
import { useRouter } from 'vue-router'
import { urgencyOptions, urgencyLabel } from '@/utils/dict'

const router = useRouter()
const query = reactive({ urgencyLevel: null, materialId: null })
const { loading, tableData, pagination, loadData, handleSearch, handlePageChange, handleSizeChange } =
  usePagination((q) => listSuggestion({ ...q, ...query }))

function handleReset() {
  query.urgencyLevel = null
  query.materialId = null
  handleSearch()
}

const materialOptions = ref([])

async function loadMaterials() {
  const res = await pageMaterials({ pageNum: 1, pageSize: 1000 })
  materialOptions.value = res?.records || []
}

async function handleRefresh() {
  await ElMessageBox.confirm('刷新将清空全部建议并重新计算，是否继续？', '提示', { type: 'warning' })
  await refreshSuggestion()
  ElMessage.success('刷新成功')
  await loadData()
}

function gotoPurchase(row) {
  router.push({ path: '/purchase/orders', query: { materialId: row.materialId, supplierId: row.supplierId } })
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
        <el-form-item label="紧急度">
          <el-select v-model="query.urgencyLevel" placeholder="全部" clearable style="width:130px">
            <el-option v-for="u in urgencyOptions" :key="u.value" :label="u.label" :value="u.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="物料">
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
        <span class="title">智能采购建议</span>
        <el-button v-permission="'finance:suggestion:list'" type="primary" @click="handleRefresh">
          <el-icon><Refresh /></el-icon> 刷新建议
        </el-button>
      </div>
      <el-table v-loading="loading" :data="tableData" stripe>
        <el-table-column prop="materialCode" label="物料编码" min-width="130" />
        <el-table-column prop="materialName" label="物料名称" min-width="160" />
        <el-table-column prop="currentStock" label="当前库存" width="110" align="right" />
        <el-table-column prop="safetyStock" label="安全库存" width="110" align="right" />
        <el-table-column prop="avgWeeklyConsumption" label="周均消耗" width="110" align="right" />
        <el-table-column prop="suggestedQty" label="建议采购量" width="120" align="right">
          <template #default="{ row }">
            <span style="color:var(--color-primary);font-weight:600">{{ row.suggestedQty }}</span>
          </template>
        </el-table-column>
        <el-table-column label="紧急度" width="100">
          <template #default="{ row }">
            <el-tag :type="urgencyOptions.find(i=>i.value===row.urgencyLevel)?.type" size="small">
              {{ urgencyLabel(row.urgencyLevel) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="supplierName" label="推荐供应商" min-width="140" />
        <el-table-column prop="refPrice" label="参考价" width="100" align="right" />
        <el-table-column prop="calcTime" label="计算时间" min-width="160" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <div style="display:flex; gap:4px; align-items:center; flex-wrap:nowrap">
              <el-button
                v-if="row.urgencyLevel !== 3"
                v-permission="'purchase:order:add'"
                size="small" type="primary"
                @click="gotoPurchase(row)"
              >去采购</el-button>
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
