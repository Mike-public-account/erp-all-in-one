// 状态/类型字典，集中维护供 select 与表格 tag 复用

export const STATUS = {
  DISABLED: 0,
  ENABLED: 1
}

export const statusOptions = [
  { value: 1, label: '启用', type: 'success' },
  { value: 0, label: '停用', type: 'info' }
]

export const statusLabel = (v) => statusOptions.find((i) => i.value === v)?.label || '-'

// 物料类型 1原料 2半成品 3成品
export const materialTypeOptions = [
  { value: 1, label: '原料', type: 'primary' },
  { value: 2, label: '半成品', type: 'warning' },
  { value: 3, label: '成品', type: 'success' }
]
export const materialTypeLabel = (v) =>
  materialTypeOptions.find((i) => i.value === v)?.label || '-'

// 采购单状态 1草稿 2待审批 3通过 4部分入库 5全部入库 6取消
export const purchaseStatusOptions = [
  { value: 1, label: '草稿', type: 'info' },
  { value: 2, label: '待审批', type: 'warning' },
  { value: 3, label: '已通过', type: 'primary' },
  { value: 4, label: '部分入库', type: 'warning' },
  { value: 5, label: '全部入库', type: 'success' },
  { value: 6, label: '已取消', type: 'danger' }
]
export const purchaseStatusLabels = (v) =>
  purchaseStatusOptions.find((i) => i.value === v)?.label || '-'

// 销售单状态 1草稿 2待出库 3部分出库 4全部出库 6取消
export const salesStatusOptions = [
  { value: 1, label: '草稿', type: 'info' },
  { value: 2, label: '待出库', type: 'warning' },
  { value: 3, label: '部分出库', type: 'warning' },
  { value: 4, label: '全部出库', type: 'success' },
  { value: 6, label: '已取消', type: 'danger' }
]
export const salesStatusLabel = (v) =>
  salesStatusOptions.find((i) => i.value === v)?.label || '-'

// 收款状态 1待收款 2部分 3结清
export const paymentStatusOptions = [
  { value: 1, label: '待收款', type: 'info' },
  { value: 2, label: '部分收款', type: 'warning' },
  { value: 3, label: '已结清', type: 'success' }
]
export const paymentStatusLabel = (v) =>
  paymentStatusOptions.find((i) => i.value === v)?.label || '-'

// 生产工单状态 1待生产 2生产中 3完工 4取消
export const workOrderStatusOptions = [
  { value: 1, label: '待生产', type: 'info' },
  { value: 2, label: '生产中', type: 'warning' },
  { value: 3, label: '已完工', type: 'success' },
  { value: 4, label: '已取消', type: 'danger' }
]
export const workOrderStatusLabel = (v) =>
  workOrderStatusOptions.find((i) => i.value === v)?.label || '-'

// 工单领料状态 1待领料 2已领料
export const pickStatusOptions = [
  { value: 1, label: '待领料', type: 'info' },
  { value: 2, label: '已领料', type: 'success' }
]

// 库存流水类型 1采购入库 2生产领料 3完工入库 4销售出库 5预占 6预出库 7释放 8盘点
export const stockRecordTypeOptions = [
  { value: 1, label: '采购入库', type: 'success' },
  { value: 2, label: '生产领料', type: 'warning' },
  { value: 3, label: '完工入库', type: 'success' },
  { value: 4, label: '销售出库', type: 'danger' },
  { value: 5, label: '预占', type: 'primary' },
  { value: 6, label: '预出库', type: 'primary' },
  { value: 7, label: '释放', type: 'info' },
  { value: 8, label: '盘点', type: 'warning' }
]
export const stockRecordTypeLabel = (v) =>
  stockRecordTypeOptions.find((i) => i.value === v)?.label || '-'

// 库存状态 1预占 2已入库 3预出库 4已出库
export const stockStatusOptions = [
  { value: 1, label: '预占', type: 'primary' },
  { value: 2, label: '已入库', type: 'success' },
  { value: 3, label: '预出库', type: 'warning' },
  { value: 4, label: '已出库', type: 'danger' }
]

// 预占状态 1有效 2释放 3转正
export const preoccupyStatusOptions = [
  { value: 1, label: '有效', type: 'success' },
  { value: 2, label: '已释放', type: 'info' },
  { value: 3, label: '已转正', type: 'primary' }
]

// 物流对账状态 1未对账 2已对账 3差异
export const freightStatusOptions = [
  { value: 1, label: '未对账', type: 'info' },
  { value: 2, label: '已对账', type: 'success' },
  { value: 3, label: '差异', type: 'danger' }
]
export const freightStatusLabel = (v) =>
  freightStatusOptions.find((i) => i.value === v)?.label || '-'

// 智能采购建议紧急度 1紧急 2建议 3充足
export const urgencyOptions = [
  { value: 1, label: '紧急', type: 'danger' },
  { value: 2, label: '建议', type: 'warning' },
  { value: 3, label: '充足', type: 'success' }
]
export const urgencyLabel = (v) => urgencyOptions.find((i) => i.value === v)?.label || '-'

// 权限类型 1菜单 2按钮 3接口
export const permTypeOptions = [
  { value: 1, label: '菜单', type: 'primary' },
  { value: 2, label: '按钮', type: 'warning' },
  { value: 3, label: '接口', type: 'info' }
]
export const permTypeLabel = (v) => permTypeOptions.find((i) => i.value === v)?.label || '-'
