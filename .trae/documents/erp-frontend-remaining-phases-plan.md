# ERP 前端剩余阶段实施计划(Phase 4 ~ Phase 9)

> 本计划承接已完成的基础设施 + 系统管理 + 基础档案模块,继续完成 库存 / 采购 / 销售 / 生产 / 财务 / 报表 共 6 个阶段。
> 后端代码只读参考,所有改动仅落在 `erp-frontend/` 目录下。

## 一、当前状态分析

### 已完成(无需改动)
- 基础设施:`request.js`(baseURL=/api/v1,自动解包 R<T>,支持 `skipErrorHandler`)、`usePagination`、`download.js`、`dict.js`(已包含全部 9 类枚举:物料/采购单/销售单/收款/工单/领料/库存流水/库存状态/预占/物流/紧急度/权限类型)、`menuConfig.js`(24 个菜单已声明)、`router/permission.js`(动态路由 + 权限探测)、`v-permission` 指令、`MainLayout`(动态菜单)
- 系统管理模块:用户/角色/权限树/日志 4 页 + 4 API 文件
- 基础档案模块:物料/供应商/客户/仓库 4 页 + 4 API 文件

### 现有统一约定(必须遵守)
- **页面骨架**:`<div class="page">` → `<el-card class="card">` 搜索表单 + `<el-card class="card">` 表格 + `<el-dialog>` 弹窗
- **分页**:`usePagination(fetchFn)` 返回 `{ loading, tableData, pagination, loadData, handleSearch, handlePageChange, handleSizeChange }`;`fetchFn(query)` 返回 `{ records, total }` 或数组
- **按钮权限**:`v-permission="'模块:页面:操作'"`(后端无 `@RequirePermission` 的接口也按菜单权限码控制按钮)
- **状态展示**:`el-tag :type="opt.type"` 配合 `dict.js` 的 options + label 函数
- **导出**:调 `download.js` 的 `downloadFile(url, params, filename)` 处理 blob
- **导入**:`el-upload` 配 `:http-request` 自定义上传调 `uploadFile`
- **样式类**:`.page/.card/.toolbar/.pagination` 已在全局样式中定义

### 待实现清单(共 15 个视图 + 6 个 API 文件 + 1 个 Dashboard 重写)
| 阶段 | API 文件 | 视图文件 |
|---|---|---|
| Phase 4 库存 | `api/inventory.js` | `inventory/StockList.vue`、`inventory/StockRecord.vue`、`inventory/PreoccupyList.vue`、`inventory/StockWarning.vue` |
| Phase 5 采购 | `api/purchase.js` | `purchase/OrderList.vue`、`purchase/ReconciliationList.vue` |
| Phase 6 销售 | `api/sales.js` | `sales/OrderList.vue`、`sales/LogisticsList.vue` |
| Phase 7 生产 | `api/production.js` | `production/BomList.vue`、`production/WorkOrderList.vue` |
| Phase 8 财务 | `api/finance.js` | `finance/CostList.vue`、`finance/SuggestionList.vue` |
| Phase 9 报表 | `api/report.js` | `Dashboard.vue`(重写)、`report/PurchaseSummary.vue`、`report/SalesSummary.vue`、`report/InventoryTurnover.vue`、`report/CostTrend.vue` |

---

## 二、Phase 4:库存模块

### 4.1 创建 `erp-frontend/src/api/inventory.js`

封装 9 个接口(全部基于 `request` 工具):

