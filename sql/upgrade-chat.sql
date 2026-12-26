-- ===================================================================
--  存量库增量迁移：在线聊天与消息通知（对已初始化的 house_rebuild 执行）
--  全新安装走 schema.sql + data.sql，无需执行本脚本；可重复执行。
--  执行方式（Windows UTF-8）：mysql -u<user> -p --default-character-set=utf8mb4 < sql/upgrade-chat.sql
-- ===================================================================
USE `house_rebuild`;

CREATE TABLE IF NOT EXISTS `chat_conversation` (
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

CREATE TABLE IF NOT EXISTS `chat_conversation_user` (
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

CREATE TABLE IF NOT EXISTS `chat_message` (
    `id`              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '消息ID',
    `conversation_id` BIGINT UNSIGNED NOT NULL                COMMENT '会话ID',
    `sender_id`       BIGINT UNSIGNED NOT NULL                COMMENT '发送人ID',
    `msg_type`        VARCHAR(10)  NOT NULL                   COMMENT '消息类型：text/image/house',
    `content`         TEXT                                    COMMENT '文本内容/图片URL/房源卡片JSON快照',
    `recall_flag`     TINYINT      NOT NULL DEFAULT 0         COMMENT '撤回标记：0正常 1已撤回',
    `create_time`     DATETIME     DEFAULT NULL                COMMENT '发送时间',
    `create_by`       VARCHAR(50)  DEFAULT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_conv` (`conversation_id`, `id`),
    KEY `idx_sender` (`sender_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '聊天消息表';

CREATE TABLE IF NOT EXISTS `sys_notice` (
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

-- 新增菜单（幂等）
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`)
SELECT 450, '在线聊天', 0, 7, 'chat', 'chat/index', 'C', '0', '0', 'chat:conversation:list', 'chat', 'system', NOW()
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `id` = 450);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`)
SELECT 4501, '发起会话', 450, 1, '', NULL, 'F', '0', '0', 'chat:conversation:add', NULL, 'system', NOW()
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `id` = 4501);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`)
SELECT 460, '聊天监管', 0, 8, 'chat/monitor', 'chat/monitor/index', 'C', '0', '0', 'chat:monitor:list', 'monitor', 'system', NOW()
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE `id` = 460);

-- 管理员：拥有除「在线聊天」以外的全部菜单（含聊天监管）
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT 1, `id` FROM `sys_menu` WHERE `id` NOT IN (450, 4501)
  AND NOT EXISTS (SELECT 1 FROM `sys_role_menu` rm WHERE rm.role_id = 1 AND rm.menu_id = `sys_menu`.`id`);

-- 经纪人 / 会员 / 房主：在线聊天菜单与发起会话按钮
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT r.role_id, r.menu_id FROM (
    SELECT 2 AS role_id, 450 AS menu_id UNION ALL SELECT 2, 4501
    UNION ALL SELECT 3, 450 UNION ALL SELECT 3, 4501
    UNION ALL SELECT 4, 450 UNION ALL SELECT 4, 4501
) r
WHERE EXISTS (SELECT 1 FROM `sys_role` sr WHERE sr.id = r.role_id)
  AND EXISTS (SELECT 1 FROM `sys_menu` sm WHERE sm.id = r.menu_id)
  AND NOT EXISTS (SELECT 1 FROM `sys_role_menu` rm WHERE rm.role_id = r.role_id AND rm.menu_id = r.menu_id);

SELECT COUNT(*) AS chat_tables FROM information_schema.tables
 WHERE table_schema = DATABASE() AND table_name IN ('chat_conversation','chat_conversation_user','chat_message','sys_notice');
SELECT id, menu_name, path, perms FROM `sys_menu` WHERE id IN (450, 4501, 460) ORDER BY id;
