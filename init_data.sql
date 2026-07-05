-- ============================================================
-- ERP 系统初始化数据
-- 包含：权限菜单、角色、管理员账号、角色权限关联
-- 执行顺序：先执行 mysql语句.sql 建表，再执行此文件初始化数据
-- ============================================================

-- ==================== 权限菜单数据 ====================
INSERT INTO sys_permission (id, parent_id, perm_code, perm_name, perm_type, path, icon, sort_order) VALUES
(1, 0, 'system', '系统管理', 1, '/system', 'Setting', 1),
(2, 1, 'system:user:list', '用户管理', 1, '/system/users', 'User', 1),
(3, 2, 'system:user:add', '新增用户', 2, NULL, NULL, 1),
(4, 2, 'system:user:edit', '编辑用户', 2, NULL, NULL, 2),
(5, 2, 'system:user:delete', '删除用户', 2, NULL, NULL, 3),
(6, 1, 'system:role:list', '角色管理', 1, '/system/roles', 'UserFilled', 2),
(7, 6, 'system:role:add', '新增角色', 2, NULL, NULL, 1),
(8, 6, 'system:role:assign', '分配权限', 2, NULL, NULL, 2),
(9, 6, 'system:role:delete', '删除角色', 2, NULL, NULL, 3),
(10, 1, 'system:perm:list', '权限管理', 1, '/system/permissions', 'Lock', 3),
(11, 0, 'base', '基础档案', 1, '/base', 'Folder', 2),
(12, 11, 'base:material:list', '物料档案', 1, '/base/materials', 'Package', 1),
(13, 12, 'base:material:add', '新增物料', 2, NULL, NULL, 1),
(14, 12, 'base:material:edit', '编辑物料', 2, NULL, NULL, 2),
(15, 12, 'base:material:delete', '删除物料', 2, NULL, NULL, 3),
(16, 11, 'base:supplier:list', '供应商管理', 1, '/base/suppliers', 'Company', 2),
(17, 16, 'base:supplier:add', '新增供应商', 2, NULL, NULL, 1),
(18, 16, 'base:supplier:edit', '编辑供应商', 2, NULL, NULL, 2),
(19, 16, 'base:supplier:delete', '删除供应商', 2, NULL, NULL, 3),
(20, 11, 'base:customer:list', '客户管理', 1, '/base/customers', 'User', 3),
(21, 20, 'base:customer:add', '新增客户', 2, NULL, NULL, 1),
(22, 20, 'base:customer:edit', '编辑客户', 2, NULL, NULL, 2),
(23, 20, 'base:customer:delete', '删除客户', 2, NULL, NULL, 3),
(24, 11, 'base:warehouse:list', '仓库管理', 1, '/base/warehouses', 'Warehouse', 4),
(25, 24, 'base:warehouse:add', '新增仓库', 2, NULL, NULL, 1),
(26, 24, 'base:warehouse:edit', '编辑仓库', 2, NULL, NULL, 2),
(27, 24, 'base:warehouse:delete', '删除仓库', 2, NULL, NULL, 3),
(28, 0, 'purchase', '采购管理', 1, '/purchase', 'ShoppingCart', 3),
(29, 28, 'purchase:order:list', '采购订单', 1, '/purchase/orders', 'ShoppingCart', 1),
(30, 29, 'purchase:order:add', '新增采购订单', 2, NULL, NULL, 1),
(31, 29, 'purchase:order:edit', '编辑采购订单', 2, NULL, NULL, 2),
(32, 29, 'purchase:order:delete', '删除采购订单', 2, NULL, NULL, 3),
(33, 29, 'purchase:order:submit', '提交采购订单', 2, NULL, NULL, 4),
(34, 29, 'purchase:order:review', '审核采购订单', 2, NULL, NULL, 5),
(35, 28, 'purchase:reconciliation:list', '对账结算', 1, '/purchase/reconciliation', 'Receipt', 2),
(36, 0, 'inventory', '库存管理', 1, '/inventory', 'Package', 4),
(37, 36, 'inventory:stock:list', '库存查询', 1, '/inventory/stock', 'Package', 1),
(38, 36, 'inventory:record:list', '库存流水', 1, '/inventory/record', 'List', 2),
(39, 36, 'inventory:preoccupy:list', '预占管理', 1, '/inventory/preoccupy', 'Lock', 3),
(40, 36, 'inventory:warning:list', '库存预警', 1, '/inventory/warning', 'Warning', 4),
(41, 0, 'production', '生产管理', 1, '/production', 'Factory', 5),
(42, 41, 'production:bom:list', 'BOM管理', 1, '/production/bom', 'Tree', 1),
(43, 42, 'production:bom:add', '新增BOM', 2, NULL, NULL, 1),
(44, 42, 'production:bom:edit', '编辑BOM', 2, NULL, NULL, 2),
(45, 42, 'production:bom:delete', '删除BOM', 2, NULL, NULL, 3),
(46, 41, 'production:workorder:list', '工单管理', 1, '/production/workorder', 'List', 2),
(47, 46, 'production:workorder:add', '新增工单', 2, NULL, NULL, 1),
(48, 46, 'production:workorder:submit', '提交工单', 2, NULL, NULL, 2),
(49, 46, 'production:workorder:start', '开始生产', 2, NULL, NULL, 3),
(50, 46, 'production:workorder:complete', '完成生产', 2, NULL, NULL, 4),
(51, 0, 'sales', '销售管理', 1, '/sales', 'TrendCharts', 6),
(52, 51, 'sales:order:list', '销售订单', 1, '/sales/orders', 'TrendCharts', 1),
(53, 52, 'sales:order:add', '新增销售订单', 2, NULL, NULL, 1),
(54, 52, 'sales:order:edit', '编辑销售订单', 2, NULL, NULL, 2),
(55, 52, 'sales:order:delete', '删除销售订单', 2, NULL, NULL, 3),
(56, 52, 'sales:order:submit', '提交销售订单', 2, NULL, NULL, 4),
(57, 52, 'sales:order:review', '审核销售订单', 2, NULL, NULL, 5),
(58, 51, 'sales:logistics:list', '物流对账', 1, '/sales/logistics', 'Ship', 2),
(59, 0, 'finance', '财务管理', 1, '/finance', 'Wallet', 7),
(60, 59, 'finance:cost:list', '成本核算', 1, '/finance/cost', 'Calculator', 1),
(61, 59, 'finance:suggestion:list', '成本建议', 1, '/finance/suggestion', 'Lightbulb', 2),
(62, 0, 'report', '报表中心', 1, '/report', 'PieChart', 8),
(63, 62, 'report:dashboard:list', '数据看板', 1, '/report/dashboard', 'Dashboard', 1),
(64, 62, 'report:purchase:list', '采购报表', 1, '/report/purchase', 'ShoppingCart', 2),
(65, 62, 'report:sales:list', '销售报表', 1, '/report/sales', 'TrendCharts', 3),
(66, 62, 'report:production:list', '生产报表', 1, '/report/production', 'Factory', 4),
(67, 62, 'report:finance:list', '财务报表', 1, '/report/finance', 'Wallet', 5);

