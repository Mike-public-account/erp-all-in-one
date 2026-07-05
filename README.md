# ERP 进销存供应链管理系统

基于 Spring Boot + Vue 3 构建的企业级 ERP 管理系统，涵盖采购、库存、销售、生产、财务等核心业务模块。

## 🚀 技术栈

### 后端技术栈
| 技术 | 版本 | 描述 |
|------|------|------|
| Java | 17 | 编程语言 |
| Spring Boot | 2.7.18 | 应用框架 |
| MyBatis-Plus | 3.5.3.1 | ORM 框架 |
| MySQL | 8.0+ | 数据库 |
| Redis | 7.0+ | 缓存 |
| JWT | 0.11.5 | 认证授权 |
| Druid | 1.2.20 | 连接池 |
| Maven | 3.8+ | 构建工具 |

### 前端技术栈
| 技术 | 版本 | 描述 |
|------|------|------|
| Vue | 3.4.x | 前端框架 |
| Vite | 6.x | 构建工具 |
| Element Plus | 2.8.x | UI 组件库 |
| Pinia | 2.1.x | 状态管理 |
| Vue Router | 4.4.x | 路由管理 |
| ECharts | 5.5.x | 图表库 |
| Axios | 1.7.x | HTTP 客户端 |

## 📁 项目结构

```
erp-supply-chain/
├── erp-backend/                # 后端 Spring Boot 项目
│   ├── src/main/java/com/erp/
│   │   ├── ErpApplication.java # 启动类
│   │   ├── common/             # 公共模块（工具类、配置、异常处理）
│   │   └── module/             # 业务模块
│   │       ├── system/         # 系统管理（用户、角色、权限、日志）
│   │       ├── base/           # 基础档案（客户、供应商、物料、仓库）
│   │       ├── purchase/       # 采购管理
│   │       ├── inventory/      # 库存管理
│   │       ├── production/     # 生产管理
│   │       ├── sales/          # 销售管理
│   │       ├── finance/        # 财务管理
│   │       └── report/         # 报表中心
│   ├── src/main/resources/
│   │   ├── mapper/             # MyBatis XML 映射文件
│   │   └── application.yaml    # 应用配置
│   └── pom.xml
├── erp-frontend/               # 前端 Vue 项目
│   ├── src/
│   │   ├── api/                # API 接口定义
│   │   ├── composables/        # 组合式函数（分页、表单）
│   │   ├── directive/          # 自定义指令（权限控制）
│   │   ├── layouts/            # 布局组件
│   │   ├── router/             # 路由配置
│   │   ├── stores/             # Pinia 状态管理
│   │   ├── utils/              # 工具函数
│   │   ├── views/              # 页面组件
│   │   ├── App.vue             # 根组件
│   │   ├── main.js             # 入口文件
│   │   └── style.css           # 全局样式
│   ├── index.html
│   ├── vite.config.js
│   └── package.json
├── mysql语句.sql               # 数据库建表语句
├── init_data.sql               # 系统初始化数据（管理员账号、角色、权限菜单）
├── test_data.sql               # 测试数据（可选）
└── README.md                   # 项目说明
```

## 🔧 环境要求

- **JDK**: 17+
- **Node.js**: 20+
- **MySQL**: 8.0+
- **Redis**: 7.0+

## 📦 快速开始

### 1. 克隆项目

```bash
git clone <repository-url>
cd erp-supply-chain
```

### 2. 配置数据库

创建数据库：

```sql
CREATE DATABASE IF NOT EXISTS erp_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

导入建表语句和初始化数据（管理员账号、角色、权限菜单）：

```bash
mysql -u root -p erp_db < mysql语句.sql
mysql -u root -p erp_db < init_data.sql
```

（可选）导入测试数据：

```bash
mysql -u root -p erp_db < test_data.sql
```

### 3. 配置后端

复制配置模板并修改：

```bash
cd erp-backend/src/main/resources
cp application-template.yaml application.yaml
```

编辑 `application.yaml`，配置数据库和 Redis 连接信息：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/erp_db?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai
    username: your_username
    password: your_password
  
  redis:
    host: localhost
    port: 6379
    password: your_redis_password
```

### 4. 启动后端服务

```bash
cd erp-backend
mvn spring-boot:run
```

后端服务启动后访问：`http://localhost:8080`

### 5. 启动前端服务

```bash
cd erp-frontend
npm install
npm run dev
```

前端服务启动后访问：`http://localhost:5173`

## 🔐 登录账户

| 用户名 | 密码 | 角色 | 说明 |
|--------|------|------|------|
| admin | 123456 | 管理员 | 拥有所有权限 |

## 📋 功能模块

### 系统管理
- 用户管理：用户增删改查、密码重置、角色分配
- 角色管理：角色增删改查、权限分配
- 权限管理：权限树管理、菜单配置
- 操作日志：系统操作记录查询

### 基础档案
- 客户管理：客户信息维护
- 供应商管理：供应商信息维护
- 物料管理：物料信息、批次管理
- 仓库管理：仓库信息维护

### 采购管理
- 采购订单：订单创建、审核、入库
- 采购对账：采购结算对账

### 库存管理
- 库存查询：实时库存查看
- 库存记录：出入库记录
- 库存预警：库存不足预警
- 预占管理：订单预占库存

### 生产管理
- BOM管理：物料清单维护
- 工单管理：生产工单创建、领料、完工

### 销售管理
- 销售订单：订单创建、发货、收款
- 物流管理：物流跟踪、对账

### 财务管理
- 成本核算：成本记录查询
- 采购建议：智能采购建议

### 报表中心
- 销售统计：销售数据分析
- 采购统计：采购数据分析
- 库存周转：库存周转率分析
- 成本趋势：成本趋势图表

## 🔒 权限说明

权限系统采用 RBAC（基于角色的访问控制）模型：

- **菜单权限**：控制左侧菜单显示
- **按钮权限**：控制页面操作按钮显示
- **数据权限**：控制数据可见范围

权限码格式：`模块:页面:操作`

示例：`system:user:add`、`purchase:order:audit`

## 📝 API 接口规范

### 接口前缀
所有接口统一前缀：`/api/v1/`

### 响应格式
```json
{
  "code": 200,
  "msg": "操作成功",
  "data": {}
}
```

### 状态码说明
| 状态码 | 说明 |
|--------|------|
| 200 | 成功 |
| 400 | 请求参数错误 |
| 401 | 未登录或token过期 |
| 403 | 权限不足 |
| 500 | 服务器内部错误 |

### 分页参数
采用 MyBatis-Plus Page 规范：
- `pageNum`: 页码（从1开始）
- `pageSize`: 每页条数

## 🏗️ 架构设计

### 后端架构
- **Controller层**：接收请求，参数校验，调用Service
- **Service层**：业务逻辑处理
- **Mapper层**：数据访问层（MyBatis-Plus）
- **Entity层**：数据库实体映射
- **DTO层**：数据传输对象
- **VO层**：视图输出对象

### 前端架构
- **页面层**：Vue 组件，负责UI展示
- **API层**：封装HTTP请求
- **Store层**：Pinia状态管理
- **Composables层**：可复用逻辑封装
- **Directive层**：自定义指令

## 📄 许可证

MIT License

## 🤝 贡献

欢迎提交 Issue 和 Pull Request！

## 📧 联系方式

如有问题，请联系项目维护者。