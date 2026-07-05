<script setup>
import { reactive, onMounted } from 'vue'
import { usePagination } from '@/composables/usePagination'
import { pageLogs } from '@/api/system/log'

const query = reactive({ username: '', module: '', dateRange: [] })
const { loading, tableData, pagination, loadData, handleSearch, handlePageChange, handleSizeChange } =
  usePagination((q) => pageLogs(q))

function buildParams() {
  const [start, end] = query.dateRange || []
  return {
    username: query.username || undefined,
    module: query.module || undefined,
    start: start || undefined,
    end: end || undefined
  }
}

function handleReset() {
  query.username = ''
  query.module = ''
  query.dateRange = []
  handleSearch(buildParams())
}

function methodType(m) {
  return ({ GET: 'info', POST: 'success', PUT: 'warning', DELETE: 'danger' })[m] || 'info'
}

onMounted(() => loadData(buildParams()))
</script>

<template>
  <div class="page">
    <div class="card search-bar">
      <el-form inline>
        <el-form-item label="用户名">
          <el-input v-model="query.username" placeholder="操作人" clearable style="width:160px" @keyup.enter="handleSearch(buildParams())" />
        </el-form-item>
        <el-form-item label="模块">
          <el-input v-model="query.module" placeholder="模块名" clearable style="width:160px" @keyup.enter="handleSearch(buildParams())" />
        </el-form-item>
        <el-form-item label="时间">
          <el-date-picker v-model="query.dateRange" type="datetimerange" range-separator="至" start-placeholder="开始" end-placeholder="结束" value-format="YYYY-MM-DD HH:mm:ss" style="width:360px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch(buildParams())">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card">
      <div class="toolbar"><span class="title">操作日志</span></div>
      <el-table v-loading="loading" :data="tableData" stripe>
        <el-table-column prop="username" label="操作人" min-width="110" />
        <el-table-column prop="module" label="模块" min-width="110" />
        <el-table-column prop="operation" label="操作" min-width="150" show-overflow-tooltip />
        <el-table-column label="方法" width="80">
          <template #default="{ row }">
            <el-tag v-if="row.requestMethod" :type="methodType(row.requestMethod)" size="small">{{ row.requestMethod }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="requestUrl" label="请求地址" min-width="200" show-overflow-tooltip />
        <el-table-column label="响应码" width="90">
          <template #default="{ row }">
            <span :style="{ color: row.responseCode === 200 ? 'var(--color-success)' : 'var(--color-danger)' }">{{ row.responseCode }}</span>
          </template>
        </el-table-column>
        <el-table-column label="耗时" width="90">
          <template #default="{ row }">{{ row.elapsedTime ? row.elapsedTime + 'ms' : '-' }}</template>
        </el-table-column>
        <el-table-column prop="ipAddress" label="IP" min-width="130" />
        <el-table-column prop="createTime" label="时间" min-width="160" />
        <el-table-column label="异常" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.errorMsg" style="color:var(--color-danger)">{{ row.errorMsg }}</span>
            <span v-else style="color:var(--text-tertiary)">-</span>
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
