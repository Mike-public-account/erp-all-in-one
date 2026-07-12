# 进销存供应链 ERP 系统

> 中小型工贸一体化 ERP：覆盖基础资料、采购、销售、库存、生产、财务核算与报表分析。

本仓库采用前后端分离架构，后端基于 Spring Boot 2.7，前端基于 Vue 3 + Vite，适合作为工贸一体的进销存 + 成本核算系统参考实现。

## 目录

- [项目结构](#项目结构)
- [技术栈](#技术栈)
- [核心功能](#核心功能)
- [环境要求](#环境要求)
- [快速开始](#快速开始)
- [配置说明](#配置说明)
- [前后端对接](#前后端对接)
- [API 文档](#api-文档)
- [常见问题](#常见问题)
- [目录约定](#目录约定)
- [许可](#许可)

## 项目结构

```
.
├── erp-backend/        # Spring Boot 后端服务（Java 17 / Maven）
│   ├── src/main/java/com/erp/
│   │   ├── ErpApplication.java        # 启动类
│   │   ├── common/                    # 通用基础组件
│   │   │   ├── annotation/            #   自定义注解（@DataScope、@RequirePermission、@OperationLog）
│   │   │   ├── aspect/                #   AOP 切面
│   │   │   ├── config/                #   配置类（Redis、WebMvc、MyBatisPlus 等）
│   │   │   ├── constant/              #   业务常量与枚举
│   │   │   ├── entity/                #   基础实体
│   │   │   ├── exception/             #   全局异常处理
│   │   │   ├── interceptor/           #   鉴权 / 权限拦截器
│   │   │   ├── result/                #   统一响应 R<T>
│   │   │   └── utils/                 #   工具类
│   │   └── module/                    # 业务模块
│   │       ├── base/      # 基础资料：客户、供应商、物料、仓库、物料-供应商关系
│   │       ├── purchase/  # 采购：采购单、审核、预付、对账
│   │       ├── sales/     # 销售：销售单、物流、对账
│   │       ├── inventory/ # 库存：出入库、预占、预警
│   │       ├── production/# 生产：BOM、工单、领料、完工
│   │       ├── finance/   # 财务：成本核算、采购建议、周结
│   │       ├── report/    # 报表：Dashboard、库存周转、采购/销售汇总、成本趋势
│   │       └── system/    # 系统：用户、角色、权限、操作日志、登录
│   ├── src/main/resources/
│   │   ├── application.yaml           # 运行时配置
│   │   ├── application-template.yaml  # 配置模板（提交仓库使用）
│   │   └── mapper/                    # MyBatis XML
│   ├── logs/                          # 运行日志
│   └── pom.xml
│
└── erp-frontend/       # Vue 3 前端（Vite / Element Plus / Pinia）
    ├── src/
    │   ├── api/                       # 与后端对接的 axios 请求
    │   ├── composables/               # 组合式函数（usePagination、useDialogForm）
    │   ├── directive/                 # 自定义指令（v-permission）
    │   ├── layouts/                   # 主布局
    │   ├── router/                    # 路由、菜单、权限
    │   ├── stores/                    # Pinia 状态（user、permission）
    │   ├── types/                     # 自动生成的类型
    │   ├── utils/                     # 工具（request、download、dict）
    │   ├── views/                     # 业务页面
    │   │   ├── Dashboard.vue / Login.vue / NotFound.vue
    │   │   ├── base/      # 客户、物料、供应商、仓库
    │   │   ├── purchase/  # 采购订单、对账
    │   │   ├── sales/     # 销售订单、物流
    │   │   ├── inventory/ # 库存列表、出入库记录、预占、预警
    │   │   ├── production/# BOM、工单
    │   │   ├── finance/   # 成本列表、采购建议
    │   │   ├── report/    # 库存周转、成本趋势、采购/销售汇总
    │   │   └── system/    # 用户、角色、权限树、操作日志
    │   ├── App.vue / main.js / style.css
    ├── index.html / jsconfig.json / package.json
    └── dist/                          # 构建产物
```

## 技术栈

### 后端 `erp-backend`

| 类别 | 技术 |
| --- | --- |
| 语言 / 运行时 | Java 17 |
| 框架 | Spring Boot 2.7.18 |
| ORM | MyBatis-Plus 3.5.3.1 |
| 数据库 | MySQL 8（驱动 `com.mysql:mysql-connector-j`） |
| 连接池 | Alibaba Druid 1.2.20（含 Web Stat 控制台 `/druid`） |
| 缓存 | Spring Data Redis（Lettuce） |
| 鉴权 | JWT（jjwt 0.11.5） + 自研拦截器 |
| 工具 | Hutool 5.8.22、Fastjson2 2.0.32、Lombok 1.18.34、Apache POI 5.2.5 |
| API 文档 | springdoc-openapi-ui 1.7.0 |
| 构建 | Maven（含 maven-wrapper） |

### 前端 `erp-frontend`

| 类别 | 技术 |
| --- | --- |
| 框架 | Vue 3.5（`<script setup>` SFC） |
| 构建 | Vite 8 |
| 路由 | Vue Router 4（静态基础路由 + 动态权限路由） |
| 状态 | Pinia 3 |
| UI | Element Plus 2.14（中文 locale，深色主题） |
| 图标 | @element-plus/icons-vue |
| HTTP | Axios 1.18（统一 `request.js` 封装，注入 Bearer Token，401 自动登出） |
| 图表 | ECharts 6 |
| 自动导入 | unplugin-auto-import、unplugin-vue-components |

## 核心功能

- **基础资料管理**：客户、供应商、物料、仓库、多供应商物料关系、物料价格趋势。
- **采购管理**：采购订单录入、审核、预付款与核销、对账单、导入。
- **销售管理**：销售订单、发货登记、物流轨迹、对账、信用预警。
- **库存管理**：出入库流水、批次管理、库存预占、库存上下限预警、预占超时定时任务。
- **生产管理**：BOM 维护、工单创建、领料、完工入库。
- **财务核算**：成本记录、周结定时任务、采购建议生成。
- **报表分析**：Dashboard、库存周转率、采购/销售汇总、成本趋势。
- **系统管理**：用户、角色、权限树（前端动态路由）、登录鉴权、操作日志。
- **横切能力**：基于注解的数据权限 `@DataScope`、权限校验 `@RequirePermission`、操作日志 `@OperationLog`、Redis 分布式锁、统一响应 `R<T>`、全局异常处理。

## 环境要求

- **JDK**：17 及以上
- **Maven**：3.8+（或直接使用 `mvnw`）
- **Node.js**：18+（建议 20 LTS）
- **MySQL**：8.x（创建数据库 `erp_db`）
- **Redis**：6.x 及以上

## 快速开始

### 1. 准备数据库

```sql
CREATE DATABASE erp_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

> 业务表与初始化数据请按团队提供的 SQL 脚本导入（不在本仓库内）。

### 2. 启动后端

```bash
cd erp-backend
# 复制配置模板并按需修改
cp src/main/resources/application-template.yaml src/main/resources/application.yaml
# 修改 application.yaml 中的 datasource、redis、jwt.secret、druid 登录账号

# 方式一：使用本地 Maven
mvn spring-boot:run

# 方式二：使用 maven-wrapper（Windows PowerShell）
./mvnw.cmd spring-boot:run
```

启动成功后：

- 应用地址：`http://localhost:8080`
- Druid 监控：`http://localhost:8080/druid`（账号见 `application.yaml`）
- 健康检查：`http://localhost:8080/actuator/health`

### 3. 启动前端

```bash
cd erp-frontend
npm install
npm run dev
```

默认开发服务：`http://localhost:5173`，已通过 Vite 代理将 `/api/v1` 转发到 `http://localhost:8080`。

### 4. 生产构建

```bash
# 前端
cd erp-frontend
npm run build       # 产物输出到 dist/

# 后端
cd erp-backend
mvn clean package   # 产物输出到 target/erp-backend-1.0.0.jar
java -jar target/erp-backend-1.0.0.jar
```

## 配置说明

后端 `application.yaml` 关键项：

| 配置项 | 说明 |
| --- | --- |
| `server.port` | 端口，默认 `8080` |
| `spring.datasource.url` / `username` / `password` | MySQL 连接信息 |
| `spring.datasource.druid.*` | Druid 连接池与监控 |
| `spring.redis.host` / `port` / `password` | Redis 配置 |
| `jwt.secret` | JWT 签名密钥（务必替换为强随机值） |
| `jwt.expiration` | Token 过期时间（毫秒），默认 `86400000`（24h） |
| `logging.file.name` | 日志文件路径，默认 `logs/erp-backend.log` |
| `spring.servlet.multipart.max-file-size` | 上传文件大小，默认 10MB |
| `mybatis-plus.global-config.db-config.logic-delete-field` | 逻辑删除字段 `isDeleted` |

前端 `vite.config`（如使用代理）应将 `/api/v1` 转发到后端 `8080` 端口，前端 axios `baseURL` 即为 `/api/v1`。

## 前后端对接

- 接口前缀：`/api/v1`
- 鉴权方式：登录接口返回 JWT，前端将其放入请求头 `Authorization: Bearer <token>`，由 `AuthInterceptor` 校验。
- 统一响应：`R<T> = { code: 200, msg: "ok", data: T }`
  - 业务失败：非 `200` 状态码
  - `401`：登录过期，前端自动登出并跳转登录页
  - 文件流（Excel 导出）：响应类型 `blob`，请求时设置 `responseType: 'blob'`
- 前端权限：
  - 登录后调用 `/system/permission/menuTree` 获取菜单与按钮权限
  - 路由由 `src/router/permission.js` 动态注册
  - 按钮级权限使用自定义指令 `v-permission="['code']"`

## API 文档

后端集成 springdoc-openapi-ui，启动后访问：

- Swagger UI：`http://localhost:8080/swagger-ui.html`
- OpenAPI JSON：`http://localhost:8080/v3/api-docs`

## 常见问题

- **登录后立刻 401**：检查 `application.yaml` 的 `jwt.secret` 是否与历史签发一致；或本地时间偏差过大。
- **Druid 监控无法访问**：`stat-view-servlet` 默认开启，路径 `/druid/*`，账号在配置中修改。
- **前端弹窗被遮罩**：项目内已对 ElMessage 强制设置 z-index（见 `src/utils/request.js` 注释）。
- **MySQL 8 时区错误**：`serverTimezone=Asia/Shanghai` 已写入默认连接串。
- **上传文件过大**：调整 `spring.servlet.multipart.max-file-size` / `max-request-size`。
- **生产环境务必**替换 `jwt.secret`、Druid 登录账号、数据库密码等敏感信息。

## 目录约定

- 后端遵循 `controller / service / service.impl / mapper / entity / dto / vo` 分层。
- 业务模块位于 `com.erp.module.*`，通用能力位于 `com.erp.common.*`。
- MyBatis XML 位于 `src/main/resources/mapper/<module>/`。
- 前端 `@/` 别名指向 `src/`；业务页面按模块划分到 `views/<module>/`。
- `target/`、`dist/`、`node_modules/`、`logs/` 等为构建/运行产物，不建议手动修改。

## 许可

仅供学习与内部使用，未经许可请勿用于商业用途。
