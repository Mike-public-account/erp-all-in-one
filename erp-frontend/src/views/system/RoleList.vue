<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePagination } from '@/composables/usePagination'
import { pageRoles, addRole, deleteRole, assignPermissions, getRolePermissions } from '@/api/system/role'
import { getPermissionTree } from '@/api/system/permission'

const query = reactive({ keyword: '', dateRange: [] })
const { loading, tableData, pagination, loadData, handleSearch, handlePageChange, handleSizeChange } =
  usePagination((q) => pageRoles(q))

function buildParams() {
  const [start, end] = query.dateRange || []
  return { keyword: query.keyword || undefined, startTime: start || undefined, endTime: end || undefined }
}

async function refresh() {
  await loadData(buildParams())
}

function handleReset() {
  query.keyword = ''
  query.dateRange = []
  handleSearch(buildParams())
}

// 新增
const addVisible = ref(false)
const submitting = ref(false)
const form = reactive({ roleCode: '', roleName: '', description: '' })

function openAdd() {
  Object.assign(form, { roleCode: '', roleName: '', description: '' })
  addVisible.value = true
}

async function handleAdd() {
  submitting.value = true
  try {
    await addRole({ ...form })
    ElMessage.success('新增成功')
    addVisible.value = false
    await refresh()
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确定删除角色「${row.roleName}」吗？`, '提示', { type: 'warning' })
  await deleteRole(row.id)
  ElMessage.success('删除成功')
  await refresh()
}

// 分配权限
const permVisible = ref(false)
const permTree = ref([])
const treeRef = ref(null)
const currentRoleId = ref(null)
const permLoading = ref(false)
const checkedIds = ref([])

function collectLeafIds(nodes) {
  const ids = []
  function traverse(node) {
    if (node.children && node.children.length > 0) {
      node.children.forEach(traverse)
    } else {
      ids.push(node.id)
    }
  }
  nodes.forEach(traverse)
  return ids
}

function handleCheckChange(data, checked, indeterminate) {
  if (treeRef.value) {
    checkedIds.value = treeRef.value.getCheckedKeys()
  }
}

async function openAssignPerm(row) {
  currentRoleId.value = row.id
  permLoading.value = true
  try {
    if (permTree.value.length === 0) {
      permTree.value = await getPermissionTree()
    }
    const assignedIds = await getRolePermissions(row.id)
    permVisible.value = true
    await nextTick()
    if (treeRef.value) {
      treeRef.value.setCheckedKeys([])
      treeRef.value.setCheckedKeys(assignedIds)
      checkedIds.value = assignedIds
    }
  } catch (e) {
    console.error('获取角色权限失败:', e)
    permVisible.value = true
  } finally {
    permLoading.value = false
  }
}

async function handleAssignPerm() {
  if (!treeRef.value) return
  // 保存所有被勾选的节点（包括父节点和叶子节点）
  // 父节点对应菜单级权限（如 sales:order:list），必须保存才能让菜单显示
  const allChecked = treeRef.value.getCheckedKeys()
  await assignPermissions(currentRoleId.value, allChecked)
  ElMessage.success('分配成功')
  permVisible.value = false
}

onMounted(refresh)
</script>

<template>
  <div class="page">
    <div class="card search-bar">
      <el-form inline>
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" placeholder="角色编码/名称" clearable style="width:220px" @keyup.enter="handleSearch(buildParams())" />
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

    <div class="card">
      <div class="toolbar">
        <span class="title">角色列表</span>
        <el-button v-permission="'system:role:add'" type="primary" @click="openAdd">
          <el-icon><Plus /></el-icon> 新增角色
        </el-button>
      </div>
      <el-table v-loading="loading" :data="tableData" stripe>
        <el-table-column prop="roleCode" label="角色编码" min-width="150" />
        <el-table-column prop="roleName" label="角色名称" min-width="150" />
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
        <el-table-column prop="createTime" label="创建时间" min-width="160" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <div style="display:flex; gap:4px; align-items:center; flex-wrap:nowrap">
              <el-button v-permission="'system:role:assign'" size="small" type="primary" @click="openAssignPerm(row)">分配权限</el-button>
              <el-button v-permission="'system:role:delete'" size="small" type="danger" @click="handleDelete(row)">删除</el-button>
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

    <!-- 新增 -->
    <el-dialog v-model="addVisible" title="新增角色" width="480px" destroy-on-close>
      <el-form :model="form" label-width="90px">
        <el-form-item label="角色编码" required>
          <el-input v-model="form.roleCode" placeholder="如 ROLE_PURCHASER" />
        </el-form-item>
        <el-form-item label="角色名称" required>
          <el-input v-model="form.roleName" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleAdd">确定</el-button>
      </template>
    </el-dialog>

    <!-- 分配权限 -->
    <el-dialog v-model="permVisible" title="分配权限" width="560px" destroy-on-close>
      <div v-loading="permLoading" style="max-height:480px;overflow:auto">
        <el-tree
          ref="treeRef"
          :data="permTree"
          node-key="id"
          show-checkbox
          :props="{ label: 'permName', children: 'children' }"
          default-expand-all
          @check-change="handleCheckChange"
        />
      </div>
      <template #footer>
        <el-button @click="permVisible = false">取消</el-button>
        <el-button type="primary" @click="handleAssignPerm">保存</el-button>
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