-- ==================== 角色数据 ====================
INSERT INTO sys_role (id, role_code, role_name, description) VALUES
(1, 'ROLE_ADMIN', '超级管理员', '拥有系统全部权限'),
(2, 'ROLE_OPERATOR', '普通操作员', '仅基础查询权限'),
(3, 'ROLE_PURCHASE', '采购专员', '物料/供应商/仓库档案、采购单、库存查询权限'),
(4, 'ROLE_SALE', '销售专员', '客户、销售订单、物流对账、库存查看权限');

-- ==================== 管理员用户数据 ====================
-- 初始密码: 123456 (MD5加密)
-- 登录账号: admin
INSERT INTO sys_user (id, username, password, salt, real_name, phone, email, status) VALUES
(1, 'admin', 'e10adc3949ba59abbe56e057f20f883e', 'abc123', '管理员', '13800138000', 'admin@erp.com', 1);

-- ==================== 用户角色关联 ====================
INSERT INTO sys_user_role (user_id, role_id) VALUES
(1, 1);

-- ==================== 角色权限关联 ====================
-- ROLE_ADMIN (超级管理员) - 全部权限
INSERT INTO sys_role_permission (role_id, permission_id) VALUES
(1, 1), (1, 2), (1, 3), (1, 4), (1, 5), (1, 6), (1, 7), (1, 8), (1, 9), (1, 10),
(1, 11), (1, 12), (1, 13), (1, 14), (1, 15), (1, 16), (1, 17), (1, 18), (1, 19), (1, 20),
(1, 21), (1, 22), (1, 23), (1, 24), (1, 25), (1, 26), (1, 27), (1, 28), (1, 29), (1, 30),
(1, 31), (1, 32), (1, 33), (1, 34), (1, 35), (1, 36), (1, 37), (1, 38), (1, 39), (1, 40),
(1, 41), (1, 42), (1, 43), (1, 44), (1, 45), (1, 46), (1, 47), (1, 48), (1, 49), (1, 50),
(1, 51), (1, 52), (1, 53), (1, 54), (1, 55), (1, 56), (1, 57), (1, 58), (1, 59), (1, 60),
(1, 61), (1, 62), (1, 63), (1, 64), (1, 65), (1, 66), (1, 67);

-- ROLE_OPERATOR (普通操作员) - 仅查询权限
INSERT INTO sys_role_permission (role_id, permission_id) VALUES
(2, 2), (2, 6), (2, 12), (2, 16), (2, 20), (2, 24), (2, 29), (2, 37), (2, 38), (2, 42), (2, 46), (2, 52), (2, 58), (2, 60), (2, 61), (2, 63);

-- ROLE_PURCHASE (采购专员)
INSERT INTO sys_role_permission (role_id, permission_id) VALUES
(3, 11), (3, 12), (3, 13), (3, 14), (3, 15), (3, 16), (3, 17), (3, 18), (3, 19), (3, 24), (3, 25), (3, 26), (3, 27),
(3, 28), (3, 29), (3, 30), (3, 31), (3, 32), (3, 33), (3, 34), (3, 35),
(3, 36), (3, 37), (3, 38);

-- ROLE_SALE (销售专员)
INSERT INTO sys_role_permission (role_id, permission_id) VALUES
(4, 11), (4, 20), (4, 21), (4, 22), (4, 23),
(4, 36), (4, 37), (4, 38),
(4, 51), (4, 52), (4, 53), (4, 54), (4, 55), (4, 56), (4, 57), (4, 58),
(4, 62), (4, 63), (4, 65);