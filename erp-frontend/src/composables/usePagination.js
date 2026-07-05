import { ref, reactive } from 'vue'

/**
 * 通用分页 composable
 * @param {Function} fetchFn 形如 (query) => Promise<{ records, total }>
 */
export function usePagination(fetchFn, defaultPageSize = 10) {
  const loading = ref(false)
  const tableData = ref([])
  const pagination = reactive({
    pageNum: 1,
    pageSize: defaultPageSize,
    total: 0
  })

  async function loadData(extraQuery = {}) {
    loading.value = true
    try {
      const query = {
        pageNum: pagination.pageNum,
        pageSize: pagination.pageSize,
        ...extraQuery
      }
      const res = await fetchFn(query)
      // 兼容 MyBatis-Plus Page：{ records, total, current, size }
      if (Array.isArray(res)) {
        tableData.value = res
        pagination.total = res.length
      } else if (res?.records) {
        tableData.value = res.records
        pagination.total = res.total ?? 0
      } else {
        tableData.value = res?.list ?? res ?? []
        pagination.total = res?.total ?? tableData.value.length
      }
    } finally {
      loading.value = false
    }
  }

  function handleSearch(extraQuery = {}) {
    pagination.pageNum = 1
    return loadData(extraQuery)
  }

  function handlePageChange(page) {
    pagination.pageNum = page
    return loadData()
  }

  function handleSizeChange(size) {
    pagination.pageSize = size
    pagination.pageNum = 1
    return loadData()
  }

  return {
    loading,
    tableData,
    pagination,
    loadData,
    handleSearch,
    handlePageChange,
    handleSizeChange
  }
}