```js
import request from '@/utils/request'

// 库存列表(GET /inventory/list,query 参数)
export const stockList = (params) => request.get('/inventory/list', { params })

// 库存流水(GET /inventory/record/{materialId})
export const stockRecord = (materialId) => request.get(`/inventory/record/${materialId}`)

// 库存盘点调整(POST /inventory/adjust)
export const stockAdjust = (data) => request.post('/inventory/adjust', data)

// 库存预警(GET /inventory/warning)
export const stockWarning = () => request.get('/inventory/warning')

// 预占列表(GET /inventory/preoccupy)
export const preoccupyList = () => request.get('/inventory/preoccupy')

// 新增预占(POST /inventory/preoccupy/add)
export const preOccupy = (data) => request.post('/inventory/preoccupy/add', data)

// 按单据释放预占(POST /inventory/preoccupy/release/ref?refId=&refType=)
export const releaseByRef = (refId, refType) =>
  request.post('/inventory/preoccupy/release/ref', null, { params: { refId, refType } })

// 释放单条预占(POST /inventory/preoccupy/release/single,body=InvPreoccupy)
export const releaseSingle = (data) =>
  request.post('/inventory/preoccupy/release/single', data)

// 批量盘点调整(POST /inventory/adjust/batch)
export const batchAdjust = (data) => request.post('/inventory/adjust/batch', data)
```

### 4.2 `views/inventory/StockList.vue`
- **搜索表单**:keyword(物料名/编码模糊)、materialType(select 1/2/3)、warnFlag(select 全部/仅预警 0/1)
- **表格列**:物料编码、物料名称、物料类型(tag)、单位、安全库存、当前库存、库存差(=当前-安全,负值红色)、操作(调整库存)
- **调整库存弹窗**:`el-form` 字段 materialId(只读显示物料名)、warehouseId(select 调 `api/base/warehouse.js` 的 `allWarehouses`)、newStock(number)、adjustRemark(textarea,required);提交调 `stockAdjust`
- **批量盘点按钮**:打开批量盘点弹窗,内嵌 `el-table` 可多行添加(materialId/warehouseId/realStock/remark),提交调 `batchAdjust`
- **权限**:`v-permission="'inventory:stock:adjust'"` 控制调整按钮
- **数据源**:`usePagination((q) => stockList({ ...q, ...searchForm }))`,接口返回 `IPage<BasMaterial>`

### 4.3 `views/inventory/StockRecord.vue`
- **顶部选择**:`el-select` 选物料(远程搜索,调 `api/base/material.js` 的 `pageMaterials`),选中后触发查询
- **表格列**:时间、记录类型(tag 配 `stockRecordTypeOptions`)、库存状态(tag 配 `stockStatusOptions`)、变动数量(+绿/-红)、单位成本、变动后库存、平均成本、关联单据(refType+refId)、操作人、备注
- **数据源**:不使用 `usePagination`(接口返回 `List`),直接 `ref([])` + `stockRecord(materialId)`
- **权限**:`v-permission="'inventory:record:list'"`

### 4.4 `views/inventory/PreoccupyList.vue`
- **搜索**:preoccupyType(select 1采购/2生产/3销售)、preoccupyStatus(select 1有效/2释放/3转正)前端过滤
- **表格列**:物料(materialId→显示物料名,可调 `getAllStockSummary` 或本地物料 map)、仓库、预占类型、数量、状态(tag)、关联单据、超时时间、创建时间、释放时间、操作(释放)
- **新增预占弹窗**:materialId(select)、warehouseId(select)、qty(number)、preoccupyType(select)、refType(PUR_ORDER/PROD_ORDER/SALE_ORDER select)、refId(number)、timeoutTime(datetime-picker,preoccupyType=1 时显示)
- **释放操作**:点击行"释放"调 `releaseSingle(row)`,ElMessageBox 确认
- **数据源**:`preoccupyList()` 返回数组,前端 `ref([])` 管理 + 过滤
- **权限**:`v-permission="'inventory:preoccupy:add'"` / `"'inventory:preoccupy:release'"`

### 4.5 `views/inventory/StockWarning.vue`
- **表格列**:物料编码、物料名称、物料类型、单位、安全库存、当前库存、缺口(=安全-当前,正值红色)、操作(快捷调整→跳转 StockList 或弹调整弹窗)
- **数据源**:`stockWarning()` 返回 `List<BasMaterial>`,前端 `ref([])`
- **权限**:`v-permission="'inventory:stock:warning'"`(只读)

