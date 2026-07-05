# ERP 前端全模块构建计划

## Context（背景）

后端 Spring Boot ERP 已完成 19 个 Controller、约 95 个接口、9 大模块(权限/基础档案/采购/库存/生产/销售/财务/报表/系统)。前端已搭好 Vue3 + Vite + JS 骨架,预装 Element Plus / Pinia / ECharts / axios / 自动导入插件。本计划目标:不动后端代码,逐步构建与后端 API 完全配套的前端,实现动态菜单 + 全部 9 模块业务页面。

### 关键约束(已核实后端源码)
- 响应包装 `R<T>` = `{ code, msg, data }`,code=200 成功([R.java](file:///c:/Users/15566/Desktop/新建文件夹/erp-backend/src/main/java/com/erp/common/result/R.java))
- 所有接口前缀 `/api/v1`,分页用 `pageNum/pageSize`
- JWT 仅含 userId,**后端无"我的权限/我的菜单"接口**;`/permissions/tree` 返回全量树且被 `system:perm:list` 守卫,普通用户不可访问
- 现有 [vite.config.js](file:///c:/Users/15566/Desktop/新建文件夹/erp-frontend/vite.config.js) 代理 rewrite 错误地剥离了 `/api`,需修复

### 菜单权限策略(在不动后端前提下满足"按用户显隐菜单")
- **管理员**(能成功调用 `/permissions/tree`):直接取全树渲染
- **普通用户**:登录后并发探测每个菜单的 list 接口(如 `GET /system/users?pageSize=1`),200→有权限→显示该菜单,403→隐藏。按钮级默认随父菜单显隐,实际点击由后端 `@RequirePermission` 兜底 403
- 探测结果缓存进 Pinia,`v-permission` 指令据此控制按钮

## 架构设计

### 目录结构
```
src/
├── api/                    # 接口层,一文件一模块
│   ├── auth.js
│   ├── system/{user,role,permission,log}.js
│   ├── base/{material,supplier,customer,warehouse}.js
│   ├── purchase/{order,reconciliation}.js
│   ├── inventory.js
│   ├── production/{bom,workOrder}.js
│   ├── sales/{order,logistics}.js
│   ├── finance/{cost,suggestion}.js
│   └── report.js
├── router/
│   ├── index.js            # 静态基础路由(login/404/layout)
│   ├── menuConfig.js       # 菜单元数据:permCode→{path,title,icon,component}
│   └── permission.js       # 动态注册路由 + 探测逻辑
├── stores/
│   ├── user.js             # 已存在,补充 userInfo
│   └── permission.js       # 菜单树 + 权限码 Set + 探测状态
├── directive/
│   └── permission.js       # v-permission="'system:user:add'"
├── composables/
│   ├── usePagination.js    # 分页状态 + 翻页回调
│   └── useDialogForm.js    # 弹窗表单 add/edit/submit 通用流
├── utils/
│   ├── request.js          # 已存在,修复 baseURL/拦截器
│   ├── download.js         # Excel 导出 blob 处理
│   └── dict.js             # 状态/类型字典(materialType/orderStatus 等)
├── layouts/MainLayout.vue  # 已存在,改用动态菜单
└── views/{module}/...      # 各业务页面
```

### 关键基础设施
- **request.js**:`baseURL='/api/v1'`;响应拦截器解包 `R`——成功返回 `data` 字段,失败弹 `ElMessage.error(msg)` 并 reject;401 清登录态跳登录
- **dict.js**:集中维护枚举(`materialType:{1:'原料',2:'半成品',3:'成品'}`、各 `orderStatus`、`paymentStatus`、`urgencyLevel` 等),供 select/表格 tag 复用
- **composables**:`usePagination(fetchFn)` 暴露 `tableData/loading/pagination/handleSearch/handlePageChange`;`useDialogForm(api)` 暴露 `dialogVisible/form/openAdd/openEdit/handleSubmit`
- **CRUD 页面范式**:搜索表单 + el-table + el-pagination + 新增/编辑弹窗 + 删除确认。明细类业务(采购/销售单)用主表+明细子表+抽屉详情

### 动态菜单与权限流程
1. 登录 `POST /api/v1/auth/login` → token,存入 userStore
2. 调 `GET /api/v1/system/permissions/tree`:
   - 200 → 全树存入 permissionStore,标记 isAdmin
   - 403 → 走探测分支
3. 探测分支:读 `menuConfig.js` 中所有 `permType=1` 菜单的 `probeApi`,并发请求(Promise.allSettled),收集 200 的 permCode 集合
4. 据菜单树/permCode 集合,通过 `router.addRoute('Layout', route)` 动态注册子路由,组件从 `componentMap[permCode]` 取
5. `v-permission` 指令读 permissionStore.permSet 判断按钮显隐

## 分阶段构建顺序

### 阶段 1:基础设施修复(优先)
- 修复 [vite.config.js](file:///c:/Users/15566/Desktop/新建文件夹/erp-frontend/vite.config.js) 代理(移除 rewrite,保留 `/api` 前缀透传到 8080)
- 重写 [src/utils/request.js](file:///c:/Users/15566/Desktop/新建文件夹/erp-frontend/src/utils/request.js):baseURL、R 解包、msg 字段对齐
- 新建 `utils/dict.js`、`utils/download.js`、`composables/usePagination.js`、`composables/useDialogForm.js`
- 新建 `api/auth.js`、`api/system/permission.js`
- 新建 `stores/permission.js`、`directive/permission.js`、`router/menuConfig.js`、`router/permission.js`
- 重写 `src/views/Login.vue` 对接真实 `/auth/login`,登录后触发菜单加载
- 改造 [MainLayout.vue](file:///c:/Users/15566/Desktop/新建文件夹/erp-frontend/src/layouts/MainLayout.vue) 读动态菜单

### 阶段 2:系统管理模块
- `views/system/UserList.vue`(分页+增删改+分配角色+重置密码)
- `views/system/RoleList.vue`(分页+增删改+分配权限,权限树用 `el-tree`)
- `views/system/PermissionTree.vue`(只读树形展示)
- `views/system/LogList.vue`(操作日志分页查询)
- 对应 `api/system/*.js`

### 阶段 3:基础档案模块
- `views/base/MaterialList.vue`(分页+增删改+库存摘要查看+Excel 导入导出)
- `views/base/SupplierList.vue`、`CustomerList.vue`、`WarehouseList.vue`(标准 CRUD)
- 字段对齐各 `*SaveDTO`/`*VO`(camelCase)

### 阶段 4:库存模块
- `views/inventory/StockList.vue`(库存列表,调 `/inventory/list`)
- `views/inventory/StockRecord.vue`(物料流水,调 `/inventory/record/{materialId}`)
- `views/inventory/PreoccupyList.vue`(预占记录 + 释放)
- `views/inventory/StockWarning.vue`(预警物料)
- 库存调整弹窗(`/inventory/adjust`)

### 阶段 5:采购模块
- `views/purchase/OrderList.vue`(分页+创建+取消+超时预览)
- `views/purchase/OrderDetail.vue`(抽屉:主信息+明细+审批记录)
- 审批、收货、预付款、对账子操作
- `views/purchase/ReconciliationList.vue`(对账单)

### 阶段 6:销售模块
- `views/sales/OrderList.vue`(分页+创建+取消+发货+收款)
- `views/sales/OrderDetail.vue`(主+明细+毛利)
- `views/sales/LogisticsList.vue`(物流对账)
- 授信预警独立筛选页

### 阶段 7:生产模块
- `views/production/BomList.vue`(分页+增删改+按成品查询+成本计算)
- `views/production/WorkOrderList.vue`(分页+创建+领料+完工+取消+导出)

### 阶段 8:财务模块
- `views/finance/CostList.vue`(实时成本+周期成本+手动计算)
- `views/finance/SuggestionList.vue`(采购建议+刷新)

### 阶段 9:报表与工作台
- 重写 `views/Dashboard.vue` 对接 `GET /api/v1/report/dashboard` 取真实 4 项统计
- `views/report/PurchaseSummary.vue`、`SalesSummary.vue`、`InventoryTurnover.vue`、`CostTrend.vue`(各汇总报表 + ECharts 图)

## 关键文件清单(代表性)
- 修改:[vite.config.js](file:///c:/Users/15566/Desktop/新建文件夹/erp-frontend/vite.config.js)、[src/utils/request.js](file:///c:/Users/15566/Desktop/新建文件夹/erp-frontend/src/utils/request.js)、[src/main.js](file:///c:/Users/15566/Desktop/新建文件夹/erp-frontend/src/main.js)(注册指令)、[src/router/index.js](file:///c:/Users/15566/Desktop/新建文件夹/erp-frontend/src/router/index.js)、[src/layouts/MainLayout.vue](file:///c:/Users/15566/Desktop/新建文件夹/erp-frontend/src/layouts/MainLayout.vue)、[src/views/Login.vue](file:///c:/Users/15566/Desktop/新建文件夹/erp-frontend/src/views/Login.vue)、[src/views/Dashboard.vue](file:///c:/Users/15566/Desktop/新建文件夹/erp-frontend/src/views/Dashboard.vue)
- 新建:`api/**`、`stores/permission.js`、`directive/permission.js`、`router/menuConfig.js`、`router/permission.js`、`utils/dict.js`、`utils/download.js`、`composables/*`、`views/{system,base,inventory,purchase,sales,production,finance,report}/**`

## 验证方式
1. **阶段 1 完成后**:`npm run dev` 启动;用后端已有账号登录(需后端运行中),验证 token 写入、菜单加载、动态路由注册、401 跳转
2. **每阶段完成后**:对应模块列表页能成功调通后端接口、分页/搜索/增删改可用、权限按钮按预期显隐
3. **全量验证**:管理员看到全菜单;模拟非管理员(后端调整角色)后重登,左侧仅显示探测通过的菜单
4. `npm run build` 确认无编译错误

## 风险与说明
- **探测策略的代价**:普通用户登录时并发约 20 个 list 请求(Promise.allSettled,可控制在 1-2 秒内);属不动后端的可接受折中
- **按钮级权限**:仅探测菜单级(list)权限,按钮随父菜单显隐;真实鉴权由后端 `@RequirePermission` 兜底,点击越权会收到 403 提示
- **后续若后端补 `/auth/userinfo`**:只需替换探测分支为单次请求取 permSet,菜单/按钮逻辑不变
