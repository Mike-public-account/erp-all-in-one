<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, ElForm } from 'element-plus'
import { usePagination } from '@/composables/usePagination'
import { pageSuppliers, getSupplier, addSupplier, updateSupplier, deleteSupplier, getSupplierMaterials, bindSupplierMaterials } from '@/api/base/supplier'
import { pageMaterials } from '@/api/base/material'
import { statusOptions, statusLabel } from '@/utils/dict'

const query = reactive({ keyword: '', status: null })
const { loading, tableData, pagination, loadData, handleSearch, handlePageChange, handleSizeChange } =
  usePagination((q) => pageSuppliers({ ...q, ...query }))

function handleReset() {
  query.keyword = ''
  query.status = null
  handleSearch()
}

const materialOptions = ref([])
  const materialMap = ref({})

  async function loadMaterialOptions() {
    // 加载所有类型的物料（用于绑定和显示）
    const res = await pageMaterials({ pageNum: 1, pageSize: 1000 })
    materialOptions.value = res?.records || []
    materialOptions.value.forEach((m) => (materialMap.value[m.id] = `${m.materialCode} - ${m.materialName}`))
  }

const dialogVisible = ref(false)
const detailDialogVisible = ref(false)
const submitting = ref(false)
const isEdit = ref(false)
const form = reactive(getDefaultForm())
const detailForm = reactive(getDefaultForm())
const formRef = ref(null)

const rules = {
  supplierCode: [{ required: true, message: '请输入供应商编码', trigger: 'blur' }],
  supplierName: [{ required: true, message: '请输入供应商名称', trigger: 'blur' }]
}

function getDefaultForm() {
  return {
    id: null, supplierCode: '', supplierName: '', contactPerson: '', contactPhone: '',
    address: '', longitude: null, latitude: null, bankName: '', bankAccount: '',
    taxNo: '', status: 1, materialList: []
  }
}

function getDefaultMaterialRow() {
  return { materialId: null, minOrderQty: null }
}

async function openAdd() {
  isEdit.value = false
  Object.assign(form, getDefaultForm())
  await loadMaterialOptions()
  dialogVisible.value = true
}

async function openDetail(row) {
  try {
    const res = await getSupplier(row.id)
    // 直接使用后端返回的完整物料列表（包含名称和编码）
    Object.assign(detailForm, getDefaultForm())
    Object.assign(detailForm, res)
    // 如果后端返回了物料列表，直接使用
    if (res.materialList && res.materialList.length > 0) {
      detailForm.materialList = res.materialList.map(m => ({
        materialId: m.materialId,
        materialName: m.materialName,
        materialCode: m.materialCode,
        minOrderQty: m.minOrderQty
      }))
    }
    // 加载物料选项用于显示名称映射
    await loadMaterialOptions()
    detailDialogVisible.value = true
  } catch (e) {
    ElMessage.error('获取详情失败')
  }
}

async function openEdit(row) {
  isEdit.value = true
  await loadMaterialOptions()
  try {
    const res = await getSupplier(row.id)
    Object.assign(form, getDefaultForm())
    Object.assign(form, res)
    // 直接使用后端返回的物料列表
    if (res.materialList && res.materialList.length > 0) {
      form.materialList = res.materialList.map(m => ({
        materialId: m.materialId,
        minOrderQty: m.minOrderQty
      }))
    }
    dialogVisible.value = true
  } catch (e) {
    ElMessage.error('获取数据失败')
  }
}

function addMaterialRow() {
  form.materialList.push(getDefaultMaterialRow())
}

function removeMaterialRow(idx) {
  form.materialList.splice(idx, 1)
}