### 4.6 验证
- `npm run dev` 启动确认编译无错
- 路由 `/inventory/stock`、`/inventory/record`、`/inventory/preoccupy`、`/inventory/warning` 均可访问
- 检查 `menuConfig.js` 中 component 路径已对应(无需改动,文件创建后 `import.meta.glob` 自动收集)

---

## 三、Phase 5:采购模块

### 5.1 创建 `erp-frontend/src/api/purchase.js`

封装 17 个接口:

```js
import request from '@/utils/request'

// 采购订单
export const pageOrders = (params) => request.get('/purchase/orders', { params })
export const getOrder = (id) => request.get(`/purchase/orders/${id}`)
export const createOrder = (data) => request.post('/purchase/orders', data)
export const submitOrder = (id) => request.put(`/purchase/orders/${id}/submit`)
export const receiptOrder = (id) => request.put(`/purchase/orders/${id}/receipt`)
export const cancelOrder = (id) => request.put(`/purchase/orders/${id}/cancel`)
export const timeoutPreview = (params) =>
  request.get('/purchase/orders/timeout-preview', { params })
export const auditOrder = (data) => request.put(`/purchase/orders/${id}/audit`, data)
// 注意:audit 接口实际是 PUT /purchase/orders/{id}/audit,body 是 PurAuditDTO,但 PurAuditDTO 含 orderId
// 实现:export const auditOrder = (id, data) => request.put(`/purchase/orders/${id}/audit`, { ...data, orderId: id })
export const listAuditLogs = (id) => request.get(`/purchase/orders/${id}/audit/list`)

// 预付款
export const prepay = (data) => request.post('/purchase/orders/prepay', data)
export const writeOffPrepay = (id, amount, itemId) =>
  request.put(`/purchase/orders/prepay/${id}/writeOff`, null, {
    params: { amount, itemId }
  })
export const pagePrepay = (params) =>
  request.get('/purchase/orders/prepay/page', { params })

// 导入
export const importOrders = (file) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/purchase/orders/import', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 对账
export const pageReconciliation = (params) =>
  request.get('/purchase/reconciliation/page', { params })
export const createReconciliation = (data) =>
  request.post('/purchase/reconciliation', data)
export const confirmReconciliation = (id) =>
  request.put(`/purchase/reconciliation/${id}/confirm`)
export const getReconciliation = (id) =>
  request.get(`/purchase/reconciliation/${id}`)
```

### 5.2 `views/purchase/OrderList.vue`
- **搜索表单**:orderNo(模糊)、supplierId(select 调 `api/base/supplier.js` 的 `allSuppliers`)、orderStatus(select 配 `purchaseStatusOptions`)、startTime~endTime(daterange)
- **表格列**:订单号、供应商(supplierId→name)、订单状态(tag)、总金额、到货时间、创建时间、操作
- **操作按钮**:
  - 新增(权限 `purchase:order:add`)
  - 编辑(草稿态可编辑,权限 `purchase:order:add`)
  - 提交(状态=1草稿,权限 `purchase:order:submit`)
  - 收货(状态=3已通过,权限 `purchase:order:receipt`)
  - 取消(状态∈{1,2,3},权限 `purchase:order:cancel`)
  - 审批(状态=2待审批,权限 `purchase:order:audit`)
  - 审批记录(查看历史)
  - 预付款(状态=3,权限 `purchase:order:prepay`)
- **新增/编辑弹窗**:主表单(supplierId/warehouseId/purchaserId/remark)+ 明细表格(itemList:materialId/planQty/unitPrice/taxRate/remark,可增删行)
- **审批弹窗**:auditStatus(radio 1通过/2驳回)+ auditRemark(textarea)
- **审批记录 drawer**:`listAuditLogs` 渲染时间线
- **预付款弹窗**:prepayAmount + remark;另提供预付款管理子页(可切 tab 显示 `pagePrepay` 列表 + 核销操作)
- **导入按钮**:`el-upload` 调 `importOrders`
- **数据源**:`usePagination((q) => pageOrders({ ...q, ...searchForm }))`

