# C 端门户（house-portal）设计文档

| 项 | 内容 |
| --- | --- |
| 版本 | v1.2（设计定稿，未实施；主配色经翡翠绿→深咖/棕金→**藏青**三轮比选，见 §5.3） |
| 日期 | 2026-12-26 |
| 关联工程 | `house-web`（B 端管理后台，现状不动）· 后端 9 模块（仅增量改动） |
| 状态 | 方案已与需求方确认：独立子项目 / 匿名浏览 / 响应式移动端 / 在线咨询与收藏纳入范围 |
| 视觉设计稿 | Ardot「安家·C端门户」：https://ardot.tencent.com/file/762278364680951 —— 5 个 Desktop 1440px 高保真页面：首页 / 房源搜索 / 房源详情 / 个人中心 / 登录注册（藏青配色，真实小区房源数据 + AI 生成配图） |

---

## 1. 背景与目标

### 1.1 现状问题

现有 `house-web` 是纯 B 端管理 SPA（AntD 表格 + 表单），四种角色（管理员/经纪人/房主/会员）共用同一套界面：

- 会员登录后被 `HomeRedirect` 带到「租房房源」**管理表格页**，侧边栏显示「小区管理 / 房源管理」等管理菜单，与"找房、租房用户"身份严重错位；
- 房源展示是后台表格形态，没有图片卡片流、详情轮播、筛选交互等 C 端体验；
- 「浏览 → 下单 → 审核 → 支付 → 完成」业务闭环的后端能力已齐备，但缺少面向真实用户的入口。

### 1.2 目标

新建 **C 端门户 `house-portal`**（贝壳/链家式体验），形成「管理后台 + C 端门户」双前端架构：

1. **匿名可浏览**：未登录用户可搜索、查看房源与小区详情（下单/支付/预约/聊天/收藏才要求登录）；
2. **交易闭环**：确认订单 → 卖方审核 → 模拟支付 → 完成，全程状态可视；
3. **个人中心**：我的订单、我的预约、我的收藏、资料与密码、消息通知；
4. **在线咨询**：基于现成的 `house-chat` 模块（REST + WebSocket）补齐 C 端聊天 UI；
5. **响应式**：桌面 / 平板 / 手机三档自适应，不做独立移动版。

### 1.3 非目标（本期不做）

- 真实支付渠道接入（沿用模拟支付，`pay_record.channel` 已预留 ALIPAY/WECHAT）；
- 地图找房（`community.longitude/latitude` 字段已备，留作展望）；
- 房源收藏的"收藏数热度排序"等运营玩法（表设计预留扩展，见 4.3）；
- SEO / SSR（纯 CSR SPA，与 house-web 一致）。

---

## 2. 已确认决策

| # | 决策点 | 结论 |
| --- | --- | --- |
| 1 | 门户载体 | **新建独立子项目 `house-portal`**（与 house-web 平级，同一后端） |
| 2 | 浏览门槛 | **支持匿名浏览**：后端新增 `/portal/**` 开放只读接口（permitAll） |
| 3 | 品牌主色 | **藏青**（2026-12-26 第三轮比选定稿：翡翠绿→深咖/棕金→藏青）：主藏青 `#1D3557` + 钢蓝点缀 + 焦糖红价格，令牌见 §5.3；品牌名占位「安家」，可随时改名 |
| 4 | 在线咨询 | **纳入范围**（阶段 4），复用 house-chat 全部现成接口 |
| 5 | 房源收藏 | **纳入范围**（阶段 0 建表建接口，阶段 2 上按钮，阶段 3 个人中心列表） |
| 6 | 移动端 | **响应式适配**（三档断点），不做独立 App/小程序 |
| 7 | 推进方式 | 先出本设计文档，评审通过后再动代码 |

---

## 3. 总体架构

```
biye2026/
├── house-web/          # B 端管理后台（React + AntD，:3000，现状不动）
├── house-portal/       # ★ C 端门户（React + Tailwind，:3001，新增）
│     └── /api、/profile 均代理到后端 :8080
├── house-common / security / system / community / listing / order / stat / chat / admin
│     └── 后端仅两处增量：① /portal/** 开放只读接口 ② 收藏表 + 收藏接口（见 §4）
└── sql/                # schema.sql 追加 house_favorite 表；data.sql 不动（收藏无需菜单权限）
```

**技术选型**（与 house-web 同栈，降低维护成本；UI 层换用 Tailwind 自建组件以获得 C 端视觉）：

| 层 | 选型 | 说明 |
| --- | --- | --- |
| 构建 | Vite 5 | 与 house-web 一致，端口 3001 |
| 框架 | React 18 + react-router-dom 6 | 同上 |
| 样式 | **Tailwind CSS 3** | 设计令牌见 §5.3；不引入 AntD |
| 请求 | axios | 封装对齐 house-web `request.js`（Result 解包 / 401 拦截） |
| 日期 | dayjs | 租期、预约时间、消息时间用 |
| 图表 | （可选）ECharts 5 | 仅当后续做价格趋势页时引入，本期不装 |

**部署**：