async function handleSubmit() {
  // 表单验证
  if (!formRef.value) return
  await formRef.value.validate().catch(() => {
    ElMessage.error('请填写必填字段')
    return Promise.reject(new Error('validation failed'))
  })

  // 验证物料列表中的物料ID是否已选择
  for (let i = 0; i < form.materialList.length; i++) {
    if (!form.materialList[i].materialId) {
      ElMessage.error(`第${i + 1}行物料未选择，请选择物料或删除该行`)
      return
    }
  }

  submitting.value = true
  try {
    if (isEdit.value) {
      await updateSupplier(form.id, { ...form })
      // 无论是否有物料都调用绑定接口（清空或更新）
      await bindSupplierMaterials(form.id, form.materialList)
      ElMessage.success('修改成功')
    } else {
      const supplierId = await addSupplier({ ...form })
      if (supplierId && form.materialList.length) {
        await bindSupplierMaterials(supplierId, form.materialList)
      }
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
    await ElMessageBox.confirm(`确定删除供应商「${row.supplierName}」吗？`, '提示', { type: 'warning' })
    await deleteSupplier(row.id)
    ElMessage.success('删除成功')
    await loadData()
  } catch (error) {
    // 错误已在响应拦截器中弹出
  }
}

onMounted(() => {
  loadData()
  loadMaterialOptions()
})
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
        <span class="title">供应商列表</span>
        <el-button v-permission="'base:supplier:add'" type="primary" @click="openAdd"><el-icon><Plus /></el-icon> 新增</el-button>
      </div>
      <el-table v-loading="loading" :data="tableData" stripe>
        <el-table-column prop="supplierCode" label="编码" min-width="120" />
        <el-table-column prop="supplierName" label="名称" min-width="180" />
        <el-table-column prop="contactPerson" label="联系人" min-width="100" />
        <el-table-column prop="contactPhone" label="电话" min-width="130" />
        <el-table-column prop="bankName" label="开户行" min-width="140" show-overflow-tooltip />
        <el-table-column prop="bankAccount" label="账号" min-width="150" />
        <el-table-column prop="taxNo" label="税号" min-width="140" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'info'">{{ statusLabel(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" min-width="160" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <div style="display:flex; gap:4px; align-items:center; flex-wrap:nowrap">
              <el-button v-permission="'base:supplier:detail'" size="small" type="primary" @click="openDetail(row)">详情</el-button>
              <el-button v-permission="'base:supplier:edit'" size="small" type="success" @click="openEdit(row)">编辑</el-button>
              <el-button v-permission="'base:supplier:delete'" size="small" type="danger" @click="handleDelete(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pagination" v-model:current-page="pagination.pageNum" v-model:page-size="pagination.pageSize" :total="pagination.total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next, jumper" @current-change="handlePageChange" @size-change="handleSizeChange" />
    </div>

    <!-- 新增/编辑 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑供应商' : '新增供应商'" width="720px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="编码" prop="supplierCode"><el-input v-model="form.supplierCode" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="名称" prop="supplierName"><el-input v-model="form.supplierName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="联系人"><el-input v-model="form.contactPerson" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="电话"><el-input v-model="form.contactPhone" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="地址"><el-input v-model="form.address" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="开户行"><el-input v-model="form.bankName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="账号"><el-input v-model="form.bankAccount" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="税号"><el-input v-model="form.taxNo" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="经度"><el-input-number v-model="form.longitude" :precision="7" :step="0.0001" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="纬度"><el-input-number v-model="form.latitude" :precision="7" :step="0.0001" controls-position="right" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="状态">
            <el-radio-group v-model="form.status">
              <el-radio v-for="s in statusOptions" :key="s.value" :value="s.value">{{ s.label }}</el-radio>
            </el-radio-group>
          </el-form-item></el-col>
        </el-row>
        <el-form-item label="供货物料">
          <el-table :data="form.materialList" border size="small">
            <el-table-column label="物料名称" min-width="220">
              <template #default="{ row }">
                <el-select v-model="row.materialId" placeholder="选择物料" filterable style="width:100%" size="small">
                  <el-option
                    v-for="m in materialOptions.filter(opt => !form.materialList.some(item => item.materialId === opt.id && item !== row))"
                    :key="m.id"
                    :label="`${m.materialCode} - ${m.materialName}`"
                    :value="m.id"
                  />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="最小起订量" width="120">
              <template #default="{ row }">
                <el-input-number v-model="row.minOrderQty" :precision="4" :min="0" controls-position="right" size="small" style="width:100%" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80" fixed="right">
              <template #default="{ $index }">
                <el-button link type="danger" size="small" @click="removeMaterialRow($index)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-button style="margin-top:8px" size="small" @click="addMaterialRow"><el-icon><Plus /></el-icon> 添加物料</el-button>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 详情对话框 -->
    <el-dialog v-model="detailDialogVisible" title="供应商详情" width="720px" destroy-on-close>
      <el-form :model="detailForm" label-width="100px" disabled>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="编码"><el-input v-model="detailForm.supplierCode" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="名称"><el-input v-model="detailForm.supplierName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="联系人"><el-input v-model="detailForm.contactPerson" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="电话"><el-input v-model="detailForm.contactPhone" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="地址"><el-input v-model="detailForm.address" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="开户行"><el-input v-model="detailForm.bankName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="账号"><el-input v-model="detailForm.bankAccount" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="税号"><el-input v-model="detailForm.taxNo" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="经度"><el-input-number v-model="detailForm.longitude" :precision="7" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="纬度"><el-input-number v-model="detailForm.latitude" :precision="7" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="状态">
            <el-tag :type="detailForm.status === 1 ? 'success' : 'info'">{{ statusLabel(detailForm.status) }}</el-tag>
          </el-form-item></el-col>
        </el-row>
        <el-form-item label="供货物料">
          <el-table :data="detailForm.materialList" border size="small">
            <el-table-column label="物料编码" width="120"><template #default="{ row }">{{ row.materialCode || '-' }}</template></el-table-column>
            <el-table-column label="物料名称" min-width="220"><template #default="{ row }">{{ row.materialName || (materialMap[row.materialId] || '未知物料') }}</template></el-table-column>
            <el-table-column label="最小起订量" width="120" align="right"><template #default="{ row }">{{ row.minOrderQty || '-' }}</template></el-table-column>
          </el-table>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="detailDialogVisible = false">关闭</el-button>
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