### 5.3 `views/purchase/ReconciliationList.vue`
- **搜索表单**:supplierId、reconcileStatus(select 1待确认/2已完成)、startDate~endDate
- **表格列**:对账单号(若有)、供应商、对账周期(startDate~endDate)、总金额、抵扣预付款、应付金额、状态、操作(确认/查看详情)
- **新增对账弹窗**:supplierId(select)、startDate/endDate(daterange)、totalAmount、deductPrepayAmount、payableAmount、remark、orderIdList(多选采购订单,可调 `pageOrders` 加载该供应商待对账订单)
- **详情 drawer**:显示对账信息 + 关联订单列表
- **数据源**:`usePagination((q) => pageReconciliation({ ...q, ...searchForm }))`

### 5.4 验证
- 路由 `/purchase/orders`、`/purchase/reconciliation` 可访问
- 弹窗内嵌明细表格的增删行交互正常

---

## 四、Phase 6:销售模块

### 6.1 创建 `erp-frontend/src/api/sales.js`

```js
import request from '@/utils/request'

// 销售订单
export const pageOrders = (params) => request.get('/sales/orders', { params })
export const getOrder = (id) => request.get(`/sales/orders/${id}`)
export const createOrder = (data) => request.post('/sales/orders', data)
export const cancelOrder = (id) => request.put(`/sales/orders/${id}/cancel`)
export const shipOrder = (id, warehouseId) =>
  request.put(`/sales/orders/${id}/ship`, null, { params: { warehouseId } })
export const paymentOrder = (id, data) =>
  request.put(`/sales/orders/${id}/payment`, data)
export const creditWarning = (params) =>
  request.get('/sales/orders/credit-warning', { params })
export const exportOrders = (params) =>
  request.get('/sales/orders/export', { params, responseType: 'blob', skipErrorHandler: true })
export const getGross = (id) => request.get(`/sales/orders/${id}/gross`)
export const importOrders = (file) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/sales/orders/import', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 物流对账
export const listLogistics = (orderId) =>
  request.get(`/sales/logistics/order/${orderId}`)
export const reconcileLogistics = (data) =>
  request.post('/sales/logistics/reconcile', data)
```

### 6.2 `views/sales/OrderList.vue`
- **搜索表单**:orderNo、customerId(select)、orderStatus(select 配 `salesStatusOptions`)、startTime~endTime
- **表格列**:订单号、客户、订单状态(tag)、收款状态(tag 配 `paymentStatusOptions`)、总金额、折扣、实付金额、创建时间、操作
- **操作按钮**:新增、编辑(草稿态)、取消(状态∈{1,2,3})、发货(状态=2,弹 warehouseId 选择框)、收款(状态≠6,弹 payment 弹窗)、毛利查询(显示 gross)、信用预警视图(tab 切换调 `creditWarning`)、导入、导出
- **新增/编辑弹窗**:customerId/warehouseId/discountAmount/remark + 明细表格(materialId/planQty/unitPrice/taxRate/remark)
- **发货弹窗**:仅选 warehouseId(后端接口当前只用 warehouseId)
- **收款弹窗**:payAmount + remark
- **数据源**:`usePagination((q) => pageOrders({ ...q, ...searchForm }))`
- **权限码**:`sales:order:add/cancel/ship/payment/export/import`

