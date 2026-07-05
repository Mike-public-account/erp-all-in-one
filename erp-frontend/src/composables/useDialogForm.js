import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'

/**
 * 通用弹窗表单 composable
 * @param {Object} api { add, update }
 * @param {Function} getDefaultForm 返回表单初始值
 * @param {Function} onSuccess 提交成功回调
 */
export function useDialogForm(api, getDefaultForm, onSuccess) {
  const dialogVisible = ref(false)
  const submitting = ref(false)
  const isEdit = ref(false)
  const form = reactive(getDefaultForm())

  function resetForm() {
    Object.assign(form, getDefaultForm())
  }

  function openAdd() {
    isEdit.value = false
    resetForm()
    dialogVisible.value = true
  }

  function openEdit(row) {
    isEdit.value = true
    resetForm()
    Object.assign(form, row)
    dialogVisible.value = true
  }

  async function handleSubmit(id) {
    submitting.value = true
    try {
      if (isEdit.value) {
        await api.update(id, { ...form })
        ElMessage.success('修改成功')
      } else {
        await api.add({ ...form })
        ElMessage.success('新增成功')
      }
      dialogVisible.value = false
      onSuccess?.()
    } finally {
      submitting.value = false
    }
  }

  return {
    dialogVisible,
    submitting,
    isEdit,
    form,
    openAdd,
    openEdit,
    handleSubmit,
    resetForm
  }
}
