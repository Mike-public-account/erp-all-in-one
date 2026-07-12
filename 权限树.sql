INSERT INTO sys_permission (id, parent_id, perm_code, perm_name, perm_type, path, icon, sort_order, create_time) VALUES
-- ====================== 1. 系统管理 system 模块 ======================
(1, 0, 'system', '系统管理', 1, '/system', 'Setting', 1, '2026-07-06 09:56:03'),
-- 用户管理
(2, 1, 'system:user:list', '用户管理', 1, '/system/users', 'User', 1, '2026-07-06 09:56:03'),
(3, 2, 'system:user:detail', '查看用户详情', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
(4, 2, 'system:user:add', '新增用户', 2, NULL, NULL, 2, '2026-07-06 09:56:03'),
(5, 2, 'system:user:edit', '编辑用户', 2, NULL, NULL, 3, '2026-07-06 09:56:03'),
(6, 2, 'system:user:delete', '删除用户', 2, NULL, NULL, 4, '2026-07-06 09:56:03'),
(7, 2, 'system:user:assign', '分配角色', 2, NULL, NULL, 5, '2026-07-06 09:56:03'),
(8, 2, 'system:user:resetPwd', '重置密码', 2, NULL, NULL, 6, '2026-07-06 09:56:03'),
-- 角色管理
(9, 1, 'system:role:list', '角色管理', 1, '/system/roles', 'UserFilled', 2, '2026-07-06 09:56:03'),
(10, 9, 'system:role:detail', '查看角色详情', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
(11, 9, 'system:role:add', '新增角色', 2, NULL, NULL, 2, '2026-07-06 09:56:03'),
(12, 9, 'system:role:assign', '分配权限', 2, NULL, NULL, 3, '2026-07-06 09:56:03'),
(13, 9, 'system:role:delete', '删除角色', 2, NULL, NULL, 4, '2026-07-06 09:56:03'),
-- 权限管理
(14, 1, 'system:perm:list', '权限管理', 1, '/system/permissions', 'Lock', 3, '2026-07-06 09:56:03'),
-- 操作日志
(15, 1, 'system:log:list', '操作日志', 1, '/system/logs', 'Document', 4, '2026-07-06 09:56:03'),

-- ====================== 2. 基础档案 base 模块 ======================
(16, 0, 'base', '基础档案', 1, '/base', 'Folder', 2, '2026-07-06 09:56:03'),
-- 物料档案
(17, 16, 'base:material:list', '物料档案', 1, '/base/materials', 'Package', 1, '2026-07-06 09:56:03'),
(18, 17, 'base:material:detail', '查看物料详情', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
(19, 17, 'base:material:add', '新增物料', 2, NULL, NULL, 2, '2026-07-06 09:56:03'),
(20, 17, 'base:material:edit', '编辑物料', 2, NULL, NULL, 3, '2026-07-06 09:56:03'),
(21, 17, 'base:material:delete', '删除物料', 2, NULL, NULL, 4, '2026-07-06 09:56:03'),
(22, 17, 'base:material:import', '物料导入', 2, NULL, NULL, 5, '2026-07-06 09:56:03'),
(23, 17, 'base:material:export', '物料导出', 2, NULL, NULL, 6, '2026-07-06 09:56:03'),
(24, 17, 'base:material:stock', '物料库存查询', 2, NULL, NULL, 7, '2026-07-06 09:56:03'),
(25, 17, 'base:material:price', '物料价格趋势', 2, NULL, NULL, 8, '2026-07-06 09:56:03'),
(26, 17, 'base:material:batch', '批量维护物料', 2, NULL, NULL, 9, '2026-07-06 09:56:03'),
-- 供应商管理
(27, 16, 'base:supplier:list', '供应商管理', 1, '/base/suppliers', 'Company', 2, '2026-07-06 09:56:03'),
(28, 27, 'base:supplier:detail', '查看供应商详情', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
(29, 27, 'base:supplier:add', '新增供应商', 2, NULL, NULL, 2, '2026-07-06 09:56:03'),
(30, 27, 'base:supplier:edit', '编辑供应商', 2, NULL, NULL, 3, '2026-07-06 09:56:03'),
(31, 27, 'base:supplier:delete', '删除供应商', 2, NULL, NULL, 4, '2026-07-06 09:56:03'),
-- 客户管理
(32, 16, 'base:customer:list', '客户管理', 1, '/base/customers', 'User', 3, '2026-07-06 09:56:03'),
(33, 32, 'base:customer:detail', '查看客户详情', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
(34, 32, 'base:customer:add', '新增客户', 2, NULL, NULL, 2, '2026-07-06 09:56:03'),
(35, 32, 'base:customer:edit', '编辑客户', 2, NULL, NULL, 3, '2026-07-06 09:56:03'),
(36, 32, 'base:customer:delete', '删除客户', 2, NULL, NULL, 4, '2026-07-06 09:56:03'),
-- 仓库管理
(37, 16, 'base:warehouse:list', '仓库管理', 1, '/base/warehouses', 'Warehouse', 4, '2026-07-06 09:56:03'),
(38, 37, 'base:warehouse:detail', '查看仓库详情', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
(39, 37, 'base:warehouse:add', '新增仓库', 2, NULL, NULL, 2, '2026-07-06 09:56:03'),
(40, 37, 'base:warehouse:edit', '编辑仓库', 2, NULL, NULL, 3, '2026-07-06 09:56:03'),
(41, 37, 'base:warehouse:delete', '删除仓库', 2, NULL, NULL, 4, '2026-07-06 09:56:03'),

-- ====================== 3. 采购管理 purchase 模块 ======================
(42, 0, 'purchase', '采购管理', 1, '/purchase', 'ShoppingCart', 3, '2026-07-06 09:56:03'),
-- 采购订单
(43, 42, 'purchase:order:list', '采购订单', 1, '/purchase/orders', 'ShoppingCart', 1, '2026-07-06 09:56:03'),
(44, 43, 'purchase:order:detail', '查看采购订单详情', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
(45, 43, 'purchase:order:add', '新增采购订单', 2, NULL, NULL, 2, '2026-07-06 09:56:03'),
(46, 43, 'purchase:order:edit', '编辑采购订单', 2, NULL, NULL, 3, '2026-07-06 09:56:03'),
(47, 43, 'purchase:order:delete', '删除采购订单', 2, NULL, NULL, 4, '2026-07-06 09:56:03'),
(48, 43, 'purchase:order:submit', '提交采购订单', 2, NULL, NULL, 5, '2026-07-06 09:56:03'),
(49, 43, 'purchase:order:review', '审核采购订单', 2, NULL, NULL, 6, '2026-07-06 09:56:03'),
(50, 43, 'purchase:order:import', '采购订单导入', 2, NULL, NULL, 7, '2026-07-06 09:56:03'),
(51, 43, 'purchase:order:export', '采购订单导出', 2, NULL, NULL, 8, '2026-07-06 09:56:03'),
(52, 43, 'purchase:order:receipt', '收货', 2, NULL, NULL, 9, '2026-07-06 09:56:03'),
(53, 43, 'purchase:order:cancel', '取消订单', 2, NULL, NULL, 10, '2026-07-06 09:56:03'),
(54, 43, 'purchase:order:prepay', '预付款', 2, NULL, NULL, 11, '2026-07-06 09:56:03'),
(55, 43, 'purchase:order:writeOff', '核销', 2, NULL, NULL, 12, '2026-07-06 09:56:03'),
-- 对账结算
(56, 42, 'purchase:reconciliation:list', '对账结算', 1, '/purchase/reconciliation', 'Receipt', 2, '2026-07-06 09:56:03'),
(57, 56, 'purchase:reconciliation:detail', '查看对账单详情', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
(58, 56, 'purchase:reconciliation:add', '新增对账', 2, NULL, NULL, 2, '2026-07-06 09:56:03'),
(59, 56, 'purchase:reconciliation:edit', '编辑对账', 2, NULL, NULL, 3, '2026-07-06 09:56:03'),
(60, 56, 'purchase:reconciliation:delete', '删除对账', 2, NULL, NULL, 4, '2026-07-06 09:56:03'),
(61, 56, 'purchase:reconciliation:confirm', '确认结算', 2, NULL, NULL, 5, '2026-07-06 09:56:03'),

-- ====================== 4. 库存管理 inventory 模块 ======================
(62, 0, 'inventory', '库存管理', 1, '/inventory', 'Package', 4, '2026-07-06 09:56:03'),
-- 库存查询
(63, 62, 'inventory:stock:list', '库存查询', 1, '/inventory/stock', NULL, 1, '2026-07-06 09:56:03'),
(64, 63, 'inventory:stock:detail', '库存明细查看', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
(65, 63, 'inventory:stock:export', '库存导出', 2, NULL, NULL, 2, '2026-07-06 09:56:03'),
(66, 63, 'inventory:stock:adjust', '库存调整', 2, NULL, NULL, 3, '2026-07-06 09:56:03'),
-- 库存流水
(67, 62, 'inventory:record:list', '库存流水', 1, '/inventory/record', NULL, 2, '2026-07-06 09:56:03'),
(68, 67, 'inventory:record:detail', '流水详情', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
(69, 67, 'inventory:record:export', '流水导出', 2, NULL, NULL, 2, '2026-07-06 09:56:03'),
-- 预占管理
(70, 62, 'inventory:preoccupy:list', '预占管理', 1, '/inventory/preoccupy', NULL, 3, '2026-07-06 09:56:03'),
(71, 70, 'inventory:preoccupy:detail', '预占详情', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
(72, 70, 'inventory:preoccupy:add', '新增预占', 2, NULL, NULL, 2, '2026-07-06 09:56:03'),
(73, 70, 'inventory:preoccupy:edit', '编辑预占', 2, NULL, NULL, 3, '2026-07-06 09:56:03'),
(74, 70, 'inventory:preoccupy:delete', '删除预占', 2, NULL, NULL, 4, '2026-07-06 09:56:03'),
(75, 70, 'inventory:preoccupy:release', '释放预占', 2, NULL, NULL, 5, '2026-07-06 09:56:03'),
-- 库存预警
(76, 62, 'inventory:warning:list', '库存预警', 1, '/inventory/warning', NULL, 4, '2026-07-06 09:56:03'),
(77, 76, 'inventory:warning:set', '设置预警值', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),

-- ====================== 5. 生产管理 production 模块 ======================
(78, 0, 'production', '生产管理', 1, '/production', NULL, 5, '2026-07-06 09:56:03'),
-- BOM管理
(79, 78, 'production:bom:list', 'BOM管理', 1, '/production/bom', NULL, 1, '2026-07-06 09:56:03'),
(80, 79, 'production:bom:detail', 'BOM详情', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
(81, 79, 'production:bom:add', '新增BOM', 2, NULL, NULL, 2, '2026-07-06 09:56:03'),
(82, 79, 'production:bom:edit', '编辑BOM', 2, NULL, NULL, 3, '2026-07-06 09:56:03'),
(83, 79, 'production:bom:delete', '删除BOM', 2, NULL, NULL, 4, '2026-07-06 09:56:03'),
-- 工单管理
(84, 78, 'production:workorder:list', '工单管理', 1, '/production/workorder', NULL, 2, '2026-07-06 09:56:03'),
(85, 84, 'production:workorder:detail', '工单详情', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
(86, 84, 'production:workorder:add', '新增工单', 2, NULL, NULL, 2, '2026-07-06 09:56:03'),
(87, 84, 'production:workorder:submit', '提交工单', 2, NULL, NULL, 3, '2026-07-06 09:56:03'),
(88, 84, 'production:workorder:start', '开始生产', 2, NULL, NULL, 4, '2026-07-06 09:56:03'),
(89, 84, 'production:workorder:complete', '完成生产', 2, NULL, NULL, 5, '2026-07-06 09:56:03'),
(90, 84, 'production:workorder:cancel', '取消工单', 2, NULL, NULL, 6, '2026-07-06 09:56:03'),
(91, 84, 'production:workorder:export', '工单导出', 2, NULL, NULL, 7, '2026-07-06 09:56:03'),

-- ====================== 6. 销售管理 sales 模块 ======================
(92, 0, 'sales', '销售管理', 1, '/sales', NULL, 6, '2026-07-06 09:56:03'),
-- 销售订单
(93, 92, 'sales:order:list', '销售订单', 1, '/sales/orders', NULL, 1, '2026-07-06 09:56:03'),
(94, 93, 'sales:order:detail', '销售订单详情', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
(95, 93, 'sales:order:add', '新增销售订单', 2, NULL, NULL, 2, '2026-07-06 09:56:03'),
(96, 93, 'sales:order:edit', '编辑销售订单', 2, NULL, NULL, 3, '2026-07-06 09:56:03'),
(97, 93, 'sales:order:delete', '删除销售订单', 2, NULL, NULL, 4, '2026-07-06 09:56:03'),
(98, 93, 'sales:order:submit', '提交销售订单', 2, NULL, NULL, 5, '2026-07-06 09:56:03'),
(99, 93, 'sales:order:review', '审核销售订单', 2, NULL, NULL, 6, '2026-07-06 09:56:03'),
(100, 93, 'sales:order:cancel', '取消订单', 2, NULL, NULL, 7, '2026-07-06 09:56:03'),
(101, 93, 'sales:order:ship', '发货', 2, NULL, NULL, 8, '2026-07-06 09:56:03'),
(102, 93, 'sales:order:payment', '收款', 2, NULL, NULL, 9, '2026-07-06 09:56:03'),
(103, 93, 'sales:order:import', '销售订单导入', 2, NULL, NULL, 10, '2026-07-06 09:56:03'),
(104, 93, 'sales:order:export', '销售订单导出', 2, NULL, NULL, 11, '2026-07-06 09:56:03'),
-- 物流对账
(105, 92, 'sales:logistics:list', '物流对账', 1, '/sales/logistics', NULL, 2, '2026-07-06 09:56:03'),
(106, 105, 'sales:logistics:detail', '物流对账详情', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
(107, 105, 'sales:logistics:add', '新增物流对账', 2, NULL, NULL, 2, '2026-07-06 09:56:03'),
(108, 105, 'sales:logistics:edit', '编辑物流对账', 2, NULL, NULL, 3, '2026-07-06 09:56:03'),
(109, 105, 'sales:logistics:delete', '删除物流对账', 2, NULL, NULL, 4, '2026-07-06 09:56:03'),
(110, 105, 'sales:logistics:settle', '确认对账结算', 2, NULL, NULL, 5, '2026-07-06 09:56:03'),

-- ====================== 7. 财务管理 finance 模块 ======================
(111, 0, 'finance', '财务管理', 1, '/finance', NULL, 7, '2026-07-06 09:56:03'),
-- 成本核算
(112, 111, 'finance:cost:list', '成本核算', 1, '/finance/cost', NULL, 1, '2026-07-06 09:56:03'),
(113, 112, 'finance:cost:calc', '重新核算成本', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
(114, 112, 'finance:cost:export', '成本导出', 2, NULL, NULL, 2, '2026-07-06 09:56:03'),
(115, 112, 'finance:cost:realtime', '实时成本查询', 2, NULL, NULL, 3, '2026-07-06 09:56:03'),
-- 成本建议
(116, 111, 'finance:suggestion:list', '成本建议', 1, '/finance/suggestion', NULL, 2, '2026-07-06 09:56:03'),
(117, 116, 'finance:suggestion:generate', '生成成本建议', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
(118, 116, 'finance:suggestion:export', '建议导出', 2, NULL, NULL, 2, '2026-07-06 09:56:03'),

-- ====================== 8. 报表中心 report 模块 ======================
(119, 0, 'report', '报表中心', 1, '/report', NULL, 8, '2026-07-06 09:56:03'),
-- 数据看板（路径 /dashboard，用于登录后默认跳转）
(120, 0, 'report:dashboard:list', '数据看板', 1, '/dashboard', 'Odometer', 99, '2026-07-06 09:56:03'),
(121, 120, 'report:dashboard:view', '查看看板', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
(122, 120, 'report:dashboard:export', '看板导出', 2, NULL, NULL, 2, '2026-07-06 09:56:03'),
-- 采购报表
(123, 119, 'report:purchase:list', '采购报表', 1, '/report/purchase', NULL, 2, '2026-07-06 09:56:03'),
(124, 123, 'report:purchase:detail', '采购报表明细查看', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
(125, 123, 'report:purchase:export', '采购报表导出', 2, NULL, NULL, 2, '2026-07-06 09:56:03'),
-- 销售报表
(126, 119, 'report:sales:list', '销售报表', 1, '/report/sales', NULL, 3, '2026-07-06 09:56:03'),
(127, 126, 'report:sales:detail', '销售报表明细查看', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
(128, 126, 'report:sales:export', '销售报表导出', 2, NULL, NULL, 2, '2026-07-06 09:56:03'),
-- 库存周转报表
(129, 119, 'report:inventory:list', '库存周转', 1, '/report/inventory', NULL, 4, '2026-07-06 09:56:03'),
(130, 129, 'report:inventory:detail', '库存周转明细', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
-- 成本趋势报表
(131, 119, 'report:cost:list', '成本趋势', 1, '/report/cost-trend', NULL, 5, '2026-07-06 09:56:03'),
(132, 131, 'report:cost:detail', '成本趋势明细', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
-- 生产报表
(133, 119, 'report:production:list', '生产报表', 1, '/report/production', NULL, 6, '2026-07-06 09:56:03'),
(134, 133, 'report:production:export', '生产报表导出', 2, NULL, NULL, 1, '2026-07-06 09:56:03'),
-- 财务报表
(135, 119, 'report:finance:list', '财务报表', 1, '/report/finance', NULL, 7, '2026-07-06 09:56:03'),
(136, 135, 'report:finance:export', '财务报表导出', 2, NULL, NULL, 1, '2026-07-06 09:56:03')