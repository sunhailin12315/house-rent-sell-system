# 二手房租售管理系统

基于 **Spring Boot 3 + React** 的全栈二手房租售管理系统，覆盖「小区 — 房源 — 订单 — 支付 — 统计」完整业务闭环，支持管理员 / 经纪人 / 房主 / 会员四种角色。

> **说明**：本项目是对毕业设计《基于 Spring Cloud 的二手房租售管理系统》设计文档的模块化重构实现——修正了原文档的表结构缺失与字段缺口（如售房订单表缺 `house_id/user_id/status`、用户表缺 `username/password`），并按现代工程实践重新组织。开源供学习参考，希望能对做类似系统（权限管理 + 业务流程 + 报表）的朋友有帮助。

## 📸 功能截图

| 登录 / 注册 | 统计仪表盘 |
| --- | --- |
| ![登录](docs/screenshots/01-login.jpg) | ![仪表盘](docs/screenshots/02-dashboard.jpg) |

| 租房房源管理 | 租房订单（状态机操作） |
| --- | --- |
| ![房源](docs/screenshots/03-listing-lease.jpg) | ![订单](docs/screenshots/04-lease-orders.jpg) |

## ✨ 功能特性

**四种角色**（角色-菜单授权，按钮级权限控制）：

| 角色 | 权限范围 |
| --- | --- |
| 👑 管理员 | 系统全量功能 + 用户/角色/菜单管理 + 支付流水 |
| 🤵 经纪人 | 房源发布管理、订单审核、预约跟进、统计查看 |
| 🏠 房主 | 房东直租直售：发布/管理自有房源、审核名下房源订单、处理预约看房 |
| 👤 会员 | 浏览房源、下单支付、预约看房、个人中心、房贷计算器 |

**业务模块**：

- 🔐 **认证授权**：JWT 无状态登录、会员自助注册、动态路由（侧边栏由后端菜单树驱动）、按钮级权限（无权限自动隐藏）
- 👥 **系统管理**：用户/角色/菜单 CRUD、角色菜单授权树、用户 Excel 导入导出、操作日志（AOP 切面落库：操作人/耗时/参数/结果/异常）
- 🏘️ **小区管理**：小区/楼栋信息维护、删除保护（有楼栋或房源引用时拒绝）、级联选择
- 🏠 **房源管理**：租房/售房双线、多图管理（上传+排序+删除）、多条件检索、上下架、**Excel 批量导入导出**（整表校验）
- 📋 **订单管理**：订单状态机（待审核 → 审核通过待支付 → 已支付 → 已完成，含拒绝/取消分支）、**房源快照**、模拟支付 + 支付流水、并发防护
- 📅 **预约看房**：会员发起预约 → 经纪人确认/完成/取消（毕业设计展望功能的落地实现）
- 💬 **在线聊天与消息通知**：STOMP over WebSocket 实时通讯、文本/图片/房源卡片消息、2 分钟撤回窗口、已读回执、会话隐藏、管理员只读监管、业务通知推送（订单审核/支付、预约新建/处理）
- 📊 **统计报表**：总览卡片、月度订单量/成交额趋势、小区维度房源分布（ECharts 图表）、统计导出
- 🧮 **房贷计算器**：等额本息 / 等额本金、完整分期表（纯前端实现）

## 🧱 技术栈

| 层 | 技术 |
| --- | --- |
| 后端 | Java 17 · Spring Boot 3.2.5 · Spring Security 6 · MyBatis-Plus 3.5.5 |
| 认证 | JWT（jjwt 0.12.5，HS256）· Redis 令牌缓存（可一键切换 Caffeine 本地缓存） |
| 实时通讯 | STOMP over WebSocket（@stomp/stompjs v7）· Spring WebSocket 消息代理 |
| 数据库 | MySQL 8.0（19 张表，utf8mb4，逻辑删除） |
| 办公 | EasyExcel 3.3.4（导入/导出）· Hutool 5.8 |
| 接口文档 | springdoc-openapi（Swagger UI，Bearer 调试） |
| 前端 | React 18 · Ant Design 5 · Vite 5 · axios · ECharts 5 · react-router-dom 6 |
| 构建 | Maven 多模块（10 个）· npm（依赖分包构建） |

## 🏗️ 系统架构

**模块化单体**：按业务域拆分 10 个 Maven 模块，`house-admin` 聚合启动。相比微服务，单体部署运维简单；相比大泥球，模块边界清晰、依赖单向。