### 6.3 `views/sales/LogisticsList.vue`
- **顶部**:选销售订单号(远程搜索调 `pageOrders`),选中后调 `listLogistics(orderId)`
- **表格列**:物流公司、运单号、预估运费、实际运费、运费状态(tag 配 `freightStatusOptions`)、发货时间、预计到达、实际到达、距离(km)、对账备注、操作(对账)
- **对账弹窗**:logisticsId(隐藏)+ reconcileRemark(textarea);提交调 `reconcileLogistics`
- **数据源**:前端 `ref([])` 管理,不使用 `usePagination`(单订单物流列表数据量小)

### 6.4 验证
- 路由 `/sales/orders`、`/sales/logistics` 可访问
- 导出按钮点击后浏览器下载 Excel

---

## 五、Phase 7:生产模块

### 7.1 创建 `erp-frontend/src/api/production.js`

```js
import request from '@/utils/request'

// BOM
export const pageBom = (params) => request.get('/production/bom', { params })
export const getBom = (id) => request.get(`/production/bom/${id}`)
export const addBom = (data) => request.post('/production/bom', data)
export const updateBom = (id, data) => request.put(`/production/bom/${id}`, data)
export const deleteBom = (id) => request.delete(`/production/bom/${id}`)
export const listBomByProduct = (productId) =>
  request.get(`/production/bom/product/${productId}`)
export const calcCost = (productId) =>
  request.get(`/production/bom/${productId}/calc-cost`)

// 工单
export const pageWorkOrders = (params) =>
  request.get('/production/work-orders', { params })
export const getWorkOrder = (id) =>
  request.get(`/production/work-orders/${id}`)
export const createWorkOrder = (data) =>
  request.post('/production/work-orders', data)
export const pickMaterial = (id, data) =>
  request.put(`/production/work-orders/${id}/pick-material`, data)
export const finishWorkOrder = (id, data) =>
  request.put(`/production/work-orders/${id}/finish`, data)
export const cancelWorkOrder = (id) =>
  request.put(`/production/work-orders/cancel/${id}`)
export const batchCancelWorkOrders = (ids) =>
  request.put('/production/work-orders/batch/cancel', ids)
export const exportWorkOrders = (params) =>
  request.get('/production/work-orders/export', {
    params,
    responseType: 'blob',
    skipErrorHandler: true
  })
```

### 7.2 `views/production/BomList.vue`
- **搜索表单**:materialKeyword(模糊)、productId(select 成品物料)、materialId(select 原料物料)
- **表格列**:成品物料(productId→name)、原料物料(materialId→name)、单件用量、损耗率(%)、单位、备注、操作(编辑/删除)
- **新增/编辑弹窗**:productId(select,只列出 materialType=3 成品)、materialId(select,只列出 materialType=1 原料)、qtyPerUnit、lossRate、unit、remark
- **查看产品 BOM drawer**:点击"查看 BOM"调 `listBomByProduct`,显示该成品的全部 BOM 行 + 调 `calcCost` 显示成本
- **数据源**:`usePagination((q) => pageBom({ ...q, ...searchForm }))`
- **权限码**:`production:bom:add/edit/delete`

### 7.3 `views/production/WorkOrderList.vue`
- **搜索表单**:workOrderNo、productId、orderStatus(select 配 `workOrderStatusOptions`)、startTime~endTime
- **表格列**:工单号、成品、计划量、实际量、状态(tag)、计划开始、计划结束、实际完工、单位材料成本、总材料成本、操作
- **操作按钮**:新增、领料(状态=1,弹领料弹窗)、完工(状态=2,弹完工弹窗)、取消(状态∈{1,2})、批量取消(多选)、导出
- **新增弹窗**:productId、planQty、warehouseId、planStartTime、planEndTime、remark
- **领料弹窗**:内嵌表格,从 BOM 推导原料列表(可调 `listBomByProduct(productId)` 自动填充),每行 rawMaterialId + pickQty;提交调 `pickMaterial(id, { workOrderId: id, itemList })`
- **完工弹窗**:actualQty(number,required);提交调 `finishWorkOrder(id, { workOrderId: id, actualQty })`
- **数据源**:`usePagination((q) => pageWorkOrders({ ...q, ...searchForm }))`
- **权限码**:`production:workorder:add/pick/finish/cancel/export`

