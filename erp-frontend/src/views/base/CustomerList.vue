<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePagination } from '@/composables/usePagination'
import { pageCustomers, addCustomer, updateCustomer, deleteCustomer } from '@/api/base/customer'
import { statusOptions, statusLabel } from '@/utils/dict'

const query = reactive({ keyword: '', status: null })
const { loading, tableData, pagination, loadData, handleSearch, handlePageChange, handleSizeChange } =
  usePagination((q) => pageCustomers({ ...q, ...query }))

function handleReset() {
  query.keyword = ''
  query.status = null
  handleSearch()
}

const dialogVisible = ref(false)
const submitting = ref(false)
const isEdit = ref(false)
const form = reactive(getDefaultForm())

function getDefaultForm() {
  return { id: null, customerCode: '', customerName: '', contactPerson: '', contactPhone: '', shippingAddress: '', longitude: null, latitude: null, creditLimit: 0, status: 1 }
}

function openAdd() {
  isEdit.value = false
  Object.assign(form, getDefaultForm())
  dialogVisible.value = true
}

function openEdit(row) {
  isEdit.value = true
  Object.assign(form, { ...getDefaultForm(), ...row })
  dialogVisible.value = true
}

async function handleSubmit() {
  submitting.value = true
  try {
    if (isEdit.value) {
      await updateCustomer(form.id, { ...form })
      ElMessage.success('修改成功')
    } else {
      await addCustomer({ ...form })
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    await loadData()
  } catch (error) {
    // 错误已在响应拦截器中弹出
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除客户「${row.customerName}」吗？`, '提示', { type: 'warning' })
    await deleteCustomer(row.id)
    ElMessage.success('删除成功')
    await loadData()
  } catch (error) {
    // 错误已在响应拦截器中弹出
  }
}

onMounted(() => loadData())
</script>

<template>
  <div class="page">
    <div class="card search-bar">
      <el-form inline>
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" placeholder="编码/名称" clearable style="width:220px" @keyup.enter="handleSearch()" />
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
        <span class="title">客户列表</span>
        <el-button v-permission="'base:customer:add'" type="primary" @click="openAdd"><el-icon><Plus /></el-icon> 新增</el-button>
      </div>
      <el-table v-loading="loading" :data="tableData" stripe>
        <el-table-column prop="customerCode" label="编码" min-width="120" />
        <el-table-column prop="customerName" label="名称" min-width="180" />
        <el-table-column prop="contactPerson" label="联系人" min-width="100" />
        <el-table-column prop="contactPhone" label="电话" min-width="130" />
        <el-table-column prop="shippingAddress" label="收货地址" min-width="200" show-overflow-tooltip />
        <el-table-column label="授信额度" min-width="130" align="right">
          <template #default="{ row }">￥{{ Number(row.creditLimit || 0).toLocaleString() }}</template>
        </el-table-column>
        <el-table-column label="状态" width="80">
          <template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'info'">{{ statusLabel(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" min-width="160" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <div style="display:flex; gap:4px; align-items:center; flex-wrap:nowrap">
              <el-button v-permission="'base:customer:edit'" size="small" type="success" @click="openEdit(row)">编辑</el-button>
              <el-button v-permission="'base:customer:delete'" size="small" type="danger" @click="handleDelete(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pagination" v-model:current-page="pagination.pageNum" v-model:page-size="pagination.pageSize" :total="pagination.total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next, jumper" @current-change="handlePageChange" @size-change="handleSizeChange" />
    </div>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑客户' : '新增客户'" width="600px" destroy-on-close>
      <el-form :model="form" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="编码" required><el-input v-model="form.customerCode" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="名称" required><el-input v-model="form.customerName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="联系人"><el-input v-model="form.contactPerson" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="电话"><el-input v-model="form.contactPhone" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="收货地址"><el-input v-model="form.shippingAddress" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="授信额度"><el-input-number v-model="form.creditLimit" :precision="2" :min="0" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="6"><el-form-item label="经度"><el-input-number v-model="form.longitude" :precision="7" :step="0.0001" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="6"><el-form-item label="纬度"><el-input-number v-model="form.latitude" :precision="7" :step="0.0001" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="状态">
            <el-radio-group v-model="form.status">
              <el-radio v-for="s in statusOptions" :key="s.value" :value="s.value">{{ s.label }}</el-radio>
            </el-radio-group>
          </el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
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