```mermaid
graph BT
    common["house-common<br/>统一响应 / 异常 / 缓存抽象 / 分页 / 审计基类 / 业务事件"]
    security["house-security<br/>JWT 过滤器 / TokenService / 权限服务 / 401·403"]
    system["house-system<br/>登录注册 / 用户 / 角色 / 菜单 / 操作日志"]
    community["house-community<br/>小区 / 楼栋"]
    listing["house-listing<br/>租 / 售房源 / 图片 / Excel"]
    order["house-order<br/>租 / 售订单 / 支付流水 / 预约"]
    chat["house-chat<br/>STOMP WebSocket / 会话 / 消息 / 通知 / 监管"]
    stat["house-stat<br/>统计聚合（只读 SQL）"]
    admin["house-admin<br/>启动主类 / 配置 / 上传 / Swagger / 数据初始化"]

    security --> common
    system --> security
    community --> security
    listing --> security
    order --> listing
    stat --> security
    admin --> system
    admin --> community
    admin --> listing
    admin --> order
    admin --> chat
    admin --> stat
```

**模块间协作约定**：

- Java 依赖仅一条业务链：`house-order → house-listing`（支付成功后需要条件更新房源状态）
- 聊天模块通过 Spring 事件与订单/预约模块解耦：`house-order` 发布业务事件，`house-chat` 监听并落库通知
- 统计模块**零业务依赖**：全部走独立只读 SQL 聚合
- 跨模块数据回显（如房源列表带小区名、聊天中的房源信息）用只读 SQL，不引入 Java 耦合
- 公共能力（Result/异常/缓存接口/分页/审计字段/业务事件）全部下沉 `house-common`

## 📁 目录结构

```
├── sql/                     # schema.sql（19 表 DDL）· data.sql（角色/菜单/授权/示例数据）· upgrade-chat.sql（增量迁移）
├── house-common/            # 基座：Result · 全局异常 · CacheService 抽象 · PageQuery/PageResult · BaseEntity · 业务事件
├── house-security/          # 安全：JWT 过滤器 · TokenService · @ss 权限服务 · 401/403 统一 JSON
├── house-system/            # 系统：登录/注册 · 用户/角色/菜单 · 操作日志 + LogAspect 切面
├── house-community/         # 小区：小区/楼栋 CRUD · 删除保护
├── house-listing/           # 房源：租/售房源 · 多图 · Excel 导入导出 · 会员可见性控制
├── house-order/             # 订单：租/售订单状态机 · 支付流水 · 预约看房 · 数据范围
├── house-chat/              # 聊天：STOMP WebSocket · 会话/消息/通知 · 业务事件监听 · 管理员监管
├── house-stat/              # 统计：总览/月度趋势/小区分布（只读聚合）
├── house-admin/             # 启动：主类 · MP/Jackson/Swagger/Redis 配置 · 上传 · DataInitializer
├── house-web/               # B 端管理后台：React + Ant Design（19 个页面，权限驱动 UI）
└── house-portal/            # C 端门户：React + Tailwind（藏青设计系，设计文档 docs/portal-design.md）
```

## 🚀 快速开始

### 环境准备

- JDK 17+ · Maven 3.6+ · Node 18+
- MySQL 8.0+
- Redis 5+（**可选**：没有 Redis 时把 `house.cache.provider` 改为 `caffeine` 即可，功能不受影响）

### 1️⃣ 初始化数据库

```bash
mysql -uroot -p --default-character-set=utf8mb4 -e "source sql/schema.sql"
mysql -uroot -p --default-character-set=utf8mb4 -e "source sql/data.sql"
```

> 角色、菜单权限树、示例小区/房源都在 `data.sql`。**默认账号不在 SQL 里**——由后端首次启动时 `DataInitializer` 自动创建（密码 BCrypt 加密，避免 SQL 硬编码哈希）。
>
> Windows 提示：用 `source` 方式导入（客户端直读 UTF-8 文件），避免管道重定向导致中文转码损坏。

### 2️⃣ 配置环境变量

`application.yml` 中所有敏感项均为占位符，**仓库无明文密码**：

| 变量 | 说明 |
| --- | --- |
| `MYSQL_USER` / `MYSQL_PASSWORD` | 数据库账号（必填） |
| `REDIS_PASSWORD` | Redis 密码（`provider=redis` 时必填） |
| `JWT_SECRET` | JWT 签名密钥，**32 字节以上**，生产必改 |

### 3️⃣ 启动后端

```bash
mvn clean package -DskipTests
java -jar house-admin/target/house-admin.jar
```

- 接口：`http://localhost:8080`
- Swagger 文档：`http://localhost:8080/swagger-ui.html`（Authorize 填入登录返回的 token）

### 4️⃣ 启动前端

```bash
cd house-web
npm install
npm run dev        # http://localhost:3000（/api 代理到 8080）
npm run build      # 生产构建（vendor 分包）
```

### 5️⃣ 启动 C 端门户

```bash
cd house-portal
npm install
npm run dev         # http://localhost:3001（/api 与 /profile 代理到 8080）
npm run build       # 生产构建
```