### 7.4 验证
- 路由 `/production/bom`、`/production/work-orders` 可访问
- 领料弹窗的 BOM 自动填充逻辑正确

---

## 六、Phase 8:财务模块

### 6.1 创建 `erp-frontend/src/api/finance.js`

```js
import request from '@/utils/request'

// 成本核算
export const realtimeCost = (productId) =>
  request.get('/finance/cost/realtime', { params: { productId } })
export const listCost = (params) => request.get('/finance/cost/list', { params })
export const calcNow = (period) =>
  request.post('/finance/cost/calc-now', null, { params: { period } })
export const listCostByPeriod = (params) =>
  request.get('/finance/cost/period', { params })

// 采购建议
export const listSuggestion = (params) =>
  request.get('/finance/suggestion/list', { params })
export const refreshSuggestion = () =>
  request.post('/finance/suggestion/refresh')
```

### 8.2 `views/finance/CostList.vue`
- **顶部 tab**:`按周期` / `按日期`(切换调 `listCostByPeriod` 或 `listCost`)
- **搜索表单**:materialId(select 物料)、settlePeriod(text,如 `2026-W24`)、startDate~EndDate(daterange)
- **表格列**:物料(materialName)、核算周期、投入总量、材料总成本、单位成本、销售量、销售金额、毛利、毛利率(%)、核算时间、备注
- **操作按钮**:
  - 实时成本查询(选物料→弹窗显示 `realtimeCost` 数值)
  - 立即核算(弹窗输入 period,调 `calcNow`,ElMessageBox 确认)
- **数据源**:`usePagination((q) => listCost({ ...q, ...searchForm }))` 或 `listCostByPeriod`
- **权限码**:`finance:cost:list`(只读为主,无后端权限码时按菜单码控制)

### 8.3 `views/finance/SuggestionList.vue`
- **搜索表单**:urgencyLevel(select 配 `urgencyOptions`)、materialId
- **表格列**:物料编码、物料名称、当前库存、安全库存、平均周消耗、建议采购量、紧急度(tag)、推荐供应商(supplierName)、参考价格、计算时间、操作(快捷生成采购单→跳转 `/purchase/orders?materialId=...`)
- **操作按钮**:刷新建议(调 `refreshSuggestion`,ElMessageBox 确认"将清空并重新计算")
- **数据源**:`usePagination((q) => listSuggestion({ ...q, ...searchForm }))`
- **权限码**:`finance:suggestion:list`

### 8.4 验证
- 路由 `/finance/cost`、`/finance/suggestion` 可访问
- 立即核算按钮调用后列表自动刷新

---

## 七、Phase 9:报表与工作台

### 9.1 创建 `erp-frontend/src/api/report.js`

```js
import request from '@/utils/request'

export const dashboard = () => request.get('/report/dashboard')
export const purchaseSummary = (params) =>
  request.get('/report/purchase-summary', { params })
export const salesSummary = (params) =>
  request.get('/report/sales-summary', { params })
export const inventoryTurnover = (params) =>
  request.get('/report/inventory-turnover', { params })
export const costTrend = (params) =>
  request.get('/report/cost-trend', { params })
export const operateLog = (params) =>
  request.get('/report/operate-log', { params })
```

### 9.2 `views/Dashboard.vue`(重写)
- 替换当前占位实现,改为调 `dashboard()` 渲染 4 个统计卡片:
  - 今日采购单数(todayPurchaseCount)
  - 今日销售单数(todaySalesCount)
  - 在途采购待入库(transitPurchase)
  - 库存预警物料数(warningMaterialCount)
- 卡片采用 `el-row` + `el-col :span="6"`,深色卡片样式 + 蓝色数字大号显示
- 顶部欢迎语 + 当前日期
- 可选:底部加一个"近期操作日志"小表(调 `operateLog` 取前 5 条)
- **权限码**:`report:dashboard`

