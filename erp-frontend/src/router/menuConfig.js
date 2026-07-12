// 菜单元数据：permCode 为菜单级（list）权限码，用于探测
// component 为 /src/views 下的完整路径，由 import.meta.glob 解析，未实现时回落到 Placeholder

export const menuConfig = [
  {
    title: '系统管理',
    icon: 'Setting',
    children: [
      { permCode: 'system:user:list', title: '用户管理', icon: 'User', path: '/system/users', component: '/src/views/system/UserList.vue', probe: '/system/users' },
      { permCode: 'system:role:list', title: '角色管理', icon: 'UserFilled', path: '/system/roles', component: '/src/views/system/RoleList.vue', probe: '/system/roles' },
      { permCode: 'system:perm:list', title: '权限菜单', icon: 'Menu', path: '/system/permissions', component: '/src/views/system/PermissionTree.vue', probe: '/system/permissions/tree' },
      { permCode: 'system:log:list', title: '操作日志', icon: 'Document', path: '/system/logs', component: '/src/views/system/LogList.vue', probe: '/system/logs' }
    ]
  },
  {
    title: '基础档案',
    icon: 'FolderOpened',
    children: [
      { permCode: 'base:material:list', title: '物料管理', icon: 'Box', path: '/base/materials', component: '/src/views/base/MaterialList.vue', probe: '/base/materials/page' },
      { permCode: 'base:supplier:list', title: '供应商', icon: 'Connection', path: '/base/suppliers', component: '/src/views/base/SupplierList.vue', probe: '/base/suppliers/page' },
      { permCode: 'base:customer:list', title: '客户管理', icon: 'Avatar', path: '/base/customers', component: '/src/views/base/CustomerList.vue', probe: '/base/customers/page' },
      { permCode: 'base:warehouse:list', title: '仓库管理', icon: 'House', path: '/base/warehouses', component: '/src/views/base/WarehouseList.vue', probe: '/base/warehouses/page' }
    ]
  },
  {
    title: '采购管理',
    icon: 'ShoppingCart',
    children: [
      { permCode: 'purchase:order:list', title: '采购订单', icon: 'ShoppingCartFull', path: '/purchase/orders', component: '/src/views/purchase/OrderList.vue', probe: '/purchase/orders' },
      { permCode: 'purchase:reconciliation:list', title: '采购对账', icon: 'Tickets', path: '/purchase/reconciliation', component: '/src/views/purchase/ReconciliationList.vue', probe: '/purchase/reconciliation/page' }
    ]
  },
  {
    title: '库存管理',
    icon: 'Files',
    children: [
      { permCode: 'inventory:stock:list', title: '库存列表', icon: 'Coin', path: '/inventory/stock', component: '/src/views/inventory/StockList.vue', probe: '/inventory/list' },
      { permCode: 'inventory:record:list', title: '库存流水', icon: 'DataLine', path: '/inventory/record', component: '/src/views/inventory/StockRecord.vue', probe: '/inventory/list' },
      { permCode: 'inventory:preoccupy:list', title: '预占记录', icon: 'Lock', path: '/inventory/preoccupy', component: '/src/views/inventory/PreoccupyList.vue', probe: '/inventory/preoccupy' },
      { permCode: 'inventory:warning:list', title: '库存预警', icon: 'Warning', path: '/inventory/warning', component: '/src/views/inventory/StockWarning.vue', probe: '/inventory/warning' }
    ]
  },
  {
    title: '生产管理',
    icon: 'Operation',
    children: [
      { permCode: 'production:bom:list', title: 'BOM 管理', icon: 'Share', path: '/production/bom', component: '/src/views/production/BomList.vue', probe: '/production/bom' },
      { permCode: 'production:workorder:list', title: '生产工单', icon: 'Tools', path: '/production/workorder', component: '/src/views/production/WorkOrderList.vue', probe: '/production/work-orders' }
    ]
  },
  {
    title: '销售管理',
    icon: 'Sell',
    children: [
      { permCode: 'sales:order:list', title: '销售订单', icon: 'Goods', path: '/sales/orders', component: '/src/views/sales/OrderList.vue', probe: '/sales/orders' },
      { permCode: 'sales:logistics:list', title: '物流对账', icon: 'Van', path: '/sales/logistics', component: '/src/views/sales/LogisticsList.vue', probe: '/sales/orders' }
    ]
  },
  {
    title: '财务管理',
    icon: 'Money',
    children: [
      { permCode: 'finance:cost:list', title: '成本核算', icon: 'Wallet', path: '/finance/cost', component: '/src/views/finance/CostList.vue', probe: '/finance/cost/list' },
      { permCode: 'finance:suggestion:list', title: '采购建议', icon: 'DataAnalysis', path: '/finance/suggestion', component: '/src/views/finance/SuggestionList.vue', probe: '/finance/suggestion/list' }
    ]
  },
  {
    title: '报表中心',
    icon: 'PieChart',
    children: [
      { permCode: 'report:dashboard:list', title: '工作台', icon: 'Odometer', path: '/dashboard', component: '/src/views/Dashboard.vue', probe: '/report/dashboard' },
      { permCode: 'report:purchase:list', title: '采购汇总', icon: 'ShoppingCart', path: '/report/purchase', component: '/src/views/report/PurchaseSummary.vue', probe: '/report/purchase-summary' },
      { permCode: 'report:sales:list', title: '销售汇总', icon: 'Sell', path: '/report/sales', component: '/src/views/report/SalesSummary.vue', probe: '/report/sales-summary' },
      { permCode: 'report:inventory:list', title: '库存周转', icon: 'Coin', path: '/report/inventory', component: '/src/views/report/InventoryTurnover.vue', probe: '/report/inventory-turnover' },
      { permCode: 'report:cost:list', title: '成本趋势', icon: 'TrendCharts', path: '/report/cost-trend', component: '/src/views/report/CostTrend.vue', probe: '/report/cost-trend' }
    ]
  }
]

// 扁平化所有菜单项（仅叶子节点）
export const flatMenus = menuConfig.flatMap((g) => g.children)