门户是面向会员的 C 端界面：匿名浏览房源/小区、下单支付、预约看房、收藏、在线咨询（STOMP 长连接）、房贷计算器。设计体系为藏青/钢蓝/焦糖价格，完整设计文档见 `docs/portal-design.md`。体验门户用会员账号（member1 或门户自助注册），管理后台用 admin/agent1——后端为单会话设计，同账号双端登录会互踢。

### 6️⃣ 默认账号

| 账号 | 密码 | 角色 | 体验重点 |
| --- | --- | --- | --- |
| `admin` | `admin123` | 管理员 | 系统管理、统计、支付流水、全量数据 |
| `agent1` | `agent123` | 经纪人 | 房源管理、订单审核、预约处理（仅名下房源） |
| `owner1` | `owner123` | 房主 | 房东直租直售：发布房源 → 审核名下订单 → 处理预约 |
| `member1` | `member123` | 会员 | 浏览房源、下单支付、预约、计算器（仅本人订单） |

## 🔑 核心设计（重点借鉴点）

### 1. 订单状态机 + 条件更新防并发

状态流转：`0待审核 → 1审核通过待支付 → 3已支付 → 4已完成`；分支 `0→2拒绝`、`0/1→5取消`。

**所有状态变更都用条件更新**（CAS 思想），受影响行数为 0 即说明状态已被并发修改，直接拒绝：

```java
// 支付：仅当订单仍为"待支付"时置为"已支付"
int rows = baseMapper.update(update, new LambdaQueryWrapper<HouseSellOrder>()
        .eq(HouseSellOrder::getId, id)
        .eq(HouseSellOrder::getStatus, 1));
if (rows == 0) throw new BusinessException("订单状态已变更（可能已支付），请刷新");
```

支付成功后联动房源状态，同样条件更新，**杜绝一房二卖/一房二租**：

```java
// house_sell.type 0待售 → 1已售；返回 0 说明已被并发标记
UPDATE house_sell SET type = 1 WHERE id = ? AND type = 0
```

### 2. 三级数据范围（行级权限）

服务层按角色自动注入查询条件，**不信任前端传参**：

| 角色 | 订单/预约可见范围 |
| --- | --- |
| 会员 | `user_id = 本人`（预约同理 `user_id = 本人`） |
| 经纪人 | `seller_id = 本人`（名下房源产生的订单；预约为 `agent_id = 本人`） |
| 房主 | 同经纪人（名下房源订单/预约）；且房源增删改/上下架**仅限本人发布**（`seller_id` 强校验） |
| 管理员 | 全部 |

订单审核/完成同样校验卖方归属——房主只能处理自己房源的订单，杜绝越权审核。

### 3. 权限模型：菜单即权限

- `sys_menu.perms` 存权限串（如 `system:user:add`），目录(M)/菜单(C)/按钮(F) 统一建模
- 接口侧：`@PreAuthorize("@ss.hasPermi('system:user:add')")`，超管角色权限为 `*:*:*` 通配
- 前端侧：`PermButton` 组件无权限自动不渲染；侧边栏由 `/getRouters` 按角色裁剪
- 方法级权限拒绝由 security 模块的高优先级 `@RestControllerAdvice` 统一转 403 JSON（避免落入兜底 500）

### 4. JWT + Redis 令牌生命周期

```
登录:  BCrypt 校验 → 签发 JWT → LoginUser(含角色/权限) 序列化存 Redis
       key = house:auth:token:{username}，TTL = JWT 有效期(720min)
请求:  解析 JWT 取 username → 读缓存 → 比对令牌一致才放行
登出/改密/停用:  删除缓存 key → 令牌立即失效
```

- **缓存未命中一律视为未登录**（不回源数据库）——否则已登出的令牌会被"复活"
- 同账号后登录顶替先登录（单会话，与 RuoYi 一致）；需要多端在线时把 key 改为按 token 维度即可
- `CacheService` 是抽象接口：Caffeine（本地）/ Redis（远程）一行配置切换，业务零改动

### 5. 房源快照

下单时把房源的地址/价格/户型/面积等**复制进订单表**，房源后续修改、下架不影响历史订单——审核追溯、对账、纠纷处理都基于下单时刻的事实。

### 6. Excel 整表校验导入

EasyExcel 读全部行 → 逐行校验（必填、小区存在性、文件内重复、库内唯一）→ **任一行失败整体拒绝**并返回「行号 + 原因」（事务完整性，避免导入一半的脏状态）；导出跟随当前查询条件，表头即导入模板。

### 7. 逻辑删除 + 应用层唯一性

- 全表 `del_flag` + MyBatis-Plus `@TableLogic`，查询自动过滤
- 用户名/手机号唯一性在**应用层**于 `del_flag=0` 范围内校验（不建 DB 唯一约束）——逻辑删除后原用户名可重新注册（对原文档 9.2 改进点的落地）