- 开发：两个前端各自 `npm run dev`（3000 / 3001），后端 :8080；
- 生产：nginx 同域双前端——`/` → portal 静态资源、`/admin` → house-web 静态资源、`/api` 与 `/profile` 反代 :8080；CORS 由开发全放开收紧为前端域名白名单（呼应 README FAQ）。

---

## 4. 后端设计

> 原则：**薄 Controller + 复用现有 Service**。会员可见性控制（服务层强制 `status=1`）、数据范围（行级权限）、订单状态机并发防护全部沿用现状，门户只新增"匿名只读"与"收藏"两块。

### 4.1 改动清单

| 位置 | 改动 | 量级 |
| --- | --- | --- |
| `house-listing` | 新增 `PortalHouseController`（/portal/houses）、`HouseFavoriteController`（/listing/favorite）、`HouseFavorite` 实体 + Mapper | 中 |
| `house-community` | 新增 `PortalCommunityController`（/portal/communities） | 小 |
| `house-stat` | 新增 `PortalStatController`（/portal/stats，可选） | 小 |
| `house-security` | `SecurityConfig` permitAll 清单追加 `"/portal/**"`（一行） | 微 |
| `sql/schema.sql` | 追加 `house_favorite` 建表语句 | 微 |
| 其余模块 | **零改动**（登录/注册/订单/支付/预约/个人中心/聊天/通知全部复用） | — |

### 4.2 开放只读接口（/portal/**，permitAll）

统一返回 `Result<T>` / `PageResult<T>`（复用 house-common），分页参数 `page`/`size` 对齐 `PageQuery`。

#### ① GET /portal/houses —— 房源搜索（租/售统一入口）

| 参数 | 类型 | 说明 |
| --- | --- | --- |
| category | lease \| sell | 必填，房源类别 |
| keyword | string | 模糊匹配地址；扩展联查小区名（listing 已有 communityName 只读 SQL 先例） |
| communityId | long | 小区筛选 |
| minPrice / maxPrice | decimal | 映射 `minHouseMoney` / `maxHouseMoney` |
| layout / decoration / orientation / houseType | string | 户型（如"3室2厅"）/ 装修（毛坯/简装/精装/豪装）/ 朝向 / 房产类型（公寓/别墅/住宅/平房） |
| sort | newest \| price_asc \| price_desc | 默认 newest（create_time 倒序） |

**服务端强制规则（不信任前端传参，与三级数据范围同一思想）**：

- `status = 1`（已上架）恒定注入，忽略客户端传入；
- category=sell 时强制 `type = 0`（待售），**已售房源绝不出现在 C 端**；category=lease 时强制 `type = 0`（出租中）；
- 忽略 `sellerId` 参数（不暴露按卖方检索）。

**响应 VO `PortalHouseVo`（脱敏，见 §4.4）**：

```jsonc
{
  "id": 1, "category": "lease",
  "address": "浑南区社区路100号万科城市花园 3栋2单元1801",
  "houseMoney": 3200,          // 租：元/月；售：元（前端换算"万"）
  "initMoney": 3200,           // 押金/意向金
  "houseSize": 89.5, "layout": "3室2厅", "houseType": "住宅",
  "floor": 18, "totalFloor": 30, "orientation": "南北", "decoration": "精装",
  "communityId": 1, "communityName": "万科城市花园",
  "imageUrl": "/profile/upload/xxx.jpg",   // 主图；列表不返回多图与描述
  "sellerName": "王房东", "mobileMasked": "138****5678"
}
```

#### ② GET /portal/houses/{category}/{id} —— 房源详情

- 在列表 VO 基础上追加：`imageUrls`（多图）、`description`（房源描述）；
- 未上架（status≠1）或已售/已租（type≠0）→ 抛业务异常（"房源不存在或已下架"），**不返回 404 裸页面**，保持 Result 契约；
- `remark`（内部备注）、`sellerId`、审计字段一律不输出；`mobile` 只给脱敏形态。

#### ③ GET /portal/houses/{category}/{id}/contact —— 登录后取联系方式（需认证，非 permitAll）

- 任何**已登录**用户可取该房源卖方完整电话（产品决策：登录即可见；如后续要收紧为"仅下单后可见"，在此接口加校验即可）；
- 访客调用返回 401 → 前端引导登录。

#### ④ GET /portal/communities、GET /portal/communities/{id} —— 小区列表/详情

- 列表：`keyword`（名称/区域模糊）、分页；VO：`id/name/address/region/buildYear/totalBuildings/totalHouseholds/propertyName?/facility/最低价房源起`（可选联查）；
- 详情：全字段 + `facility` 配套标签 + description；
- 用途：首页热门小区、搜索页筛选下拉、小区详情页。

#### ⑤ GET /portal/stats —— 首页数据条（可选）

- 走 house-stat 只读 SQL（零业务依赖惯例）：在售套数、在租套数、小区总数、（可选）累计成交单数；
- 纯聚合计数，无敏感数据，permitAll。

### 4.3 收藏功能（新增）

**归属模块**：`house-listing`（收藏的对象是房源）。

**建表**（`sql/schema.sql` 追加）：

