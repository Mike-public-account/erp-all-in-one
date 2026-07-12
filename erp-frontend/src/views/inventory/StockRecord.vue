<script setup>
import { ref, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { stockRecord, stockRecordPage } from '@/api/inventory'
import { pageMaterials } from '@/api/base/material'
import {
  stockRecordTypeOptions, stockRecordTypeLabel,
  stockStatusOptions
} from '@/utils/dict'

const materialId = ref(null)
const materialOptions = ref([])
const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(20)

async function loadMaterials() {
  const res = await pageMaterials({ pageNum: 1, pageSize: 1000 })
  materialOptions.value = res?.records || []
}

async function loadRecord() {
  loading.value = true
  try {
    // 使用分页查询接口，支持查询所有流水（materialId可选）
    const res = await stockRecordPage({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      materialId: materialId.value || null
    })
    tableData.value = res?.records || []
    total.value = res?.total || 0
  } finally {
    loading.value = false
  }
}

watch(materialId, loadRecord)

onMounted(() => {
  loadMaterials()
  // 页面加载时自动查询所有流水
  loadRecord()
})
</script>

<template>
  <div class="page">
    <div class="card search-bar">
      <el-form inline>
        <el-form-item label="选择物料">
          <el-select
            v-model="materialId"
            placeholder="请选择物料查询流水"
            filterable
            clearable
            style="width:300px"
          >
            <el-option
              v-for="m in materialOptions"
              :key="m.id"
              :label="`${m.materialCode} - ${m.materialName}`"
              :value="m.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadRecord">查询</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card">
      <div class="toolbar">
        <span class="title">库存流水</span>
        <span v-if="materialId" style="color:var(--text-secondary);font-size:13px">
          共 {{ tableData.length }} 条记录
        </span>
      </div>
      <el-table v-loading="loading" :data="tableData" stripe>
        <el-table-column prop="createTime" label="时间" min-width="160" />
        <el-table-column label="记录类型" width="110">
          <template #default="{ row }">
            <el-tag :type="stockRecordTypeOptions.find(i=>i.value===row.recordType)?.type" size="small">
              {{ stockRecordTypeLabel(row.recordType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="库存状态" width="100">
          <template #default="{ row }">
            <el-tag :type="stockStatusOptions.find(i=>i.value===row.stockStatus)?.type" size="small">
              {{ stockStatusOptions.find(i=>i.value===row.stockStatus)?.label || '-' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="变动数量" width="110" align="right">
          <template #default="{ row }">
            <span :style="{ color: row.qtyChange >= 0 ? 'var(--color-success)' : 'var(--color-danger)' }">
              {{ row.qtyChange >= 0 ? '+' : '' }}{{ row.qtyChange }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="unitCost" label="单位成本" width="110" align="right" />
        <el-table-column prop="avgCostAfter" label="平均成本" width="110" align="right" />
        <el-table-column label="关联单据" min-width="140">
          <template #default="{ row }">
            <span v-if="row.refType">{{ row.refType }} #{{ row.refId }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="operatorId" label="操作人" width="100" />
        <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
      </el-table>
      <div v-if="tableData.length === 0 && !loading" style="text-align:center;padding:40px;color:var(--text-secondary)">
        暂无库存流水数据
      </div>
      <el-pagination
        v-if="total > 0"
        :current-page="pageNum"
        :page-size="pageSize"
        :total="total"
        @current-change="(val) => { pageNum.value = val; loadRecord() }"
        layout="total, prev, pager, next, jumper"
        style="margin-top:16px;text-align:right"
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
</style>