### 8. 审计字段自动填充

`BaseEntity` + `MetaObjectHandler`：insert/update 自动填 `create_by/create_time/update_by/update_time`，取当前登录用户，无上下文（启动任务等）兜底 `system`。

### 9. 统一响应与分层异常

- `Result<T>{code,msg,data,success}` 全接口统一；`PageResult{records,total,current,size}` 统一分页
- `GlobalExceptionHandler`：业务异常→业务码、参数校验→400、兜底→500（不暴露堆栈）
- 认证/授权异常由 security 模块处理（401/403 JSON），common 不反向依赖 spring-security

### 10. 实时通讯与令牌失效强制（在线聊天）

聊天提供 **REST 与 STOMP 双通道**，二者共用 `ChatService` 同一套校验与落库逻辑（成员校验、房源卡片权限、2 分钟撤回窗口、推送对方），行为一致：

- **发送/撤回不依赖长连接**：前端走 REST（`POST /chat/message/send`、`PUT /chat/message/recall`），实时连接中断时仍可收发消息，恢复后自动补齐。STOMP（`/app/chat.send`、`/app/chat.recall`）保留为实时通道。
- **「令牌失效后不可再发送」是服务端强制，不依赖客户端**：
  - REST 通道走 Spring Security，令牌失效自然 **401**；
  - STOMP 通道在发送/撤回前对握手令牌做**服务端重校验**（经 `TokenService` 确认缓存中仍是该令牌，未命中或不一致即拒绝），堵住「被顶替者经旧 STOMP 连接继续发消息」的缺口。
- **失效/顶替/登出的断连信号**：`TokenService.deleteLoginUser` 发布 `UserInvalidatedEvent`，`ChatSessionRegistry` 向该用户推送 `/user/queue/force-disconnect` 消息帧；配合型前端收到即时提示「账号已下线」并清登录态跳转登录页（前端同时兼容 WS close 4001 兜底）。

> **已知限制（框架层面，如实说明）**：Spring 公共 STOMP API 不支持服务端直接关闭底层 socket（`SimpSession` 不暴露原生 `WebSocketSession`，持有原始 session 的 handler 由框架内部实例化、无扩展点）。因此**非配合型客户端**在被顶替/登出后、连接自然断开前，仍可能收到推送给**其本人**的消息；`force-disconnect` 消息帧对配合型前端即时生效，而**发送侧的失效拒绝（REST 401 + STOMP 重校验）始终由服务端强制**，与客户端是否配合无关。

## ❓ FAQ

<details>
<summary><b>前端请求全部 404？</b></summary>
检查 vite 代理：dev 模式 <code>/api</code> 代理到 <code>http://localhost:8080</code> 并去掉 <code>/api</code> 前缀（后端无 context-path）。生产部署时把 <code>/api</code> 反向代理到后端即可。
</details>

<details>
<summary><b>没有 Redis 能跑吗？</b></summary>
能。把 <code>application.yml</code> 中 <code>house.cache.provider</code> 改为 <code>caffeine</code>（默认值就是它），令牌缓存在本地内存。代价：应用重启后登录态丢失，需重新登录。
</details>

<details>
<summary><b>跨域报错？</b></summary>
开发环境 <code>SecurityConfig</code> 已放开所有来源；生产环境应收紧为前端实际域名。
</details>

<details>
<summary><b>想看到 Mapper 执行的 SQL？</b></summary>
<code>logging.level.com.biye2026: debug</code> 时会输出 SQL 与参数（日志走 slf4j，不刷屏）。
</details>

<details>
<summary><b>图片上传后访问 404？</b></summary>
<code>/profile/**</code> 静态映射指向 <code>house.upload.path</code>（默认 <code>./upload</code>，相对启动目录）。确认目录存在且进程有写权限；上传接口为 <code>POST /common/upload</code>（multipart，字段名 file）。
</details>

<details>
<summary><b>如何修改 JWT 密钥 / 端口 / 有效期？</b></summary>
环境变量 <code>JWT_SECRET</code>（≥32 字节）；<code>server.port</code>；<code>house.jwt.expire</code>（分钟）。改密后建议同步调整 <code>house.cache.expire-days</code> ≥ 令牌有效期。
</details>

## 🗺️ 可继续的方向

- 真实支付渠道接入（`pay_record.channel` 已预留 ALIPAY/WECHAT 位）
- 房源地图找房（`community.longitude/latitude` 字段已备）
- 操作日志定时清理任务（接口已有：`DELETE /system/operlog/clean`）
- 前后分离部署的 Nginx 配置样例

## 📄 开源协议

[MIT](LICENSE) —— 可免费用于学习与参考，请保留版权声明。如需引用请注明出处。

---

> 如果这个项目对你有帮助，欢迎 ⭐ Star； issue / PR 都欢迎交流。