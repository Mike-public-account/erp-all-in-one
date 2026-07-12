-- 关闭外键约束检查，避免建表顺序依赖导致创建失败
SET FOREIGN_KEY_CHECKS = 0;

-- ====================== 一、RBAC权限模块（无依赖，最先执行） ======================
CREATE TABLE `sys_user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(50) NOT NULL COMMENT '登录用户名',
  `password` varchar(128) NOT NULL COMMENT 'MD5加盐密码',
  `salt` varchar(32) NOT NULL COMMENT '加密盐值',
  `real_name` varchar(50) DEFAULT NULL COMMENT '真实姓名',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '0禁用 1启用',
  `last_login_time` datetime DEFAULT NULL COMMENT '最后登录时间',
  `last_login_ip` varchar(50) DEFAULT NULL COMMENT '最后登录IP',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除 0未删 1已删',
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_username (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

CREATE TABLE `sys_role` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `role_code` varchar(50) NOT NULL COMMENT '角色编码 ROLE_ADMIN',
  `role_name` varchar(100) NOT NULL COMMENT '角色名称',
  `description` varchar(255) DEFAULT NULL COMMENT '角色描述',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_role_code (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

CREATE TABLE `sys_permission` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '权限ID',
  `parent_id` bigint NOT NULL DEFAULT 0 COMMENT '父ID 0根节点',
  `perm_code` varchar(100) NOT NULL COMMENT '权限标识 purchase:order:add',
  `perm_name` varchar(100) DEFAULT NULL COMMENT '权限名称',
  `perm_type` tinyint DEFAULT NULL COMMENT '1菜单 2按钮 3接口',
  `path` varchar(200) DEFAULT NULL COMMENT '前端路由',
  `icon` varchar(100) DEFAULT NULL COMMENT '菜单图标',
  `sort_order` int NOT NULL DEFAULT 0 COMMENT '排序号',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_perm_code (`perm_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限菜单表';

CREATE TABLE `sys_user_role` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `role_id` bigint NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_user_role (`user_id`,`role_id`),
  CONSTRAINT `fk_sys_user_role_user_id` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_sys_user_role_role_id` FOREIGN KEY (`role_id`) REFERENCES `sys_role` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色中间表';

CREATE TABLE `sys_role_permission` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `role_id` bigint NOT NULL,
  `permission_id` bigint NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_role_perm (`role_id`,`permission_id`),
  CONSTRAINT `fk_sys_role_perm_role_id` FOREIGN KEY (`role_id`) REFERENCES `sys_role` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_sys_role_perm_perm_id` FOREIGN KEY (`permission_id`) REFERENCES `sys_permission` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色权限中间表';

CREATE TABLE `sys_operation_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `user_id` bigint DEFAULT NULL COMMENT '操作人ID',
  `username` varchar(50) DEFAULT NULL COMMENT '操作用户名',
  `module` varchar(50) DEFAULT NULL COMMENT '模块名称',
  `operation` varchar(100) DEFAULT NULL COMMENT '操作描述',
  `method` varchar(200) DEFAULT NULL COMMENT '方法全类名',
  `request_url` varchar(300) DEFAULT NULL COMMENT '请求地址',
  `request_method` varchar(10) DEFAULT NULL COMMENT 'GET/POST',
  `request_params` text DEFAULT NULL COMMENT '请求参数JSON',
  `response_code` int DEFAULT NULL COMMENT '响应码',
  `elapsed_time` int DEFAULT NULL COMMENT '耗时ms',
  `ip_address` varchar(50) DEFAULT NULL COMMENT '客户端IP',
  `error_msg` text DEFAULT NULL COMMENT '异常信息',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY idx_create_time (`create_time`),
  CONSTRAINT `fk_sys_operation_log_user_id` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统操作日志';

-- ====================== 二、基础档案模块（无业务依赖，权限后执行） ======================
CREATE TABLE `bas_material` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '物料ID',
  `material_code` varchar(50) NOT NULL COMMENT '物料编码',
  `material_name` varchar(200) NOT NULL COMMENT '物料名称',
  `material_type` tinyint NOT NULL COMMENT '1原料 2半成品 3成品',
  `spec` varchar(200) DEFAULT NULL COMMENT '规格型号',
  `unit` varchar(20) NOT NULL COMMENT '计量单位',
  `category_id` bigint DEFAULT NULL COMMENT '分类ID',
  `current_stock` decimal(15,4) NOT NULL DEFAULT 0 COMMENT '实际库存',
  `locked_stock` decimal(15,4) NOT NULL DEFAULT 0 COMMENT '锁定预占库存',
  `safety_stock` decimal(15,4) NOT NULL DEFAULT 0 COMMENT '安全库存下限',
  `avg_cost` decimal(15,6) NOT NULL DEFAULT 0 COMMENT '加权平均成本',
  `last_purchase_price` decimal(15,4) DEFAULT NULL COMMENT '最近采购价',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '0停用 1启用',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_material_code (`material_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物料档案';

