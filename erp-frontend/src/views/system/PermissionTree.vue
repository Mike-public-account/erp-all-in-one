<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getPermissionTree } from '@/api/system/permission'
import { permTypeLabel } from '@/utils/dict'

const loading = ref(false)
const treeData = ref([])
const filterText = ref('')
const treeRef = ref(null)

async function load() {
  loading.value = true
  try {
    treeData.value = await getPermissionTree()
  } finally {
    loading.value = false
  }
}

function handleFilter(val) {
  treeRef.value?.filter(val)
}

function filterNode(value, data) {
  if (!value) return true
  return (data.permName || '').includes(value) || (data.permCode || '').includes(value)
}

onMounted(load)
</script>

<template>
  <div class="page">
    <div class="card">
      <div class="toolbar">
        <span class="title">权限菜单树</span>
        <el-input v-model="filterText" placeholder="过滤名称/编码" clearable style="width:240px" @input="handleFilter">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
      </div>
      <div v-loading="loading" class="tree-wrap">
        <el-tree
          ref="treeRef"
          :data="treeData"
          :props="{ label: 'permName', children: 'children' }"
          :filter-node-method="filterNode"
          default-expand-all
          node-key="id"
        >
          <template #default="{ data }">
            <span class="tree-node">
              <span class="node-name">{{ data.permName }}</span>
              <el-tag size="small" :type="data.permType === 1 ? 'primary' : data.permType === 2 ? 'warning' : 'info'" class="node-tag">
                {{ permTypeLabel(data.permType) }}
              </el-tag>
              <span class="node-code">{{ data.permCode }}</span>
              <span v-if="data.path" class="node-path">{{ data.path }}</span>
            </span>
          </template>
        </el-tree>
      </div>
    </div>
  </div>
</template>

<style scoped>
.page { display: flex; flex-direction: column; gap: 16px; }
.card { background: var(--bg-surface); border: 1px solid var(--border-base); border-radius: var(--radius-lg); padding: 16px 20px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.toolbar .title { font-size: 15px; font-weight: 500; color: var(--text-primary); }
.tree-wrap { max-height: calc(100vh - 230px); overflow: auto; }
.tree-node { display: flex; align-items: center; gap: 8px; }
.node-name { color: var(--text-primary); }
.node-tag { transform: scale(0.85); transform-origin: left center; }
.node-code { font-family: var(--font-mono); font-size: 12px; color: var(--color-primary-hover); }
.node-path { font-size: 12px; color: var(--text-tertiary); margin-left: 8px; }
:deep(.el-tree) { background: transparent; }
:deep(.el-tree-node__content) { height: 34px; }
</style>
