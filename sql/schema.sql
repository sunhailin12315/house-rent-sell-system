-- ===================================================================
--  二手房租售管理系统 · 完整建表脚本（重做版）
--  数据库：MySQL 8.0 / utf8mb4
--  说明：
--   1) 依据论文 4.3.2 的 6 张表，并补齐 6.3 节缺失的表（小区/楼栋/菜单/
--      权限关联/用户角色关联/操作日志/预约看房/支付流水）。
--   2) 修正论文遗留问题：售房订单表补齐 house_id/user_id/status 等主链路字段；
--      用户表补齐 username/password/nickname；订单保存房产快照字段。
--   3) 所有业务表含审计字段 create_by/create_time/update_by/update_time/del_flag，
--      与 house-common 的 BaseEntity 对应；del_flag 逻辑删除（0 正常 1 删除）。
--   4) 主键统一 BIGINT UNSIGNED AUTO_INCREMENT（避免论文 varchar(255) 与
--      雪花 ID 的 JS 精度问题）。用户名/手机号/邮箱唯一性由应用层在
--      del_flag=0 范围内校验，以兼容"逻辑删除后可重新注册"（论文 9.2 改进点）。
-- ===================================================================

CREATE DATABASE IF NOT EXISTS `house_rebuild`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;

USE `house_rebuild`;

-- 删除旧表（按依赖倒序，便于重复执行）
DROP TABLE IF EXISTS `sys_notice`;
DROP TABLE IF EXISTS `chat_message`;
DROP TABLE IF EXISTS `chat_conversation_user`;
DROP TABLE IF EXISTS `chat_conversation`;
DROP TABLE IF EXISTS `appointment`;
DROP TABLE IF EXISTS `pay_record`;
DROP TABLE IF EXISTS `house_sell_order`;
DROP TABLE IF EXISTS `house_lease_order`;
DROP TABLE IF EXISTS `house_image`;
DROP TABLE IF EXISTS `house_sell`;
DROP TABLE IF EXISTS `house_lease`;
DROP TABLE IF EXISTS `building`;
DROP TABLE IF EXISTS `community`;
DROP TABLE IF EXISTS `sys_oper_log`;
DROP TABLE IF EXISTS `sys_role_menu`;
DROP TABLE IF EXISTS `sys_user_role`;
DROP TABLE IF EXISTS `sys_menu`;
DROP TABLE IF EXISTS `sys_role`;
DROP TABLE IF EXISTS `sys_user`;

-- ===================================================================
--  一、系统模块（RBAC + 日志）
-- ===================================================================