CREATE TABLE `bas_supplier` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '供应商ID',
  `supplier_code` varchar(50) NOT NULL COMMENT '供应商编码',
  `supplier_name` varchar(200) NOT NULL COMMENT '供应商名称',
  `contact_person` varchar(50) DEFAULT NULL COMMENT '联系人',
  `contact_phone` varchar(20) DEFAULT NULL COMMENT '联系电话',
  `address` varchar(300) DEFAULT NULL COMMENT '地址',
  `longitude` decimal(10,7) DEFAULT NULL COMMENT '经度',
  `latitude` decimal(10,7) DEFAULT NULL COMMENT '纬度',
  `bank_name` varchar(100) DEFAULT NULL COMMENT '开户行',
  `bank_account` varchar(50) DEFAULT NULL COMMENT '银行账号',
  `tax_no` varchar(50) DEFAULT NULL COMMENT '税号',
  `status` tinyint NOT NULL DEFAULT 1,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_supplier_code (`supplier_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='供应商';

CREATE TABLE `bas_customer` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '客户ID',
  `customer_code` varchar(50) NOT NULL COMMENT '客户编码',
  `customer_name` varchar(200) NOT NULL COMMENT '客户名称',
  `contact_person` varchar(50) DEFAULT NULL COMMENT '联系人',
  `contact_phone` varchar(20) DEFAULT NULL COMMENT '电话',
  `shipping_address` varchar(300) DEFAULT NULL COMMENT '收货地址',
  `longitude` decimal(10,7) DEFAULT NULL,
  `latitude` decimal(10,7) DEFAULT NULL,
  `credit_limit` decimal(15,2) NOT NULL DEFAULT 0 COMMENT '授信额度',
  `status` tinyint NOT NULL DEFAULT 1,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_customer_code (`customer_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户档案';

CREATE TABLE `bas_warehouse` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '仓库ID',
  `warehouse_code` varchar(50) NOT NULL COMMENT '仓库编码',
  `warehouse_name` varchar(100) NOT NULL COMMENT '仓库名称',
  `longitude` decimal(10,7) DEFAULT NULL,
  `latitude` decimal(10,7) DEFAULT NULL,
  `address` varchar(300) DEFAULT NULL,
  `manager_id` bigint DEFAULT NULL COMMENT '管理员用户ID',
  `status` tinyint NOT NULL DEFAULT 1,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_warehouse_code (`warehouse_code`),
  CONSTRAINT `fk_bas_warehouse_manager_id` FOREIGN KEY (`manager_id`) REFERENCES `sys_user` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='仓库';

-- 物料供应商多对多（移除supply_price字段，对应你最后的DROP补丁效果）
CREATE TABLE `bas_material_supplier` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `material_id` bigint NOT NULL COMMENT '物料ID',
  `supplier_id` bigint NOT NULL COMMENT '供应商ID',
  `lead_day` int DEFAULT NULL COMMENT '采购交期(天)',
  `min_order_qty` decimal(15,4) DEFAULT NULL COMMENT '最小起订量',
  `is_main` tinyint NOT NULL DEFAULT 0 COMMENT '0备用供应商 1主供应商',
  `remark` varchar(500) DEFAULT NULL COMMENT '合作备注/报价说明',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_material_supplier (`material_id`,`supplier_id`),
  KEY idx_material (`material_id`),
  KEY idx_supplier (`supplier_id`),
  CONSTRAINT `fk_bas_mat_sup_material_id` FOREIGN KEY (`material_id`) REFERENCES `bas_material` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_bas_mat_sup_supplier_id` FOREIGN KEY (`supplier_id`) REFERENCES `bas_supplier` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物料-供应商供货关联多对多表';

-- ====================== 三、采购模块（依赖基础档案物料/供应商/仓库） ======================
CREATE TABLE `pur_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '采购单ID',
  `order_no` varchar(50) NOT NULL COMMENT '采购单号 PO20260622001',
  `supplier_id` bigint NOT NULL COMMENT '供应商ID',
  `warehouse_id` bigint NOT NULL COMMENT '入库仓库',
  `order_status` tinyint NOT NULL COMMENT '1草稿 2待审批 3通过 4部分入库 5全部入库 6取消',
  `total_amount` decimal(15,2) DEFAULT NULL COMMENT '总金额',
  `estimated_arrival_time` datetime DEFAULT NULL COMMENT '预估到货时间',
  `timeout_time` datetime DEFAULT NULL COMMENT '超时自动取消时间',
  `actual_arrival_time` datetime DEFAULT NULL COMMENT '实际到货',
  `purchaser_id` bigint NOT NULL COMMENT '采购员ID',
  `approver_id` bigint DEFAULT NULL COMMENT '审批人',
  `approve_time` datetime DEFAULT NULL COMMENT '审批时间',
  `approve_remark` varchar(500) DEFAULT NULL COMMENT '审批备注',
  `freight_amount` decimal(15,2) DEFAULT 0 COMMENT '整单物流总费用',
  `remark` varchar(500) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_order_no (`order_no`),
  KEY idx_supplier (`supplier_id`),
  KEY idx_status (`order_status`),
  CONSTRAINT `fk_pur_order_supplier_id` FOREIGN KEY (`supplier_id`) REFERENCES `bas_supplier` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_pur_order_warehouse_id` FOREIGN KEY (`warehouse_id`) REFERENCES `bas_warehouse` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_pur_order_purchaser_id` FOREIGN KEY (`purchaser_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_pur_order_approver_id` FOREIGN KEY (`approver_id`) REFERENCES `sys_user` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购订单主表';

CREATE TABLE `pur_order_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '明细ID',
  `order_id` bigint NOT NULL COMMENT '采购单ID',
  `material_id` bigint NOT NULL COMMENT '物料ID',
  `plan_qty` decimal(15,4) NOT NULL COMMENT '计划采购数量',
  `arrived_qty` decimal(15,4) NOT NULL DEFAULT 0 COMMENT '已入库数量',
  `unit_price` decimal(15,4) NOT NULL COMMENT '采购单价',
  `amount` decimal(15,2) DEFAULT NULL COMMENT '小计',
  `tax_rate` decimal(5,2) NOT NULL DEFAULT 0 COMMENT '税率',
  `share_freight` decimal(15,4) DEFAULT 0 COMMENT '该物料分摊物流费',
  `actual_unit_cost` decimal(15,6) DEFAULT 0 COMMENT '分摊物流后实际单件入库成本',
  `remark` varchar(200) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY idx_order_id (`order_id`),
  CONSTRAINT `fk_pur_order_item_order_id` FOREIGN KEY (`order_id`) REFERENCES `pur_order` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_pur_order_item_material_id` FOREIGN KEY (`material_id`) REFERENCES `bas_material` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购单明细';

CREATE TABLE `pur_reconciliation` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '对账ID',
  `reconciliation_no` varchar(50) NOT NULL COMMENT '对账单号 REC20260706001',
  `supplier_id` bigint NOT NULL COMMENT '供应商ID',
  `start_time` datetime NOT NULL COMMENT '对账周期开始',
  `end_time` datetime NOT NULL COMMENT '对账周期结束',
  `total_amount` decimal(15,2) NOT NULL DEFAULT 0 COMMENT '本期入库总金额',
  `prepay_deduct` decimal(15,2) NOT NULL DEFAULT 0 COMMENT '预付抵扣金额',
  `deduction_amount` decimal(15,2) NOT NULL DEFAULT 0 COMMENT '质量/延迟扣款',
  `actual_pay_amount` decimal(15,2) NOT NULL DEFAULT 0 COMMENT '实际应付金额',
  `reconcile_status` tinyint NOT NULL DEFAULT 1 COMMENT '1草稿 2已确认对账 3已付款结清',
  `operator_id` bigint NOT NULL COMMENT '制单人ID',
  `confirm_time` datetime DEFAULT NULL COMMENT '确认对账时间',
  `pay_time` datetime DEFAULT NULL COMMENT '付款结清时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '对账备注',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_reconcile_no (`reconciliation_no`),
  KEY idx_supplier (`supplier_id`),
  KEY idx_status (`reconcile_status`),
  CONSTRAINT `fk_pur_recon_supplier_id` FOREIGN KEY (`supplier_id`) REFERENCES `bas_supplier` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_pur_recon_operator_id` FOREIGN KEY (`operator_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购对账主表';

CREATE TABLE `pur_reconciliation_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '对账明细ID',
  `reconciliation_id` bigint NOT NULL COMMENT '对账主表ID',
  `order_id` bigint NOT NULL COMMENT '采购订单ID',
  `order_item_id` bigint NOT NULL COMMENT '采购订单明细ID',
  `material_id` bigint NOT NULL COMMENT '物料ID',
  `arrived_qty` decimal(15,4) NOT NULL COMMENT '对账入库数量',
  `unit_price` decimal(15,4) NOT NULL COMMENT '对账单价',
  `amount` decimal(15,2) NOT NULL COMMENT '明细小计金额',
  `tax_rate` decimal(5,2) NOT NULL DEFAULT 0 COMMENT '税率',
  `remark` varchar(200) DEFAULT NULL COMMENT '明细备注',
  PRIMARY KEY (`id`),
  KEY idx_reconcile (`reconciliation_id`),
  KEY idx_order_item (`order_id`,`order_item_id`),
  CONSTRAINT `fk_pur_recon_item_recon_id` FOREIGN KEY (`reconciliation_id`) REFERENCES `pur_reconciliation` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_pur_recon_item_order_id` FOREIGN KEY (`order_id`) REFERENCES `pur_order` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_pur_recon_item_order_item_id` FOREIGN KEY (`order_item_id`) REFERENCES `pur_order_item` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_pur_recon_item_material_id` FOREIGN KEY (`material_id`) REFERENCES `bas_material` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购对账关联明细';

CREATE TABLE `pur_order_audit` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '自增主键ID',
  `order_id` bigint NOT NULL COMMENT '采购单主表ID',
  `operator_id` bigint NOT NULL COMMENT '操作人ID（执行审批的登录用户）',
  `auditor_id` bigint NOT NULL COMMENT '审批人ID（拥有审批权限用户）',
  `audit_status` tinyint NOT NULL COMMENT '审批状态 0待审 1通过 2驳回',
  `audit_remark` varchar(500) DEFAULT NULL COMMENT '审批意见',
  `audit_time` datetime DEFAULT NULL COMMENT '审批操作时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '记录更新时间',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除 0未删除 1已删除',
  PRIMARY KEY (`id`),
  -- 业务查询索引：根据采购单号查询全部审批记录
  KEY idx_order_id (`order_id`),
  CONSTRAINT `fk_pur_order_audit_order_id` FOREIGN KEY (`order_id`) REFERENCES `pur_order` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_pur_order_audit_operator_id` FOREIGN KEY (`operator_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_pur_order_audit_auditor_id` FOREIGN KEY (`auditor_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购订单审批记录表';

-- ====================== 四、库存模块（依赖物料、仓库、采购/销售单据） ======================
CREATE TABLE `inv_stock_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '流水ID',
  `material_id` bigint NOT NULL COMMENT '物料ID',
  `warehouse_id` bigint NOT NULL COMMENT '仓库ID',
  `record_type` tinyint NOT NULL COMMENT '1采购入库 2生产领料 3完工入库 4销售出库 5预占 6预出库 7释放 8盘点',
  `stock_status` tinyint NOT NULL COMMENT '1预占 2已入库 3预出库 4已出库',
  `qty_change` decimal(15,4) NOT NULL COMMENT '变动数量 正数入库',
  `unit_cost` decimal(15,6) DEFAULT NULL COMMENT '本次单位成本',
  `total_cost` decimal(15,4) DEFAULT NULL COMMENT '总成本',
  `qty_after` decimal(15,4) DEFAULT NULL COMMENT '变动后库存',
  `avg_cost_after` decimal(15,6) DEFAULT NULL COMMENT '新加权成本',
  `ref_type` varchar(50) DEFAULT NULL COMMENT '单据类型 PUR_ORDER',
  `ref_id` bigint DEFAULT NULL COMMENT '单据主ID',
  `ref_item_id` bigint DEFAULT NULL COMMENT '单据明细ID',
  `operator_id` bigint DEFAULT NULL COMMENT '操作人',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `remark` varchar(200) DEFAULT NULL,
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除 0未删 1已删',
  PRIMARY KEY (`id`),
  KEY idx_material (`material_id`),
  KEY idx_ref (`ref_type`,`ref_id`),
  CONSTRAINT `fk_inv_stock_record_material_id` FOREIGN KEY (`material_id`) REFERENCES `bas_material` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_inv_stock_record_warehouse_id` FOREIGN KEY (`warehouse_id`) REFERENCES `bas_warehouse` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_inv_stock_record_operator_id` FOREIGN KEY (`operator_id`) REFERENCES `sys_user` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存变动流水';

CREATE TABLE `inv_preoccupy` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '预占ID',
  `material_id` bigint NOT NULL,
  `warehouse_id` bigint NOT NULL,
  `preoccupy_type` tinyint DEFAULT NULL COMMENT '1采购预占 2生产预出 3销售预出',
  `qty` decimal(15,4) DEFAULT NULL COMMENT '预占数量',
  `preoccupy_status` tinyint NOT NULL DEFAULT 1 COMMENT '1有效 2释放 3转正',
  `ref_type` varchar(50) DEFAULT NULL,
  `ref_id` bigint DEFAULT NULL,
  `timeout_time` datetime DEFAULT NULL COMMENT '采购超时释放时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `release_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY idx_ref (`ref_id`),
  CONSTRAINT `fk_inv_preoccupy_material_id` FOREIGN KEY (`material_id`) REFERENCES `bas_material` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_inv_preoccupy_warehouse_id` FOREIGN KEY (`warehouse_id`) REFERENCES `bas_warehouse` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存预占记录表';

-- ====================== 五、生产模块（依赖物料、仓库） ======================
CREATE TABLE `pro_bom` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'BOM ID',
  `product_id` bigint NOT NULL COMMENT '成品物料ID',
  `material_id` bigint NOT NULL COMMENT '原料ID',
  `qty_per_unit` decimal(15,6) NOT NULL COMMENT '单件消耗',
  `loss_rate` decimal(5,4) NOT NULL DEFAULT 0 COMMENT '损耗率',
  `unit` varchar(20) DEFAULT NULL,
  `remark` varchar(200) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_product_material (`product_id`,`material_id`),
  CONSTRAINT `fk_pro_bom_product_id` FOREIGN KEY (`product_id`) REFERENCES `bas_material` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_pro_bom_material_id` FOREIGN KEY (`material_id`) REFERENCES `bas_material` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='产品BOM表';

CREATE TABLE `pro_work_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '工单ID',
  `work_order_no` varchar(50) NOT NULL COMMENT '工单编号',
  `product_id` bigint NOT NULL COMMENT '成品物料',
  `plan_qty` decimal(15,4) NOT NULL COMMENT '计划产量',
  `actual_qty` decimal(15,4) NOT NULL DEFAULT 0 COMMENT '完工数量',
  `order_status` tinyint NOT NULL DEFAULT 1 COMMENT '1待生产 2生产中 3完工 4取消',
  `plan_start_time` datetime DEFAULT NULL,
  `plan_end_time` datetime DEFAULT NULL,
  `actual_end_time` datetime DEFAULT NULL,
  `warehouse_id` bigint NOT NULL COMMENT '仓库',
  `creator_id` bigint NOT NULL COMMENT '创建人',
  `total_material_cost` decimal(15,4) DEFAULT NULL COMMENT '原料总成本',
  `unit_material_cost` decimal(15,6) DEFAULT NULL COMMENT '单件成本',
  `remark` varchar(500) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_work_no (`work_order_no`),
  CONSTRAINT `fk_pro_work_order_product_id` FOREIGN KEY (`product_id`) REFERENCES `bas_material` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_pro_work_order_warehouse_id` FOREIGN KEY (`warehouse_id`) REFERENCES `bas_warehouse` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_pro_work_order_creator_id` FOREIGN KEY (`creator_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='生产工单';

CREATE TABLE `pro_work_order_material` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `work_order_id` bigint NOT NULL COMMENT '工单ID',
  `material_id` bigint NOT NULL COMMENT '原料',
  `plan_qty` decimal(15,4) NOT NULL COMMENT '计划领料',
  `actual_qty` decimal(15,4) NOT NULL DEFAULT 0 COMMENT '实际领料',
  `unit_cost` decimal(15,6) DEFAULT NULL,
  `total_cost` decimal(15,4) DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1待领料 2已领料',
  PRIMARY KEY (`id`),
  KEY idx_work_order (`work_order_id`),
  CONSTRAINT `fk_pro_wom_work_order_id` FOREIGN KEY (`work_order_id`) REFERENCES `pro_work_order` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_pro_wom_material_id` FOREIGN KEY (`material_id`) REFERENCES `bas_material` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工单原料明细';

-- ====================== 六、销售模块（依赖客户、物料、仓库） ======================
CREATE TABLE `sal_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '销售单ID',
  `order_no` varchar(50) NOT NULL COMMENT '销售单号',
  `customer_id` bigint NOT NULL COMMENT '客户ID',
  `warehouse_id` bigint NOT NULL COMMENT '发货仓库',
  `order_status` tinyint DEFAULT NULL COMMENT '1草稿 2待出库 3部分出库 4全部出库 6取消',
  `payment_status` tinyint NOT NULL DEFAULT 1 COMMENT '1待收款 2部分 3结清',
  `total_amount` decimal(15,2) DEFAULT NULL,
  `discount_amount` decimal(15,2) NOT NULL DEFAULT 0 COMMENT '优惠金额',
  `actual_amount` decimal(15,2) DEFAULT NULL COMMENT '应收金额',
  `salesman_id` bigint NOT NULL COMMENT '销售员',
  `remark` varchar(500) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_sale_no (`order_no`),
  KEY idx_customer (`customer_id`),
  CONSTRAINT `fk_sal_order_customer_id` FOREIGN KEY (`customer_id`) REFERENCES `bas_customer` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_sal_order_warehouse_id` FOREIGN KEY (`warehouse_id`) REFERENCES `bas_warehouse` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_sal_order_salesman_id` FOREIGN KEY (`salesman_id`) REFERENCES `sys_user` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售订单主表';

CREATE TABLE `sal_order_item` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_id` bigint NOT NULL COMMENT '销售单ID',
  `material_id` bigint NOT NULL COMMENT '成品物料',
  `plan_qty` decimal(15,4) NOT NULL COMMENT '销售数量',
  `shipped_qty` decimal(15,4) NOT NULL DEFAULT 0 COMMENT '已出库',
  `unit_price` decimal(15,4) NOT NULL COMMENT '售价',
  `unit_cost` decimal(15,6) DEFAULT NULL COMMENT '出库成本',
  `amount` decimal(15,2) DEFAULT NULL COMMENT '小计',
  `tax_rate` decimal(5,2) NOT NULL DEFAULT 0,
  `remark` varchar(200) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY idx_order (`order_id`),
  CONSTRAINT `fk_sal_order_item_order_id` FOREIGN KEY (`order_id`) REFERENCES `sal_order` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_sal_order_item_material_id` FOREIGN KEY (`material_id`) REFERENCES `bas_material` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售明细';

CREATE TABLE `sal_logistics` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_id` bigint NOT NULL COMMENT '销售单ID',
  `logistics_company` varchar(100) DEFAULT NULL COMMENT '物流公司',
  `tracking_no` varchar(100) DEFAULT NULL COMMENT '运单号',
  `freight_amount` decimal(10,2) DEFAULT NULL COMMENT '实际运费',
  `estimated_freight` decimal(10,2) DEFAULT NULL COMMENT '预估运费',
  `freight_status` tinyint NOT NULL DEFAULT 1 COMMENT '1未对账 2已对账 3差异',
  `ship_time` datetime DEFAULT NULL COMMENT '发货时间',
  `expected_arrive_time` datetime DEFAULT NULL,
  `actual_arrive_time` datetime DEFAULT NULL,
  `distance_km` decimal(8,2) DEFAULT NULL COMMENT 'Haversine计算距离',
  `reconcile_remark` varchar(300) DEFAULT NULL,
  `operator_id` bigint DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY idx_order (`order_id`),
  CONSTRAINT `fk_sal_logistics_order_id` FOREIGN KEY (`order_id`) REFERENCES `sal_order` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_sal_logistics_operator_id` FOREIGN KEY (`operator_id`) REFERENCES `sys_user` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物流对账表';

-- ====================== 七、财务模块（依赖物料、采购单据） ======================
CREATE TABLE `fin_cost_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `settle_type` tinyint DEFAULT NULL COMMENT '1实时查询 2周结算',
  `settle_period` varchar(20) DEFAULT NULL COMMENT '2026-W25',
  `material_id` bigint DEFAULT NULL COMMENT '成品ID',
  `total_input_qty` decimal(15,4) DEFAULT NULL COMMENT '投产总量',
  `total_material_cost` decimal(15,4) DEFAULT NULL COMMENT '原料总成本',
  `unit_cost` decimal(15,6) DEFAULT NULL COMMENT '单件成本',
  `sale_qty` decimal(15,4) DEFAULT NULL COMMENT '销售数量',
  `sale_amount` decimal(15,2) DEFAULT NULL COMMENT '销售总额',
  `gross_profit` decimal(15,4) DEFAULT NULL COMMENT '毛利',
  `gross_margin` decimal(8,4) DEFAULT NULL COMMENT '毛利率%',
  `calc_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `remark` varchar(300) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY idx_material (`material_id`),
  CONSTRAINT `fk_fin_cost_record_material_id` FOREIGN KEY (`material_id`) REFERENCES `bas_material` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成本核算记录表';

CREATE TABLE `fin_purchase_suggestion` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `material_id` bigint NOT NULL COMMENT '原料ID',
  `current_stock` decimal(15,4) DEFAULT NULL COMMENT '可用库存',
  `safety_stock` decimal(15,4) DEFAULT NULL COMMENT '安全库存',
  `avg_weekly_consumption` decimal(15,4) DEFAULT NULL COMMENT '近四周平均消耗',
  `suggested_qty` decimal(15,4) DEFAULT NULL COMMENT '建议采购量',
  `urgency_level` tinyint DEFAULT NULL COMMENT '1紧急 2建议 3充足',
  `supplier_id` bigint DEFAULT NULL COMMENT '最优供应商',
  `ref_price` decimal(15,4) DEFAULT NULL COMMENT '参考价',
  `calc_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY uk_material (`material_id`),
  CONSTRAINT `fk_fin_pur_sug_material_id` FOREIGN KEY (`material_id`) REFERENCES `bas_material` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_fin_pur_sug_supplier_id` FOREIGN KEY (`supplier_id`) REFERENCES `bas_supplier` (`id`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='智能采购建议';

-- 重新开启外键约束检查
SET FOREIGN_KEY_CHECKS = 1;-- ========================================================
-- 补丁1：创建 sal_order_detail 表（SalOrderMapper.sumSalesWithProfit 引用）
-- ========================================================
CREATE TABLE IF NOT EXISTS `sal_order_detail` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '明细ID',
  `order_id` bigint NOT NULL COMMENT '销售单ID',
  `sale_qty` decimal(15,4) NOT NULL COMMENT '销售数量',
  `sale_amount` decimal(15,2) DEFAULT NULL COMMENT '销售金额',
  `cost_amount` decimal(15,2) DEFAULT NULL COMMENT '成本金额',
  `material_id` bigint NOT NULL COMMENT '物料ID',
  `unit_price` decimal(15,4) NOT NULL COMMENT '销售单价',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售订单明细表（报表专用）';

-- ========================================================
-- 补丁2：为 pro_bom 表添加 product_material_id 字段（ProBomMapper.selectByProductId 引用）
-- ========================================================
ALTER TABLE `pro_bom` ADD COLUMN `product_material_id` bigint DEFAULT NULL COMMENT '成品物料ID（兼容旧代码）' AFTER `product_id`;

-- ========================================================
-- 补丁3：为 inv_preoccupy 表添加 operator_id 字段（InvPreoccupy 实体引用）
-- ========================================================
ALTER TABLE `inv_preoccupy` ADD COLUMN `operator_id` bigint DEFAULT NULL COMMENT '操作人ID' AFTER `ref_id`;

-- ========================================================
-- 补丁4：为 inv_stock_record 表添加 is_deleted 字段（InvStockRecord 实体引用）
-- 注意：建表语句末尾已有此ALTER，但确保已执行
-- ========================================================
ALTER TABLE `inv_stock_record` ADD COLUMN IF NOT EXISTS `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除' AFTER `remark`;

-- 新增物流运费差异字段
ALTER TABLE sal_logistics ADD COLUMN freight_difference DECIMAL(18,4) DEFAULT NULL COMMENT '运费差异（实际运费-估算运费）';