### 9.3 `views/report/PurchaseSummary.vue`
- **搜索表单**:startDate~endDate(daterange,required)
- **顶部统计**:总采购金额(totalAmount,大号数字显示)
- **表格**:分组名(groupName=供应商)、采购数量(qty)、采购金额(amount)
- **图表**:右侧 `el-card` 内 ECharts 柱状图,x=供应商,y=金额
- **数据源**:`purchaseSummary({ startDate, endDate })` 返回 `{ totalAmount, list }`
- **权限码**:`report:purchase`

### 9.4 `views/report/SalesSummary.vue`
- **搜索表单**:startDate~endDate
- **顶部统计**:3 个卡片(销售总额/总毛利/整体毛利率%)
- **表格**:分组名(客户)、销售量、销售金额、销售成本、毛利、毛利率(%)
- **图表**:ECharts 柱状图(客户销售金额对比)+ 可选饼图(毛利占比)
- **数据源**:`salesSummary({ startDate, endDate })` 返回 `{ totalSaleAmount, totalGrossProfit, totalGrossMargin, list }`
- **权限码**:`report:sales`

### 9.5 `views/report/InventoryTurnover.vue`
- **搜索表单**:startDate~endDate
- **表格**:物料、平均库存(avgStock)、期间出库量(outQty)、周转率(turnoverRate,%)
- **图表**:ECharts 散点图或横向柱状图(物料 × 周转率)
- **数据源**:`inventoryTurnover({ startDate, endDate })` 返回 `{ itemList }`
- **权限码**:`report:inventory`

### 9.6 `views/report/CostTrend.vue`
- **搜索表单**:startDate~endDate
- **图表**:ECharts 折线图,x=period(如 `2026-W24`),双 y 轴(单位成本 + 总成本)
- **表格**:周期、单位成本、总成本
- **数据源**:`costTrend({ startDate, endDate })` 返回 `{ trendList }`
- **权限码**:`report:cost`

### 9.7 ECharts 通用封装
- 直接在 each report 视图内 `import * as echarts from 'echarts'` + `onMounted` 初始化 + `watch` 数据变化更新
- 不抽象统一组件(避免过度工程,5 个图表类型各异)
- 主题:统一使用深色背景 + 蓝色主色 `#3b82f6`,坐标轴/文字色用 CSS 变量保持一致

### 9.8 验证
- 路由 `/dashboard`、`/report/purchase`、`/report/sales`、`/report/inventory`、`/report/cost-trend` 均可访问
- ECharts 图表正确渲染(无数据时显示空状态)
- Dashboard 卡片在数据为空时显示 0

---

## 八、假设与决策

### 决策点
1. **不抽象统一 CRUD 组件**:每个业务页面的字段差异大(主子表、状态机、特殊操作),抽象反而增加复杂度。沿用现有 `usePagination` composable + 内联弹窗模式。
2. **不抽象 ECharts 通用组件**:5 个报表图表配置差异大,内联实现更直观。
3. **VO 字段未读取的不阻塞**:采购/销售/工单的 VO(如 PurchaseOrderVO、SalOrderVO、WorkOrderVO)字段比实体多(含关联名称),前端按实体字段 + 关联名称(materialName/supplierName/customerName)实现,后端 VO 已 join 返回。若实际接口返回字段名与预期不符,在视图层适配即可,无需返工。
4. **后端无 `@RequirePermission` 的接口**(finance、logistics 部分):前端按菜单权限码控制按钮可见性,不阻塞功能。
5. **状态枚举前端硬编码**:已由 `dict.js` 统一维护,与后端实体字段 Integer 值对齐(经核实实体注释与 dict 一致)。
6. **跨模块物料/供应商/客户/仓库选择器**:直接复用已有 `api/base/material.js`、`api/base/supplier.js`、`api/base/customer.js`、`api/base/warehouse.js` 的 `allXxx()` 接口,不抽象统一 Select 组件(直接用 `el-select` + `remote` / 一次性加载)。
7. **导出文件名**:统一用中文文件名(如 `采购订单列表.xlsx`、`销售订单列表.xlsx`、`生产工单台账.xlsx`)。