-- 用户表（补齐论文缺失的 username/password/nickname，剔除脚手架无关字段）
CREATE TABLE `sys_user` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `username`    VARCHAR(50)  NOT NULL                COMMENT '用户名（登录账号）',
    `password`    VARCHAR(100) NOT NULL                COMMENT '密码（BCrypt 密文）',
    `nickname`    VARCHAR(50)  DEFAULT ''              COMMENT '昵称',
    `avatar`      VARCHAR(255) DEFAULT ''              COMMENT '头像URL',
    `mobile`      VARCHAR(20)  DEFAULT ''              COMMENT '手机号',
    `email`       VARCHAR(100) DEFAULT ''              COMMENT '邮箱',
    `gender`      TINYINT      DEFAULT 0               COMMENT '性别：0未知 1男 2女',
    `user_type`   VARCHAR(20)  DEFAULT 'MEMBER'        COMMENT '用户类型：ADMIN/AGENT/MEMBER',
    `status`      TINYINT      DEFAULT 0               COMMENT '状态：0正常 1停用',
    `remark`      VARCHAR(500) DEFAULT NULL            COMMENT '备注',
    `create_by`   VARCHAR(50)  DEFAULT NULL            COMMENT '创建人',
    `create_time` DATETIME     DEFAULT NULL            COMMENT '创建时间',
    `update_by`   VARCHAR(50)  DEFAULT NULL            COMMENT '更新人',
    `update_time` DATETIME     DEFAULT NULL            COMMENT '更新时间',
    `del_flag`    TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除：0正常 1删除',
    PRIMARY KEY (`id`),
    KEY `idx_username` (`username`),
    KEY `idx_mobile` (`mobile`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

-- 角色表
CREATE TABLE `sys_role` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '角色ID',
    `name`        VARCHAR(50)  NOT NULL                COMMENT '角色名称',
    `role_key`    VARCHAR(50)  NOT NULL                COMMENT '角色标识：ADMIN/AGENT/MEMBER',
    `role_sort`   INT          DEFAULT 0               COMMENT '显示顺序',
    `data_scope`  CHAR(1)      DEFAULT '1'             COMMENT '数据范围：1全部 2自定 3本人（预留）',
    `status`      TINYINT      DEFAULT 0               COMMENT '状态：0正常 1停用',
    `description` VARCHAR(500) DEFAULT NULL            COMMENT '角色描述',
    `create_by`   VARCHAR(50)  DEFAULT NULL,
    `create_time` DATETIME     DEFAULT NULL,
    `update_by`   VARCHAR(50)  DEFAULT NULL,
    `update_time` DATETIME     DEFAULT NULL,
    `del_flag`    TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_role_key` (`role_key`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色表';

-- 菜单/权限表（统一菜单与权限，树形；对应论文"权限绑定菜单"）
CREATE TABLE `sys_menu` (
    `id`          BIGINT UNSIGNED NOT NULL                COMMENT '菜单ID',
    `menu_name`   VARCHAR(50)  NOT NULL                COMMENT '菜单名称',
    `parent_id`   BIGINT UNSIGNED NOT NULL DEFAULT 0   COMMENT '父菜单ID，0为根',
    `order_num`   INT          DEFAULT 0               COMMENT '显示顺序',
    `path`        VARCHAR(200) DEFAULT ''              COMMENT '路由地址',
    `component`   VARCHAR(255) DEFAULT NULL            COMMENT '组件路径（前端映射键）',
    `menu_type`   CHAR(1)      NOT NULL                COMMENT '类型：M目录 C菜单 F按钮',
    `visible`     CHAR(1)      DEFAULT '0'             COMMENT '显示状态：0显示 1隐藏',
    `status`      CHAR(1)      DEFAULT '0'             COMMENT '菜单状态：0正常 1停用',
    `perms`       VARCHAR(100) DEFAULT NULL            COMMENT '权限标识，如 system:user:list',
    `icon`        VARCHAR(100) DEFAULT ''              COMMENT '菜单图标',
    `remark`      VARCHAR(500) DEFAULT NULL            COMMENT '备注',
    `create_by`   VARCHAR(50)  DEFAULT NULL,
    `create_time` DATETIME     DEFAULT NULL,
    `update_by`   VARCHAR(50)  DEFAULT NULL,
    `update_time` DATETIME     DEFAULT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_parent_id` (`parent_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '菜单权限表';

-- 用户-角色关联表
CREATE TABLE `sys_user_role` (
    `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    `role_id` BIGINT UNSIGNED NOT NULL COMMENT '角色ID',
    PRIMARY KEY (`user_id`, `role_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户角色关联';

-- 角色-菜单关联表
CREATE TABLE `sys_role_menu` (
    `role_id` BIGINT UNSIGNED NOT NULL COMMENT '角色ID',
    `menu_id` BIGINT UNSIGNED NOT NULL COMMENT '菜单ID',
    PRIMARY KEY (`role_id`, `menu_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色菜单关联';

-- 操作日志表（对应论文 @SystemLog 注解落库）
CREATE TABLE `sys_oper_log` (
    `oper_id`     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '日志ID',
    `title`       VARCHAR(50)  DEFAULT ''              COMMENT '模块标题',
    `business_type` VARCHAR(20) DEFAULT ''             COMMENT '业务类型',
    `do_type`     VARCHAR(50)  DEFAULT ''              COMMENT '动作编码，如 USER-05（对应论文 doType）',
    `method`      VARCHAR(200) DEFAULT ''              COMMENT '方法名称',
    `request_method` VARCHAR(10) DEFAULT ''            COMMENT '请求方式',
    `oper_name`   VARCHAR(50)  DEFAULT ''              COMMENT '操作人员',
    `oper_url`    VARCHAR(255) DEFAULT ''              COMMENT '请求URL',
    `oper_ip`     VARCHAR(128) DEFAULT ''              COMMENT '主机地址',
    `oper_param`  VARCHAR(2000) DEFAULT ''             COMMENT '请求参数',
    `json_result` VARCHAR(2000) DEFAULT ''             COMMENT '返回结果',
    `status`      TINYINT      DEFAULT 0               COMMENT '状态：0正常 1异常',
    `error_msg`   VARCHAR(2000) DEFAULT ''             COMMENT '错误消息',
    `cost_time`   BIGINT       DEFAULT 0               COMMENT '消耗时间（毫秒）',
    `oper_time`   DATETIME     DEFAULT NULL            COMMENT '操作时间',
    PRIMARY KEY (`oper_id`),
    KEY `idx_oper_time` (`oper_time`),
    KEY `idx_oper_name` (`oper_name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '操作日志';

-- ===================================================================
--  二、小区模块
-- ===================================================================

-- 小区表（论文 5.2 小区管理所需，正文缺失，此处补齐）
CREATE TABLE `community` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '小区ID',
    `name`        VARCHAR(100) NOT NULL                COMMENT '小区名称',
    `address`     VARCHAR(255) DEFAULT ''              COMMENT '小区地址',
    `region`      VARCHAR(100) DEFAULT ''              COMMENT '所属区域/行政区',
    `longitude`   DECIMAL(10,6) DEFAULT NULL           COMMENT '经度',
    `latitude`    DECIMAL(10,6) DEFAULT NULL           COMMENT '纬度',
    `total_buildings` INT       DEFAULT 0              COMMENT '楼栋总数',
    `total_households` INT      DEFAULT 0              COMMENT '总户数',
    `property_company` VARCHAR(100) DEFAULT ''         COMMENT '物业公司',
    `pm_contact`  VARCHAR(50)  DEFAULT ''              COMMENT '物业联系方式',
    `facility`    VARCHAR(500) DEFAULT ''              COMMENT '配套设施',
    `build_year`  INT          DEFAULT NULL            COMMENT '建成年份',
    `description` VARCHAR(1000) DEFAULT ''             COMMENT '小区简介',
    `create_by`   VARCHAR(50)  DEFAULT NULL,
    `create_time` DATETIME     DEFAULT NULL,
    `update_by`   VARCHAR(50)  DEFAULT NULL,
    `update_time` DATETIME     DEFAULT NULL,
    `del_flag`    TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_name` (`name`),
    KEY `idx_region` (`region`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '小区表';

-- 楼栋表（论文 5.2 提及楼栋信息修改，正文缺失，此处补齐）
CREATE TABLE `building` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '楼栋ID',
    `community_id` BIGINT UNSIGNED NOT NULL             COMMENT '所属小区ID',
    `building_no` VARCHAR(50)  NOT NULL                 COMMENT '楼栋号',
    `unit_count`  INT          DEFAULT 1                COMMENT '单元数',
    `floor_count` INT          DEFAULT 0                COMMENT '楼层数',
    `total_households` INT     DEFAULT 0                COMMENT '总户数',
    `description` VARCHAR(500) DEFAULT ''               COMMENT '备注',
    `create_by`   VARCHAR(50)  DEFAULT NULL,
    `create_time` DATETIME     DEFAULT NULL,
    `update_by`   VARCHAR(50)  DEFAULT NULL,
    `update_time` DATETIME     DEFAULT NULL,
    `del_flag`    TINYINT      NOT NULL DEFAULT 0       COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_community_id` (`community_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '楼栋表';

-- ===================================================================
--  三、房源模块
-- ===================================================================

-- 租房房产表（基于论文表4-1，补充 community_id/户型/楼层等）
CREATE TABLE `house_lease` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '租房ID',
    `community_id` BIGINT UNSIGNED DEFAULT NULL          COMMENT '所属小区ID',
    `address`     VARCHAR(255) DEFAULT ''              COMMENT '房产地址',
    `house_money` DECIMAL(19,2) DEFAULT NULL           COMMENT '租金（元/月）',
    `init_money`  DECIMAL(19,2) DEFAULT NULL           COMMENT '押金/意向金',
    `house_size`  DECIMAL(19,2) DEFAULT NULL           COMMENT '面积（㎡）',
    `house_type`  VARCHAR(50)  DEFAULT ''              COMMENT '房产类型：公寓/别墅/住宅/平房等',
    `layout`      VARCHAR(50)  DEFAULT ''              COMMENT '户型，如 3室2厅',
    `floor`       INT          DEFAULT NULL            COMMENT '所在楼层',
    `total_floor` INT          DEFAULT NULL            COMMENT '总楼层',
    `orientation` VARCHAR(20)  DEFAULT ''              COMMENT '朝向',
    `decoration`  VARCHAR(20)  DEFAULT ''              COMMENT '装修：毛坯/简装/精装/豪装',
    `house_owner` VARCHAR(50)  DEFAULT ''              COMMENT '房东姓名',
    `seller_id`   BIGINT UNSIGNED DEFAULT NULL         COMMENT '房东/经纪人用户ID',
    `mobile`      VARCHAR(20)  DEFAULT ''              COMMENT '联系电话',
    `image_url`   VARCHAR(255) DEFAULT ''              COMMENT '主图URL（多图见 house_image）',
    `description` VARCHAR(1000) DEFAULT ''             COMMENT '房源描述',
    `remark`      VARCHAR(500) DEFAULT ''              COMMENT '备注',
    `status`      TINYINT      NOT NULL DEFAULT 0      COMMENT '审核状态：0待审核 1已上架 2审核拒绝 3已下架',
    `type`        TINYINT      DEFAULT 0               COMMENT '出租状态：0出租中 1已租',
    `create_by`   VARCHAR(50)  DEFAULT NULL,
    `create_time` DATETIME     DEFAULT NULL,
    `update_by`   VARCHAR(50)  DEFAULT NULL,
    `update_time` DATETIME     DEFAULT NULL,
    `del_flag`    TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_community_id` (`community_id`),
    KEY `idx_seller_id` (`seller_id`),
    KEY `idx_status_type` (`status`, `type`),
    KEY `idx_house_money` (`house_money`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '租房房产表';

-- 售房房产表（基于论文表4-2，补充字段）
CREATE TABLE `house_sell` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '售房ID',
    `community_id` BIGINT UNSIGNED DEFAULT NULL          COMMENT '所属小区ID',
    `address`     VARCHAR(255) DEFAULT ''              COMMENT '房产地址',
    `house_money` DECIMAL(19,2) DEFAULT NULL           COMMENT '售价（元）',
    `house_size`  DECIMAL(19,2) DEFAULT NULL           COMMENT '面积（㎡）',
    `house_type`  VARCHAR(50)  DEFAULT ''              COMMENT '房产类型',
    `layout`      VARCHAR(50)  DEFAULT ''              COMMENT '户型',
    `floor`       INT          DEFAULT NULL            COMMENT '所在楼层',
    `total_floor` INT          DEFAULT NULL            COMMENT '总楼层',
    `orientation` VARCHAR(20)  DEFAULT ''              COMMENT '朝向',
    `decoration`  VARCHAR(20)  DEFAULT ''              COMMENT '装修',
    `house_owner` VARCHAR(50)  DEFAULT ''              COMMENT '房东姓名',
    `seller_id`   BIGINT UNSIGNED DEFAULT NULL         COMMENT '卖家/经纪人用户ID',
    `mobile`      VARCHAR(20)  DEFAULT ''              COMMENT '联系电话',
    `image_url`   VARCHAR(255) DEFAULT ''              COMMENT '主图URL',
    `description` VARCHAR(1000) DEFAULT ''             COMMENT '房源描述',
    `remark`      VARCHAR(500) DEFAULT ''              COMMENT '备注',
    `status`      TINYINT      NOT NULL DEFAULT 0      COMMENT '审核状态：0待审核 1已上架 2审核拒绝 3已下架',
    `type`        TINYINT      NOT NULL DEFAULT 0      COMMENT '出售状态：0待售 1已售',
    `create_by`   VARCHAR(50)  DEFAULT NULL,
    `create_time` DATETIME     DEFAULT NULL,
    `update_by`   VARCHAR(50)  DEFAULT NULL,
    `update_time` DATETIME     DEFAULT NULL,
    `del_flag`    TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_community_id` (`community_id`),
    KEY `idx_seller_id` (`seller_id`),
    KEY `idx_status_type` (`status`, `type`),
    KEY `idx_house_money` (`house_money`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '售房房产表';

-- 房源图片表（改进论文 image_url/2/3 三列硬编码为图片表，支持多图）
CREATE TABLE `house_image` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '图片ID',
    `house_id`    BIGINT UNSIGNED NOT NULL              COMMENT '房源ID',
    `house_kind`  VARCHAR(10)  NOT NULL DEFAULT 'lease' COMMENT '房源类别：lease/sell',
    `url`         VARCHAR(255) NOT NULL                 COMMENT '图片URL',
    `sort`        INT          DEFAULT 0                COMMENT '排序',
    `create_by`   VARCHAR(50)  DEFAULT NULL,
    `create_time` DATETIME     DEFAULT NULL,
    `update_by`   VARCHAR(50)  DEFAULT NULL,
    `update_time` DATETIME     DEFAULT NULL,
    `del_flag`    TINYINT      NOT NULL DEFAULT 0       COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_house_id` (`house_id`, `house_kind`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '房源图片表';

-- ===================================================================
--  四、订单模块
-- ===================================================================

-- 租房订单表（基于论文表4-3，补充 order_no/租期/状态机/支付状态）
CREATE TABLE `house_lease_order` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '订单ID',
    `order_no`    VARCHAR(32)  NOT NULL                COMMENT '订单编号',
    `house_id`    BIGINT UNSIGNED NOT NULL             COMMENT '关联租房ID',
    `community_id` BIGINT UNSIGNED DEFAULT NULL        COMMENT '小区ID（快照）',
    `address`     VARCHAR(255) DEFAULT ''              COMMENT '房产地址（下单快照）',
    `house_money` DECIMAL(19,2) DEFAULT NULL           COMMENT '租金（下单快照）',
    `house_size`  DECIMAL(19,2) DEFAULT NULL           COMMENT '面积（快照）',
    `house_type`  VARCHAR(50)  DEFAULT ''              COMMENT '房产类型（快照）',
    `layout`      VARCHAR(50)  DEFAULT ''              COMMENT '户型（快照）',
    `seller_id`   BIGINT UNSIGNED DEFAULT NULL         COMMENT '房东/经纪人ID',
    `user_id`     BIGINT UNSIGNED NOT NULL             COMMENT '下单会员ID',
    `user_name`   VARCHAR(50)  DEFAULT ''              COMMENT '租客姓名',
    `user_mobile` VARCHAR(20)  DEFAULT ''              COMMENT '租客电话',
    `user_money`  DECIMAL(19,2) DEFAULT NULL           COMMENT '用户实际支付金额',
    `lease_start` DATE         DEFAULT NULL            COMMENT '租期开始',
    `lease_end`   DATE         DEFAULT NULL            COMMENT '租期结束',
    `user_remark` VARCHAR(500) DEFAULT ''              COMMENT '租客备注/要求',
    `status`      TINYINT      NOT NULL DEFAULT 0      COMMENT '订单状态：0待审核 1审核通过待支付 2审核拒绝 3已支付 4已完成 5已取消',
    `pay_status`  TINYINT      NOT NULL DEFAULT 0      COMMENT '支付状态：0未支付 1已支付',
    `audit_remark` VARCHAR(500) DEFAULT ''             COMMENT '审核意见',
    `auditor_id`  BIGINT UNSIGNED DEFAULT NULL         COMMENT '审核人ID',
    `pay_time`    DATETIME     DEFAULT NULL            COMMENT '支付时间',
    `create_by`   VARCHAR(50)  DEFAULT NULL,
    `create_time` DATETIME     DEFAULT NULL,
    `update_by`   VARCHAR(50)  DEFAULT NULL,
    `update_time` DATETIME     DEFAULT NULL,
    `del_flag`    TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_house_id` (`house_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_status` (`status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '租房订单表';

-- 售房订单表（修正论文表4-4：补齐 house_id/user_id/status/user_money 等主链路字段）
CREATE TABLE `house_sell_order` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '订单ID',
    `order_no`    VARCHAR(32)  NOT NULL                COMMENT '订单编号',
    `house_id`    BIGINT UNSIGNED NOT NULL             COMMENT '关联售房ID',
    `community_id` BIGINT UNSIGNED DEFAULT NULL        COMMENT '小区ID（快照）',
    `address`     VARCHAR(255) DEFAULT ''              COMMENT '房产地址（快照）',
    `house_money` DECIMAL(19,2) DEFAULT NULL           COMMENT '售价（快照）',
    `house_size`  DECIMAL(19,2) DEFAULT NULL           COMMENT '面积（快照）',
    `house_type`  VARCHAR(50)  DEFAULT ''              COMMENT '房产类型（快照）',
    `house_owner` VARCHAR(50)  DEFAULT ''              COMMENT '房东姓名（快照）',
    `seller_id`   BIGINT UNSIGNED DEFAULT NULL         COMMENT '卖家/经纪人ID',
    `user_id`     BIGINT UNSIGNED NOT NULL             COMMENT '下单买家ID',
    `user_name`   VARCHAR(50)  DEFAULT ''              COMMENT '买家姓名',
    `user_mobile` VARCHAR(20)  DEFAULT ''              COMMENT '买家电话',
    `user_money`  DECIMAL(19,2) DEFAULT NULL           COMMENT '用户实际支付金额（定金/首付）',
    `user_remark` VARCHAR(500) DEFAULT ''              COMMENT '买家备注/要求',
    `status`      TINYINT      NOT NULL DEFAULT 0      COMMENT '订单状态：0待审核 1审核通过待支付 2审核拒绝 3已支付 4已完成 5已取消',
    `pay_status`  TINYINT      NOT NULL DEFAULT 0      COMMENT '支付状态：0未支付 1已支付',
    `audit_remark` VARCHAR(500) DEFAULT ''             COMMENT '审核意见',
    `auditor_id`  BIGINT UNSIGNED DEFAULT NULL         COMMENT '审核人ID',
    `pay_time`    DATETIME     DEFAULT NULL            COMMENT '支付时间',
    `create_by`   VARCHAR(50)  DEFAULT NULL,
    `create_time` DATETIME     DEFAULT NULL,
    `update_by`   VARCHAR(50)  DEFAULT NULL,
    `update_time` DATETIME     DEFAULT NULL,
    `del_flag`    TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_house_id` (`house_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_status` (`status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '售房订单表';

-- 支付流水表（论文支付环节落库，支持幂等/对账）
CREATE TABLE `pay_record` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '流水ID',
    `order_no`    VARCHAR(32)  NOT NULL                COMMENT '订单编号',
    `order_kind`  VARCHAR(10)  NOT NULL                COMMENT '订单类别：lease/sell',
    `amount`      DECIMAL(19,2) NOT NULL               COMMENT '支付金额',
    `channel`     VARCHAR(20)  DEFAULT 'MOCK'          COMMENT '支付渠道：MOCK/ALIPAY/WECHAT',
    `trade_no`    VARCHAR(64)  DEFAULT ''              COMMENT '第三方交易号',
    `status`      TINYINT      NOT NULL DEFAULT 0      COMMENT '支付状态：0处理中 1成功 2失败',
    `pay_time`    DATETIME     DEFAULT NULL            COMMENT '支付完成时间',
    `create_by`   VARCHAR(50)  DEFAULT NULL,
    `create_time` DATETIME     DEFAULT NULL,
    `update_by`   VARCHAR(50)  DEFAULT NULL,
    `update_time` DATETIME     DEFAULT NULL,
    `del_flag`    TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_order_no` (`order_no`),
    KEY `idx_trade_no` (`trade_no`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '支付流水表';

-- 预约看房表（论文摘要/展望承诺但正文未实现，作为差异化功能补齐）
CREATE TABLE `appointment` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '预约ID',
    `house_id`    BIGINT UNSIGNED NOT NULL             COMMENT '房源ID',
    `house_kind`  VARCHAR(10)  NOT NULL DEFAULT 'lease' COMMENT '房源类别：lease/sell',
    `user_id`     BIGINT UNSIGNED NOT NULL             COMMENT '预约会员ID',
    `agent_id`    BIGINT UNSIGNED DEFAULT NULL         COMMENT '跟进经纪人ID',
    `appoint_time` DATETIME    NOT NULL                COMMENT '预约看房时间',
    `status`      TINYINT      NOT NULL DEFAULT 0      COMMENT '状态：0待处理 1已确认 2已完成 3已取消',
    `contact_name` VARCHAR(50) DEFAULT ''              COMMENT '联系人',
    `contact_mobile` VARCHAR(20) DEFAULT ''            COMMENT '联系电话',
    `remark`      VARCHAR(500) DEFAULT ''              COMMENT '备注',
    `create_by`   VARCHAR(50)  DEFAULT NULL,
    `create_time` DATETIME     DEFAULT NULL,
    `update_by`   VARCHAR(50)  DEFAULT NULL,
    `update_time` DATETIME     DEFAULT NULL,
    `del_flag`    TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_house_id` (`house_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_agent_id` (`agent_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '预约看房表';

-- ===================================================================
--  五、在线聊天与消息通知模块
--  会话本体不设 del_flag（永不删除），"删除会话"体现在会话-用户状态表的
--  hidden_flag（per-user 隐藏）；消息撤回用 recall_flag 保留原行。
-- ===================================================================

-- 会话表：双方用户 ID 规范化排序，唯一键保证会员×卖家全局唯一
CREATE TABLE `chat_conversation` (
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '会话ID',
    `user_low_id`   BIGINT UNSIGNED NOT NULL                COMMENT '规范化较小用户ID',
    `user_high_id`  BIGINT UNSIGNED NOT NULL                COMMENT '规范化较大用户ID',
    `house_id`      BIGINT UNSIGNED DEFAULT NULL            COMMENT '发起关联房源ID（可空）',
    `house_kind`    VARCHAR(10)  DEFAULT NULL               COMMENT '发起关联房源类别：lease/sell（可空）',
    `last_message`  VARCHAR(500) DEFAULT ''                COMMENT '最后消息摘要',
    `last_msg_time` DATETIME     DEFAULT NULL               COMMENT '最后消息时间',
    `create_by`     VARCHAR(50)  DEFAULT NULL,
    `create_time`   DATETIME     DEFAULT NULL,
    `update_by`     VARCHAR(50)  DEFAULT NULL,
    `update_time`   DATETIME     DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_pair` (`user_low_id`, `user_high_id`),
    KEY `idx_last_msg_time` (`last_msg_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '聊天会话表';

-- 会话-用户状态表：已读水位 + 自己侧隐藏标记
CREATE TABLE `chat_conversation_user` (
    `id`                   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    `conversation_id`      BIGINT UNSIGNED NOT NULL                COMMENT '会话ID',
    `user_id`              BIGINT UNSIGNED NOT NULL                COMMENT '用户ID',
    `last_read_message_id` BIGINT UNSIGNED NOT NULL DEFAULT 0      COMMENT '已读消息水位（默认0）',
    `hidden_flag`          TINYINT      NOT NULL DEFAULT 0         COMMENT '自己侧隐藏：0正常 1隐藏',
    `create_by`            VARCHAR(50)  DEFAULT NULL,
    `create_time`          DATETIME     DEFAULT NULL,
    `update_by`            VARCHAR(50)  DEFAULT NULL,
    `update_time`          DATETIME     DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_conv_user` (`conversation_id`, `user_id`),
    KEY `idx_user` (`user_id`, `hidden_flag`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '会话-用户状态表';

-- 消息表：content 按 msg_type 存文本 / 图片URL / 房源快照JSON；撤回保留行
CREATE TABLE `chat_message` (
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '消息ID',
    `conversation_id` BIGINT UNSIGNED NOT NULL                COMMENT '会话ID',
    `sender_id`      BIGINT UNSIGNED NOT NULL                COMMENT '发送人ID',
    `msg_type`       VARCHAR(10)  NOT NULL                   COMMENT '消息类型：text/image/house',
    `content`        TEXT                                    COMMENT '文本内容/图片URL/房源卡片JSON快照',
    `recall_flag`    TINYINT      NOT NULL DEFAULT 0         COMMENT '撤回标记：0正常 1已撤回',
    `create_time`    DATETIME     DEFAULT NULL                COMMENT '发送时间',
    `create_by`      VARCHAR(50)  DEFAULT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_conv` (`conversation_id`, `id`),
    KEY `idx_sender` (`sender_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '聊天消息表';

-- 系统通知表：业务事件落库，离线不丢，登录后由通知中心补齐
CREATE TABLE `sys_notice` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '通知ID',
    `user_id`     BIGINT UNSIGNED NOT NULL                COMMENT '接收人ID',
    `title`       VARCHAR(100) NOT NULL                   COMMENT '通知标题',
    `content`     VARCHAR(500) NOT NULL DEFAULT ''        COMMENT '通知内容',
    `biz_type`    VARCHAR(30)  NOT NULL                   COMMENT '业务类型：order_audit/order_paid/appointment_new/appointment_processed',
    `biz_id`      BIGINT UNSIGNED DEFAULT NULL            COMMENT '业务主键（跳转用）',
    `read_flag`   TINYINT      NOT NULL DEFAULT 0         COMMENT '已读标记：0未读 1已读',
    `create_by`   VARCHAR(50)  DEFAULT NULL,
    `create_time` DATETIME     DEFAULT NULL,
    `update_by`   VARCHAR(50)  DEFAULT NULL,
    `update_time` DATETIME     DEFAULT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_user_read` (`user_id`, `read_flag`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '系统通知表';

-- C 端门户：房源收藏（用户行为关系表）
-- 有意不加 del_flag：物理删除语义，DB 唯一键兜底重复收藏（见 docs/portal-design.md §4.3）
CREATE TABLE `house_favorite` (
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '收藏ID',
    `user_id`     BIGINT UNSIGNED NOT NULL                COMMENT '收藏人用户ID',
    `house_kind`  VARCHAR(10)     NOT NULL                COMMENT '房源类别：lease/sell',
    `house_id`    BIGINT UNSIGNED NOT NULL                COMMENT '房源ID',
    `create_time` DATETIME        DEFAULT NULL            COMMENT '收藏时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_house` (`user_id`, `house_kind`, `house_id`),
    KEY `idx_house` (`house_kind`, `house_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '房源收藏表（用户行为关系）';

-- ===================================================================
--  建表完成。角色/菜单/示例数据见 data.sql；默认账号由 DataInitializer 注入。
-- ===================================================================