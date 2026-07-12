<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePagination } from '@/composables/usePagination'
import { pageUsers, addUser, updateUser, deleteUser, resetPassword } from '@/api/system/user'
import { allRoles } from '@/api/system/role'
import { statusOptions, statusLabel } from '@/utils/dict'

const query = reactive({ keyword: '', status: null, dateRange: [] })
const roleOptions = ref([])

const { loading, tableData, pagination, loadData, handleSearch, handlePageChange, handleSizeChange } =
  usePagination((q) => pageUsers(q))

function buildParams() {
  const [start, end] = query.dateRange || []
  return {
    keyword: query.keyword || undefined,
    status: query.status ?? undefined,
    startTime: start || undefined,
    endTime: end || undefined
  }
}

async function refresh() {
  await loadData(buildParams())
}

function handleReset() {
  query.keyword = ''
  query.status = null
  query.dateRange = []
  handleSearch(buildParams())
}

// 新增/编辑
const dialogVisible = ref(false)
const submitting = ref(false)
const isEdit = ref(false)
const form = reactive(getDefaultForm())

function getDefaultForm() {
  return { username: '', realName: '', password: '', phone: '', email: '', roleId: null, status: 1 }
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
    username: row.username,
    realName: row.realName,
    password: '',
    phone: row.phone,
    email: row.email,
    roleId: row.roleId,
    status: row.status
  })
  dialogVisible.value = true
}

async function handleSubmit() {
  submitting.value = true
  try {
    if (isEdit.value) {
      const { username, realName, phone, email, roleId, status } = form
      await updateUser(form.id, { username, realName, password: form.password || undefined, phone, email, roleId, status })
      ElMessage.success('修改成功')
    } else {
      await addUser({ ...form })
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    await refresh()
  } catch (error) {
    // 错误已在响应拦截器中弹出
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除用户「${row.username}」吗？`, '提示', { type: 'warning' })
    await deleteUser(row.id)
    ElMessage.success('删除成功')
    await refresh()
  } catch (error) {
    // 错误已在响应拦截器中弹出
  }
}

async function handleResetPwd(row) {
  try {
    await ElMessageBox.confirm(`确定重置「${row.username}」的密码吗？`, '提示', { type: 'warning' })
    const newPwd = await resetPassword(row.id)
    ElMessageBox.alert(`新密码：<strong style="color:#3b82f6;font-family:monospace">${newPwd}</strong>`, '重置成功', {
      dangerouslyUseHTMLString: true,
      confirmButtonText: '已知晓'
    })
  } catch (error) {
    // 错误已在响应拦截器中弹出
  }
}

onMounted(async () => {
  roleOptions.value = await allRoles()
  await refresh()
})
</script>

<template>
  <div class="page">
    <!-- 搜索 -->
    <div class="card search-bar">
      <el-form inline>
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" placeholder="用户名/真实姓名" clearable style="width:200px" @keyup.enter="handleSearch(buildParams())" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width:120px">
            <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="创建时间">
          <el-date-picker v-model="query.dateRange" type="datetimerange" range-separator="至" start-placeholder="开始" end-placeholder="结束" value-format="YYYY-MM-DD HH:mm:ss" style="width:360px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch(buildParams())">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 表格 -->
    <div class="card">
      <div class="toolbar">
        <span class="title">用户列表</span>
        <el-button v-permission="'system:user:add'" type="primary" @click="openAdd">
          <el-icon><Plus /></el-icon> 新增用户
        </el-button>
      </div>
      <el-table v-loading="loading" :data="tableData" stripe>
        <el-table-column prop="username" label="用户名" min-width="120" />
        <el-table-column prop="realName" label="真实姓名" min-width="120" />
        <el-table-column prop="roleName" label="角色" min-width="120">
          <template #default="{ row }">
            <el-tag v-if="row.roleName" type="primary" effect="dark">{{ row.roleName }}</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" min-width="130" />
        <el-table-column prop="email" label="邮箱" min-width="180" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="lastLoginTime" label="最后登录" min-width="160" />
        <el-table-column prop="createTime" label="创建时间" min-width="160" />
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <div style="display:flex; gap:4px; align-items:center; flex-wrap:nowrap">
              <el-button v-permission="'system:user:edit'" size="small" type="success" @click="openEdit(row)">编辑</el-button>
              <el-button v-permission="'system:user:edit'" size="small" type="warning" @click="handleResetPwd(row)">重置密码</el-button>
              <el-button v-permission="'system:user:delete'" size="small" type="danger" @click="handleDelete(row)">删除</el-button>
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

    <!-- 新增/编辑 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑用户' : '新增用户'" width="520px" destroy-on-close>
      <el-form :model="form" label-width="90px">
        <el-form-item label="用户名" required>
          <el-input v-model="form.username" :disabled="isEdit" />
        </el-form-item>
        <el-form-item label="真实姓名" required>
          <el-input v-model="form.realName" />
        </el-form-item>
        <el-form-item label="密码" :required="!isEdit">
          <el-input v-model="form.password" type="password" show-password :placeholder="isEdit ? '留空则不修改' : '请输入密码'" />
        </el-form-item>
        <el-form-item label="角色" required>
          <el-select v-model="form.roleId" placeholder="请选择角色" style="width:100%">
            <el-option v-for="r in roleOptions" :key="r.id" :label="r.roleName" :value="r.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="form.email" />
        </el-form-item>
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