```sql
CREATE TABLE `house_favorite` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`     BIGINT      NOT NULL COMMENT '收藏人用户ID',
  `house_kind`  VARCHAR(10) NOT NULL COMMENT '房源类别：lease/sell',
  `house_id`    BIGINT      NOT NULL COMMENT '房源ID',
  `create_time` DATETIME    DEFAULT NULL COMMENT '收藏时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_house` (`user_id`, `house_kind`, `house_id`),
  KEY `idx_house` (`house_kind`, `house_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房源收藏（用户行为关系表）';
```

**设计说明（有意例外，需评审确认）**：

- **物理删除、不加 `del_flag`**：项目惯例是全表逻辑删除，但收藏是纯行为关系表，无审计/追溯价值；"取消收藏 → 再次收藏"若走逻辑删除会与唯一键冲突（同一 user+house 只能有一行未删记录，删了再插会撞 uk）。物理删除最贴合语义，且实现最简单。
- **DB 唯一键兜底**：与用户名的"应用层唯一"不同，收藏并发双写概率低、且重复收藏本身无业务危害，直接建 `uk_user_house`，接口做"存在即幂等返回成功"。
- 实体不继承 `BaseEntity`（无 create_by/update_by 审计需求），仅 `create_time`。

**接口**（挂登录即可，**不加 @PreAuthorize 权限串**——与"订单取消/预约取消仅校验归属"同一模式；`user_id` 恒取 `SecurityUtils.getUserId()`，不信任前端）：

| 接口 | 说明 |
| --- | --- |
| `POST /listing/favorite/{houseKind}/{houseId}` | 收藏（幂等：已收藏直接返回成功）；校验房源存在且已上架 |
| `DELETE /listing/favorite/{houseKind}/{houseId}` | 取消收藏（物理删除本人记录） |
| `GET /listing/favorite/check?houseKind=&houseId=` | 是否已收藏 → `Result<Boolean>`（详情页心形按钮状态） |
| `GET /listing/favorite/list?houseKind=&page=&size=` | 我的收藏分页，VO 复用 `PortalHouseVo` + `favoritedTime`；联查房源当前状态，**已下架/已售的收藏标灰显示"已失效"**（数据保留，便于追溯） |

**可选增强**（不阻塞主线）：`PortalHouseVo` 附 `favoriteCount`（left join count），房源卡片显示"N 人已收藏"作为热度信号。

### 4.4 安全与脱敏规则

| 规则 | 内容 |
| --- | --- |
| 公开 VO 白名单制 | `PortalHouseVo` 只输出 §4.2 列出的字段；`remark/sellerId/mobile(全号)/create_by/update_*/status/type` 一律不进公开 VO |
| 手机号脱敏 | 公开接口固定 `138****5678` 形态；全号仅经 ③ contact 接口（登录后可见） |
| 强制过滤服务端注入 | status=1、type=0 由服务端写死，前端传参无效（对齐"不信任前端传参"原则） |
| permitAll 范围 | 仅 `/portal/**` 与收藏无关；写操作（下单/支付/预约/收藏/聊天）全部维持认证要求 |
| 存量接口 | 不动。会员权限矩阵（data.sql role_id=3）已覆盖门户全部登录态动作，**无需新增菜单/授权 SQL** |

### 4.5 复用的存量接口（零改动清单）

| 能力 | 接口 | 会员权限核验结果 |
| --- | --- | --- |
| 登录/注册/登出 | `POST /login`、`POST /register`、`POST /logout`、`GET /captchaImage` | 公开接口 ✓（RegisterBody 无 role 字段，注册即会员 ✓） |
| 用户信息 | `GET /getInfo` | ✓ |
| 个人资料/改密 | `GET/PUT /system/user/profile`、`PUT /system/user/profile/updatePwd` | 仅登录即可，无 @PreAuthorize ✓ |
| 下单 | `POST /order/lease`、`POST /order/sell` | `order:*:add` ✓；快照/订单号/user_id 服务端生成 ✓ |
| 支付 | `PUT /order/lease/pay/{id}`、`PUT /order/sell/pay/{id}` | `order:*:pay` ✓（CAS 条件更新防并发已内建） |
| 取消订单 | `PUT /order/{kind}/cancel/{id}` | 仅登录 + 服务层归属校验 ✓ |
| 我的订单 | `GET /order/{kind}/list`、`GET /order/{kind}/{id}` | `order:*:list/query` ✓，数据范围=本人 ✓ |
| 预约 | `POST /order/appointment`、`GET /order/appointment/list`、`PUT /order/appointment/cancel/{id}` | `order:appointment:add/list` ✓、取消仅登录 ✓ |
| 聊天 | `POST /chat/conversation`、`GET /chat/conversation/list`、`GET /chat/message/list`、`PUT /chat/conversation/hide/{id}`、`PUT /chat/message/read`、`GET /chat/house/status` | `chat:conversation:add/list` ✓ |
| 通知 | `GET /notice/list`、`GET /notice/unreadCount`、`PUT /notice/read/{id}`、`PUT /notice/readAll` | 仅登录 ✓ |
| WebSocket | `/ws/**`（握手 token 走查询参数，ChatHandshakeInterceptor 校验） | permitAll 已配 ✓ |

---

## 5. 前端设计

### 5.1 信息架构与路由

| 路由 | 页面 | 需登录 | 主要数据来源 |
| --- | --- | --- | --- |
| `/` | 首页 | 否 | /portal/stats、/portal/houses（精选）、/portal/communities |
| `/houses` | 房源搜索 | 否 | /portal/houses（筛选状态同步 URL query，可分享） |
| `/houses/:kind/:id` | 房源详情（kind=lease\|sell） | 否（动作要登录） | /portal/houses/{kind}/{id}、/portal/communities/{id}、favorite/check |
| `/communities` | 小区列表 | 否 | /portal/communities |
| `/communities/:id` | 小区详情 | 否 | /portal/communities/{id} + /portal/houses?communityId= |
| `/login`、`/register` | 登录 / 注册 | 否 | /login、/register（+ /captchaImage 如启用验证码） |
| `/order/confirm` | 确认订单（query: kind, houseId） | **是** | 房源详情 + /getInfo 预填联系人 |
| `/pay/:kind/:orderId` | 模拟支付 | **是** | GET /order/{kind}/{id} → PUT /order/{kind}/pay/{id} |
| `/user` | 个人中心（布局：侧边导航） | **是** | — |
| ├ `/user/orders` | 我的订单（租/售 Tab） | 是 | /order/{kind}/list |
| ├ `/user/appointments` | 我的预约 | 是 | /order/appointment/list |
| ├ `/user/favorites` | 我的收藏 | 是 | /listing/favorite/list |
| ├ `/user/notices` | 消息通知 | 是 | /notice/* |
| └ `/user/profile` | 资料 / 修改密码 | 是 | /system/user/profile* |
| `/mortgage` | 房贷计算器 | 否 | 纯前端（迁移 house-web 逻辑） |
| `/chat` | 在线咨询（query: conversationId） | **是** | /chat/* + WebSocket |
| `*` | 404 | 否 | — |

### 5.2 页面详细设计

#### 首页 `/`

自上而下：

1. **Header**（全局）：Logo「安家」+ 导航（租房 / 二手房 / 小区 / 房贷计算器）+ 搜索入口 + 右侧（未登录：登录/注册按钮；已登录：头像下拉 → 个人中心/我的收藏/消息(未读数角标)/退出 + 聊天入口图标）；
2. **Hero 搜索卡**：租/售 Tab 切换 + 关键词输入（地址/小区名）+ 小区下拉直达 + 搜索按钮；背景用浅绿渐变或小区实拍图；
3. **数据条**：在售 X 套 · 在租 Y 套 · 覆盖 Z 个小区（/portal/stats，数字滚动动画）；
4. **精选房源**：租、售双栏各 4 张卡片（最新上架），卡片组件见下；
5. **热门小区**：小区卡片横排（名称/区域/建成年代/配套标签/均价或起租价）；
6. **交易流程 Steps**：「找好房 → 在线下单 → 卖方审核 → 模拟支付 → 交易完成」，建立信任感（毕设讲解点）；
7. **Footer**：项目说明（毕业设计署名位）、备案号占位、链接。

**房源卡片 `HouseCard`**（全站复用）：

```
┌────────────────────────────┐
│  4:3 主图（懒加载+渐变占位）   │ ← 右上：收藏心形（登录用户可见可点）
│                            │   ← 左上：类别角标（租/售）+ 状态标签（精装等）
├────────────────────────────┤
│  ¥3200/月（价格橙色大字）      │
│  浑南区·万科城市花园 3室2厅     │ ← 地址为标题，小区名绿色
│  89.5㎡ | 南北 | 18/30层       │ ← meta 行
│  [精装] [住宅] [近地铁]        │ ← 标签行（decoration/houseType/小区 facility 关键词）
└────────────────────────────┘
```

#### 房源搜索 `/houses`

- 顶部：租/售 Tab（切换清价格筛选，单位不同）；
- 筛选栏：小区下拉（/portal/communities 全量或搜索式下拉）、价格区间（双输入框 + 快捷档：租 ≤1k / 1-2k / 2-3k / 3k+；售 ≤50万 / 50-80万 / 80-120万 / 120万+）、户型、装修、朝向、房产类型；「清空筛选」按钮；
- 排序：最新 / 价格从低到高 / 价格从高到低；
- 结果区：结果计数 + 卡片网格（桌面 3 列 / 平板 2 列 / 移动 1 列）+ 分页器 + 空状态插画（"没有找到符合条件的房源，试试放宽筛选"）；
- **筛选状态全部写入 URL query**（`/houses?category=lease&communityId=1&minPrice=1000&sort=price_asc&page=2`），刷新/分享/回退不丢状态。

#### 房源详情 `/houses/:kind/:id`

- **左侧画廊**：主图大图 + 缩略图条（点击切换、左右箭头、键盘支持）；无图时渐变占位；
- **右侧信息面板**：
  - 价格区：大字价格（租 X 元/月 / 售 X 万）+ 押金/意向金；
  - 核心属性网格：户型 / 面积 / 朝向 / 楼层(所在/总) / 装修 / 房产类型；
  - 标签行；房源描述（description，可展开）；
- **小区卡片**：名称、地址、建成年代、物业、配套 facility 标签 → 点击进小区详情；
- **发布者卡片**：房东/经纪人姓名 + 脱敏电话；登录用户显示「查看完整号码」（走 contact 接口）或「在线咨询」；
- **收藏心形**：登录用户可点（favorite/check 初始化，POST/DELETE 切换，未登录点击 → 登录引导）；
- **吸底操作栏**（移动端固定底部，桌面右侧悬浮或吸底均可）：`预约看房`（Modal：预约时间 datetime-picker ≥ 当前时间、联系人/电话预填 profile、备注 → POST /order/appointment）｜`立即下单`（→ /order/confirm?kind=&houseId=，未登录先跳登录带 redirect）｜`在线咨询`（→ POST /chat/conversation {target: sellerId?, houseId, houseKind}——sellerId 不在公开 VO 中，**实施时确认会话发起是否可由服务端按 houseId 反查 seller**，若必须前端传 target，则 contact 接口顺带返回 sellerUserId，登录后可得）｜`取消/收藏`次要操作；
- 失效态：房源已下架/已售 → 整页提示"该房源已下架"，隐藏操作栏，保留"看同类房源"推荐位；
- **同类推荐**：同小区或同户型其他在架房源 3-4 张卡片。

#### 登录 / 注册

- 分屏布局：左侧品牌区（渐变绿 + slogan + 流程 Steps 缩略），右侧表单卡；
- 登录：用户名/密码（+ 验证码如 `/login` 契约启用 captchaImage 流程，实施时对齐 house-web login 页）；支持 `?redirect=` 回跳；
- 注册：用户名(3-20) / 密码(5-20) / 确认密码 / 昵称 / 手机号 / 邮箱（对齐 RegisterBody 校验规则，前端同规则即时校验）；注册成功 → 自动登录或跳登录页；
- 提示文案：管理后台账号（admin/agent1/owner1）不在门户注册，门户注册即会员。

#### 确认订单 `/order/confirm`

- 房源快照卡（图 + 地址 + 户型面积 + 价格）——注明"下单时快照固化，卖方后续修改不影响本订单"（毕设讲解点）；
- 租：租期开始/结束（DatePicker 范围，默认今起一年）；售：无租期；
- 联系人：姓名（默认 profile 昵称）、电话（默认 profile 手机）可改；
- 支付金额：只读展示默认值（租=月租金、售=售价；服务端默认逻辑），**不允许前端改金额**（DTO 虽接收 userMoney，UI 不开放编辑，防篡改，服务端本有默认覆盖）；
- 备注 textarea；
- 提交 → `POST /order/{kind}` → 成功页/弹层："订单已提交，等待卖方审核"，引导去 `/user/orders`；
- 防重：提交按钮 loading + 禁用；已下单未支付的同房源再次下单由服务端状态机/房源状态约束兜底（已售 type=1 后接口自然拒绝）。

#### 模拟支付 `/pay/:kind/:orderId`

- 订单摘要（房源快照、金额、订单号、状态）；仅 `status=1 待支付` 可进入，否则提示当前状态；
- 渠道选择卡：支付宝 / 微信（mock UI，`pay_record.channel` 已预留枚举）；
- 「确认支付」→ `PUT /order/{kind}/pay/{id}` → 成功页：绿色对勾动画 + 金额 + "支付成功，等待卖方完成交易" + 按钮（查看订单 / 回首页）；
- 并发失败（服务端 CAS 返回"订单状态已变更"）→ 提示刷新订单状态。

#### 个人中心 `/user/*`

- 布局：左侧导航（订单/预约/收藏/消息/资料）+ 右侧内容；移动端顶部 Tab 横滑；
- **我的订单**：租/售 Tab；卡片列表：房源快照缩略 + 订单号 + 金额 + 状态徽章 + 提交时间；状态操作按状态机渲染——`待支付`→[去支付][取消]，`待审核/已拒绝`→[取消]（拒绝时展示拒绝原因如有），`已支付/已完成`→[查看详情]（详情 Modal/抽屉：完整快照 + 状态时间线 Steps：提交→审核→支付→完成）；
- **我的预约**：列表（房源地址、预约时间、状态徽章：待处理/已确认/已完成/已取消）；`待处理`→[取消]；已确认的高亮显示跟进经纪人；
- **我的收藏**：租/售 Tab；卡片流复用 HouseCard；失效收藏（已下架/已售）置灰 + "已失效"角标 + 移除按钮；
- **消息通知**：未读角标列表（/notice/list、unreadCount），点击已读（read/{id} / readAll）；
- **资料**：昵称/手机/邮箱表单（PUT /system/user/profile）+ 修改密码卡（旧密码/新密码/确认，PUT updatePwd，改密成功提示重新登录——后端会删令牌缓存）。

#### 房贷计算器 `/mortgage`

- 迁移 house-web `tool/mortgage` 纯前端逻辑（等额本息/等额本金 + 完整分期表），按门户设计系统重绘 UI；
- 入口：Header 导航 + 房源详情页可选挂"月供估算"小工具（售房卡片价格旁，可选增强）。

#### 在线咨询 `/chat`

- 双栏：左会话列表（对方昵称/头像、最后消息摘要、时间、未读角标；支持隐藏会话 hide 接口）+ 右聊天面板；
- 聊天面板：历史消息倒序分页拉取后正序渲染（message/list）、房源卡片消息（关联房源图 + 价格 + 状态，点击查 house/status 提示是否下架）、输入框发送（WebSocket 推送，`/ws/**` 握手 token 走查询参数，具体端点路径实施时对照 ChatConfig）、已读回执（进入会话 markRead）；
- 断线重连：指数退避，重连后拉未读；
- 入口：Header 聊天图标（未读角标）+ 房源详情「在线咨询」直达 `?conversationId=`；
- 管理端已有「聊天监管」（管理员侧），门户侧无需新增监管功能。

#### 404 页

- 插画 + "页面走丢了" + 回首页/去搜索按钮。

### 5.3 设计系统（Tailwind 令牌）

**品牌**：名占位「安家」（可改），主色**藏青**（2026-12-26 三轮比选定稿：翡翠绿→深咖/棕金→藏青）——藏青传递专业、可信赖的交易安全感，钢蓝作辅助色拉开层次，焦糖红价格点保持国内房产 App 的价格心智；区别于管理后台的 AntD 蓝，门户用更深的藏青 + 冷灰蓝底区分。

| 令牌 | 值 | 用途 |
| --- | --- | --- |
| `primary` | `#1D3557`（藏青），hover `#14263E`，浅底 `#E7EDF3` | 主按钮、Logo、租/售角标、Tab 选中、链接 |
| `accent` | 钢蓝 `#3E6C9E`（文字/图标：数据数字、步骤序号、标题accent词、小区名、箭头）· 浅钢蓝 `#6FA3CC`（深底 Logo mark） | 辅助强调层次 |
| `price` | `#C2410C`（焦糖红） | 价格数字专用强调色 |
| `text-1 / text-2 / text-3` | `#1C2B3A` / `#5A6A7A` / `#93A0AE` | 标题 / 正文 / 占位与辅助 |
| `bg-page / bg-card` | `#F4F6F9`（冷灰蓝）/ `#FFFFFF` | 页面底 / 卡片 |
| `border / input-bg` | `#DCE3EA` / `#EDF1F5` | 卡片与输入框描边 / 输入框底 |
| `footer` | 底 `#12263F` · 分隔线 `#1F3550` · 栏标题 `#E2E8F0` · 辅助字 `#8FA0B3` · 版权 `#6B7A8C` | 深色页脚（Logo mark 用浅钢蓝） |
| `danger / warning` | `#EF4444` / `#F59E0B` | 已拒绝 / 待审核等状态语义 |
| 圆角 | 卡片 `12px`、按钮/输入 `8px` | — |
| 阴影 | `shadow-sm`（卡片）、`shadow-md`（hover/浮层） | 柔和不长投影 |
| 字体 | `system-ui, -apple-system, "PingFang SC", "Microsoft YaHei", sans-serif` | 价格数字用 `tabular-nums`（设计稿用 Inter） |

**组件清单**（src/components，全部 Tailwind 自研轻量组件）：`Button`（primary/secondary/ghost/danger × sm/md/lg + loading）、`Card`、`Tag`、`Input/Select/DatePicker/Textarea`、`Modal`、`Toast`（全局单例）、`Pagination`、`Tabs`、`Steps`、`Timeline`、`Badge`（订单/预约状态）、`Skeleton`（卡片/详情骨架屏）、`EmptyState`、`HouseCard`、`CommunityCard`、`StatusBadge`（状态机统一映射，见附录 A）。

**状态色映射**（全站统一，常量文件维护）：

| 状态 | 色 | 状态 | 色 |
| --- | --- | --- | --- |
| 待审核 / 待处理 | warning 橙 | 待支付 | blue（自定义 `#3B82F6`） |
| 已支付 / 已确认 | 品牌藏青 `#1D3557` | 已完成 | 钢蓝 `#3E6C9E` |
| 已拒绝 | danger 红 | 已取消 / 已失效 | 灰 |

**响应式断点**：`<640px` 移动（1 列、汉堡导航、详情页操作改吸底条、聊天页单栏切换）；`640–1024px` 平板（2 列）；`≥1024px` 桌面（3 列、双栏聊天）。图片统一 `aspect-[4/3]` + `loading="lazy"` + 渐变占位。

**微交互**：卡片 hover 上浮（`-translate-y-0.5` + shadow-md）、按钮 active 缩放、骨架屏渐显、Toast 顶部滑入；全部 CSS transition 实现，不引动画库。

### 5.4 认证与访客态

- **token 存储**：`localStorage['portal-token']`——与 house-web 的 `house-token` **刻意隔离**，两前端互不干扰；
- **axios 封装**：请求拦截加 `Authorization: Bearer`；响应拦截解包 `Result`（`success=false` → Toast msg）；`401` → 清 token → `navigate('/login?redirect=' + 当前路径)`；`403` → Toast「无权限」；
- **AuthContext**：`user/loaded/hasPerm?`——门户不需要权限矩阵（会员动作后端已控），只需登录态 + 用户信息（/getInfo）；
- **useLoginGate hook**：包裹需登录动作（收藏/预约/下单/支付/聊天）——未登录 → 存 redirect → 跳登录；登录后自动回跳原页并自动续做原动作（收藏类可直接续做，下单类回跳到 confirm 页）；
- **访客体验边界**：浏览/搜索/详情/计算器/小区全部匿名可用；所有写操作与个人中心需登录；
- **注意**：后端为单会话设计（Redis key 按 username），同一账号门户与管理后台双开会顶替先登录者——门户演示固定用 `member1`，管理后台用 `admin/agent1`（见 §7 风险 1）。

### 5.5 工程约定与目录结构

```
house-portal/
├── index.html
├── package.json            # react react-dom react-router-dom axios dayjs
│                           # dev: vite @vitejs/plugin-react tailwindcss postcss autoprefixer
├── vite.config.js          # port 3001 · host true
│                           # proxy: '/api' → 8080（rewrite 去前缀，对齐 house-web）
│                           #        '/profile' → 8080（★ 图片直连后端，house-web 未配、门户必须配）
│                           # manualChunks: react-vendor / utils-vendor
├── tailwind.config.js      # §5.3 设计令牌
├── postcss.config.js
└── src/
    ├── main.jsx / App.jsx          # 路由表 + 全局 Provider（Auth/Toast）
    ├── api/
    │   ├── request.js              # axios 实例 + 拦截器（§5.4）
    │   ├── portal.js               # /portal/** 开放接口
    │   ├── house.js / community.js
    │   ├── order.js                # 下单/支付/取消/我的订单/预约
    │   ├── favorite.js             # 收藏四接口
    │   ├── chat.js / notice.js     # 聊天 + 通知
    │   └── user.js                 # 登录/注册/登出/getInfo/profile/改密
    ├── context/AuthContext.jsx
    ├── hooks/useLoginGate.js
    ├── layouts/
    │   ├── PortalLayout.jsx        # Header + Footer + 通知角轮询（可选）
    │   └── UserLayout.jsx          # 个人中心侧边导航
    ├── components/                 # §5.3 组件清单
    ├── pages/
    │   ├── home/ houses/ houseDetail/ communities/ communityDetail/
    │   ├── login/ register/ orderConfirm/ pay/
    │   ├── user/{orders,appointments,favorites,notices,profile}/
    │   ├── mortgage/ chat/ NotFound.jsx
    ├── utils/
    │   ├── format.js               # 价格（元↔万）、日期（dayjs）、脱敏展示
    │   └── constants.js            # 状态枚举映射、排序项、筛选快捷档
    └── styles/（全局 CSS：Tailwind 指令 + 少量基础样式）
```

**命名与风格对齐仓库现状**：组件目录小写复数、api 模块按业务域拆分、常量集中管理；代码注释风格对齐后端（中文 javadoc 式说明"为什么"）。

---

## 6. 阶段计划与验收标准

```
阶段0 后端开放接口 ──► 阶段1 门户骨架 ──► 阶段2 浏览主流程 ──► 阶段3 交易闭环 ──► 阶段4 增强
（/portal + 收藏）    （Vite+布局+认证）   （首页/搜索/详情）    （订单/支付/个人中心）  （计算器/聊天/打磨）
```

| 阶段 | 内容 | 验收标准 |
| --- | --- | --- |
| **0 · 后端** | PortalHouse/Community/(Stat)Controller + VO 脱敏 + permitAll 一行 + house_favorite 表与四接口 + Swagger 标注 | 匿名请求可查到已上架房源；未上架/已售/已租不返回；mobile 全网点位仅脱敏；收藏增删查幂等且唯一键生效；`mvn package` 通过 |
| **1 · 骨架** | Vite 初始化、Tailwind 令牌、路由表、PortalLayout/UserLayout、AuthContext、request 封装、登录/注册页 | 注册新会员 → 登录 → 进入个人中心 → 退出，全链路通；401 自动跳登录带 redirect |
| **2 · 浏览** | 首页、房源搜索（URL 同步筛选）、小区列表/详情、房源详情（画廊/信息/吸底操作栏）、收藏心形、访客登录引导 | **完全不登录**可完成 首页→搜索→筛选→详情→小区 全流程；收藏登录后可切换并持久；三档断点布局正确 |
| **3 · 交易** | 确认订单、模拟支付页、个人中心五模块（订单/预约/收藏/通知/资料） | member1 门户下单 → agent1 后台审核通过 → member1 支付 → agent1 完成，全链路状态徽章与时间线正确；取消分支（待审核/待支付取消）可用；预约→经纪人确认→会员可取消 |
| **4 · 增强** | 房贷计算器迁移、在线咨询聊天（会话/消息/已读/房源卡片/WS 重连）、通知中心联动、整体视觉打磨与空态/骨架屏补齐 | 房源详情「在线咨询」直达聊天并收发消息；断线重连不丢消息；计算器两种还款法 + 分期表与 house-web 结果一致 |

每阶段结束跑一次 `npm run build` + 后端 `mvn clean package -DskipTests`，保证随时可演示。

---

## 7. 风险与实施注意事项

| # | 风险/注意点 | 应对 |
| --- | --- | --- |
| 1 | **单会话顶替**：Redis 令牌 key 按 username，同账号双端互踢 | 演示脚本固定账号分工（门户 member1、后台 admin/agent1/owner1）；如确需双开，按 README 提示把缓存 key 改为 token 维度（本期不做） |
| 2 | **已售/已租/未上架泄漏** | /portal 接口服务端强制 `status=1`+`type=0`（§4.2），并有阶段 0 验收项专门覆盖 |
| 3 | **keyword 联查小区名**：现有 Query 无 keyword 字段 | PortalHouseController 内组装：address LIKE OR community 名 LIKE（联查走 listing 既有只读 SQL 模式扩展），不改存量 Query DTO |
| 4 | **图片路径**：house-web vite 只代理 /api，imageUrl 若为 `/profile/...` 相对路径，dev 下 3000 端口可能显示不出 | 实施第一步先确认 imageUrl 存储形态；门户 vite 同时代理 `/api` 与 `/profile`，一劳永逸 |
| 5 | **公开接口携带过期 token**：JwtAuthenticationFilter 对无效 token 的行为（放行 or 401）影响访客体验 | 实施时验证：若 401，则门户在公开页检测到无效 token 时静默清除本地 token 再请求；公开 VO 设计不依赖登录态（contact 接口除外），从设计上规避 |
| 6 | **收藏物理删除 vs 全表逻辑删除惯例** | 有意例外，理由见 §4.3（行为关系表 + 唯一键冲突）；评审时说明，或改为 del_flag + "存在未删记录即已收藏"的应用层方案（实现更繁） |
| 7 | **聊天发起需要 target(sellerUserId)**：公开 VO 不含 sellerId | contact 接口（登录后）顺带返回 sellerUserId；详情页「在线咨询」按钮先走登录门再取 target；若产品要求访客也能发起（不可能，聊天必须登录），此路不通即引导登录——语义自洽 |
| 8 | **验证码**：/captchaImage 存在，/login 是否强制验证码待确认 | 实施时对照 house-web login 页契约；门户登录页同契约接入 |
| 9 | **金额篡改**：下单 DTO 接收 userMoney | UI 只读展示默认金额，不开放编辑；服务端本有默认覆盖 + 订单快照机制兜底 |
| 10 | **生产 CORS**：开发全放开 | 上线前收紧为门户/后台域名白名单（README FAQ 已有指引） |
| 11 | **预约状态枚举** | 0待处理 1已确认 2已完成 3已取消（Appointment 实体注释），前端 constants.js 统一映射，勿硬编码散落 |

---

## 8. 演示脚本（答辩用，5 分钟动线）

1. **匿名浏览**（不登录）：打开门户 → 首页数据条 → 切"二手房"Tab → 筛选"万科城市花园 + 80-120万 + 精装" → 进详情页看轮播/属性/小区卡片 → 点"立即下单"触发登录引导；
2. **注册登录**：现场注册新会员（或 member1）→ 自动回跳详情页；
3. **收藏 + 预约**：点心形收藏 → 预约看房（选明天 10:00）→ 个人中心可见；
4. **交易闭环**：详情页下单（租期/联系人预填）→ 提交"待审核"→ **切管理后台 agent1** 审核通过 → 切回门户 member1 支付（选支付宝渠道 mock）→ 后台 agent1 点完成 → 门户订单变"已完成"，状态时间线回看全程；
5. **在线咨询**：门户发起与 agent1 的会话发消息 → 后台聊天监管页可见该会话（管理员视角）；
6. **移动端**：手机/开发者工具响应式走一遍首页→搜索→详情；
7. **收尾**：房贷计算器 30 秒出分期表。

> 演示账号纪律：门户只用 member1（或新注册），后台只用 admin/agent1——避免 §7 风险 1 的互踢。

---

## 附录 A：状态枚举与展示映射（前端 constants.js 依据）

| 实体 | 字段 | 枚举 | 门户展示 |
| --- | --- | --- | --- |
| 订单（租/售） | status | 0待审核 1审核通过待支付 2审核拒绝 3已支付 4已完成 5已取消 | 橙 / 蓝 / 红 / 绿 / 深绿 / 灰；可操作：0,1→取消；1→支付 |
| 房源 | status | 0待审核 1已上架 2审核拒绝 3已下架 | C 端只会出现 1（服务端强制） |
| 房源 | type | 租：0出租中 1已租；售：0待售 1已售 | C 端只会出现 0（服务端强制）；收藏列表中失效标记 |
| 预约 | status | 0待处理 1已确认 2已完成 3已取消 | 橙 / 绿 / 深绿 / 灰；0→可取消 |
| 支付流水 | channel | ALIPAY / WECHAT（预留） | 支付页渠道卡 |

## 附录 B：会员（role_id=3）权限矩阵——门户可动作用于核验

房源 `listing:lease/sell:list,query` ✓ · 订单 `order:lease/sell:list,query,add,pay` ✓ · 取消订单（仅登录）✓ · 预约 `order:appointment:list,query,add` ✓ + 取消（仅登录）✓ · 个人中心三接口（仅登录）✓ · 聊天 `chat:conversation:add,list` ✓ · 通知（仅登录）✓ · 计算器 `tool:mortgage:view,calc` ✓ · 收藏（新接口，仅登录，无需授权 SQL）✓

—— 会员权限已全覆盖，**门户不需要新增任何 sys_menu / sys_role_menu 数据**。