### 假设
- 后端服务在 `localhost:8080` 可用,Vite proxy 已配置 `/api` 透传
- 已完成的 Phase 1-3 代码无需返工(已验证编译通过)
- ECharts 已在 `package.json` 中(用户预装选项确认)

### 风险
1. **VO 字段名不一致**:如 `WorkOrderVO` 可能含 `productName`/`materialNames` 等额外字段,视图层需灵活处理(用 `?.` 兜底)
2. **状态枚举值与后端不一致**:dict.js 的注释来自实体类注释,若后端枚举与注释不符,需运行时验证并调整 dict.js(已在 Phase 1 完成,假定正确)
3. **预付款核销接口签名**:`PUT /prepay/{id}/writeOff?amount=&itemId=`,实际 itemId 来源需从 `pagePrepay` 返回的明细中获取,UI 需展示明细列表
4. **BOM 单层平铺**:非树形结构,UI 按列表展示即可,无需树形组件
5. **报表后端仅按日期过滤**:supplier/material/customer 过滤参数后端未实现,前端不暴露这些筛选(只保留日期范围)

---

## 九、执行顺序与验证

按 Phase 4 → 5 → 6 → 7 → 8 → 9 顺序执行,每个 Phase 完成后:
1. 创建 API 文件
2. 创建视图文件
3. `npm run dev` 启动验证编译通过
4. 浏览器手动访问对应路由确认页面渲染(无控制台错误)
5. 标记该 Phase Task 为 completed

最终全部完成后:
- 全量回归:登录 → 菜单显示 → 各模块路由可访问
- 检查权限码覆盖:所有操作按钮均带 `v-permission`
- 检查样式一致性:深色科技风,蓝色主调,统一 `.page/.card/.toolbar/.pagination` 类

---

## 十、文件清单(完整路径)

### API 文件(6 个)
- `erp-frontend/src/api/inventory.js`
- `erp-frontend/src/api/purchase.js`
- `erp-frontend/src/api/sales.js`
- `erp-frontend/src/api/production.js`
- `erp-frontend/src/api/finance.js`
- `erp-frontend/src/api/report.js`

### 视图文件(16 个,含 Dashboard 重写)
- `erp-frontend/src/views/inventory/StockList.vue`
- `erp-frontend/src/views/inventory/StockRecord.vue`
- `erp-frontend/src/views/inventory/PreoccupyList.vue`
- `erp-frontend/src/views/inventory/StockWarning.vue`
- `erp-frontend/src/views/purchase/OrderList.vue`
- `erp-frontend/src/views/purchase/ReconciliationList.vue`
- `erp-frontend/src/views/sales/OrderList.vue`
- `erp-frontend/src/views/sales/LogisticsList.vue`
- `erp-frontend/src/views/production/BomList.vue`
- `erp-frontend/src/views/production/WorkOrderList.vue`
- `erp-frontend/src/views/finance/CostList.vue`
- `erp-frontend/src/views/finance/SuggestionList.vue`
- `erp-frontend/src/views/Dashboard.vue`(重写)
- `erp-frontend/src/views/report/PurchaseSummary.vue`
- `erp-frontend/src/views/report/SalesSummary.vue`
- `erp-frontend/src/views/report/InventoryTurnover.vue`
- `erp-frontend/src/views/report/CostTrend.vue`

### 无需改动
- `menuConfig.js`(24 个菜单已声明,component 路径已对应)
- `router/permission.js`(`import.meta.glob` 自动收集新视图)
- `dict.js`(全部枚举已就绪)
- `request.js` / `usePagination.js` / `download.js`
