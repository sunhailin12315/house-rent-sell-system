-- ===================================================================
--  二手房租售管理系统 · 种子数据
--  角色 / 菜单权限树 / 角色-菜单授权 / 示例小区楼栋房源
--  说明：默认账号(admin/agent1/member1)由后端 DataInitializer 注入并 BCrypt 加密，
--        故本脚本不含用户密码。菜单使用显式 ID，便于 role_menu 关联。
-- ===================================================================

USE `house_rebuild`;

-- 清理（便于重复执行）
DELETE FROM `sys_role_menu`;
DELETE FROM `sys_user_role`;
DELETE FROM `sys_menu`;
DELETE FROM `sys_role`;
DELETE FROM `house_image`;
DELETE FROM `house_sell_order`;
DELETE FROM `house_lease_order`;
DELETE FROM `house_sell`;
DELETE FROM `house_lease`;
DELETE FROM `building`;
DELETE FROM `community`;

-- ---------------- 角色 ----------------
INSERT INTO `sys_role` (`id`, `name`, `role_key`, `role_sort`, `data_scope`, `status`, `description`, `create_by`, `create_time`) VALUES
(1, '超级管理员', 'ADMIN',  1, '1', 0, '系统最高权限：用户/角色/权限/房源/小区/日志/统计全管理', 'system', NOW()),
(2, '经纪人',     'AGENT',  2, '2', 0, '处理房屋租售业务：房源发布、订单审核、签约与预约跟进', 'system', NOW()),
(3, '会员',       'MEMBER', 3, '3', 0, '浏览检索房源、下单支付、查看自己的订单、房贷计算器', 'system', NOW()),
(4, '房主',       'OWNER',  4, '3', 0, '房东直租直售：发布与管理自有房源、审核名下房源订单、处理预约看房', 'system', NOW());

-- ---------------- 菜单/权限树 ----------------
-- 目录(M) / 菜单(C) / 按钮(F)
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`) VALUES
-- 一级目录
(1,   '系统管理',   0, 1, 'system',    NULL, 'M', '0', '0', NULL,                    'setting',    'system', NOW()),
(2,   '小区管理',   0, 2, 'community', NULL, 'M', '0', '0', NULL,                    'home',       'system', NOW()),
(3,   '房源管理',   0, 3, 'listing',   NULL, 'M', '0', '0', NULL,                    'house',      'system', NOW()),
(4,   '订单管理',   0, 4, 'order',     NULL, 'M', '0', '0', NULL,                    'list',       'system', NOW()),
(5,   '数据统计',   0, 5, 'stat',      NULL, 'M', '0', '0', NULL,                    'chart',      'system', NOW()),
(6,   '工具',       0, 6, 'tool',      NULL, 'M', '0', '0', NULL,                    'tool',       'system', NOW()),

-- 系统管理
(100, '用户管理',   1, 1, 'user',      'system/user/index',      'C', '0', '0', 'system:user:list',    'user',    'system', NOW()),
(1001,'用户查询',   100, 1, '', NULL, 'F', '0', '0', 'system:user:query',    NULL, 'system', NOW()),
(1002,'用户新增',   100, 2, '', NULL, 'F', '0', '0', 'system:user:add',      NULL, 'system', NOW()),
(1003,'用户修改',   100, 3, '', NULL, 'F', '0', '0', 'system:user:edit',     NULL, 'system', NOW()),
(1004,'用户删除',   100, 4, '', NULL, 'F', '0', '0', 'system:user:remove',   NULL, 'system', NOW()),
(1005,'重置密码',   100, 5, '', NULL, 'F', '0', '0', 'system:user:resetPwd', NULL, 'system', NOW()),
(1006,'用户导入',   100, 6, '', NULL, 'F', '0', '0', 'system:user:import',   NULL, 'system', NOW()),
(1007,'用户导出',   100, 7, '', NULL, 'F', '0', '0', 'system:user:export',   NULL, 'system', NOW()),
(110, '角色管理',   1, 2, 'role',      'system/role/index',      'C', '0', '0', 'system:role:list',    'peoples', 'system', NOW()),
(1101,'角色查询',   110, 1, '', NULL, 'F', '0', '0', 'system:role:query',    NULL, 'system', NOW()),
(1102,'角色新增',   110, 2, '', NULL, 'F', '0', '0', 'system:role:add',      NULL, 'system', NOW()),
(1103,'角色修改',   110, 3, '', NULL, 'F', '0', '0', 'system:role:edit',     NULL, 'system', NOW()),
(1104,'角色删除',   110, 4, '', NULL, 'F', '0', '0', 'system:role:remove',   NULL, 'system', NOW()),
(120, '菜单管理',   1, 3, 'menu',      'system/menu/index',      'C', '0', '0', 'system:menu:list',    'tree',    'system', NOW()),
(1201,'菜单查询',   120, 1, '', NULL, 'F', '0', '0', 'system:menu:query',    NULL, 'system', NOW()),
(1202,'菜单新增',   120, 2, '', NULL, 'F', '0', '0', 'system:menu:add',      NULL, 'system', NOW()),
(1203,'菜单修改',   120, 3, '', NULL, 'F', '0', '0', 'system:menu:edit',     NULL, 'system', NOW()),
(1204,'菜单删除',   120, 4, '', NULL, 'F', '0', '0', 'system:menu:remove',   NULL, 'system', NOW()),
(130, '操作日志',   1, 4, 'operlog',   'system/operlog/index',   'C', '0', '0', 'system:operlog:list', 'log',     'system', NOW()),
(1301,'日志查询',   130, 1, '', NULL, 'F', '0', '0', 'system:operlog:query',  NULL, 'system', NOW()),
(1302,'日志删除',   130, 2, '', NULL, 'F', '0', '0', 'system:operlog:remove', NULL, 'system', NOW()),
(1303,'日志导出',   130, 3, '', NULL, 'F', '0', '0', 'system:operlog:export', NULL, 'system', NOW()),

-- 小区管理
(200, '小区管理',   2, 1, 'community', 'community/index',          'C', '0', '0', 'community:community:list',   'building', 'system', NOW()),
(2001,'小区查询',   200, 1, '', NULL, 'F', '0', '0', 'community:community:query',  NULL, 'system', NOW()),
(2002,'小区新增',   200, 2, '', NULL, 'F', '0', '0', 'community:community:add',    NULL, 'system', NOW()),
(2003,'小区修改',   200, 3, '', NULL, 'F', '0', '0', 'community:community:edit',   NULL, 'system', NOW()),
(2004,'小区删除',   200, 4, '', NULL, 'F', '0', '0', 'community:community:remove', NULL, 'system', NOW()),
(210, '楼栋管理',   2, 2, 'building',  'community/building/index', 'C', '0', '0', 'community:building:list',    'tree',     'system', NOW()),
(2101,'楼栋查询',   210, 1, '', NULL, 'F', '0', '0', 'community:building:query',   NULL, 'system', NOW()),
(2102,'楼栋新增',   210, 2, '', NULL, 'F', '0', '0', 'community:building:add',     NULL, 'system', NOW()),
(2103,'楼栋修改',   210, 3, '', NULL, 'F', '0', '0', 'community:building:edit',    NULL, 'system', NOW()),
(2104,'楼栋删除',   210, 4, '', NULL, 'F', '0', '0', 'community:building:remove',  NULL, 'system', NOW()),

-- 房源管理
(300, '租房房源',   3, 1, 'lease', 'listing/lease/index', 'C', '0', '0', 'listing:lease:list',   'rent',  'system', NOW()),
(3001,'房源查询',   300, 1, '', NULL, 'F', '0', '0', 'listing:lease:query',  NULL, 'system', NOW()),
(3002,'房源新增',   300, 2, '', NULL, 'F', '0', '0', 'listing:lease:add',    NULL, 'system', NOW()),
(3003,'房源修改',   300, 3, '', NULL, 'F', '0', '0', 'listing:lease:edit',   NULL, 'system', NOW()),
(3004,'房源删除',   300, 4, '', NULL, 'F', '0', '0', 'listing:lease:remove', NULL, 'system', NOW()),
(3005,'上下架',     300, 5, '', NULL, 'F', '0', '0', 'listing:lease:status', NULL, 'system', NOW()),
(3006,'房源导入',   300, 6, '', NULL, 'F', '0', '0', 'listing:lease:import', NULL, 'system', NOW()),
(3007,'房源导出',   300, 7, '', NULL, 'F', '0', '0', 'listing:lease:export', NULL, 'system', NOW()),
(310, '售房房源',   3, 2, 'sell', 'listing/sell/index', 'C', '0', '0', 'listing:sell:list',   'sell',  'system', NOW()),
(3101,'房源查询',   310, 1, '', NULL, 'F', '0', '0', 'listing:sell:query',  NULL, 'system', NOW()),
(3102,'房源新增',   310, 2, '', NULL, 'F', '0', '0', 'listing:sell:add',    NULL, 'system', NOW()),
(3103,'房源修改',   310, 3, '', NULL, 'F', '0', '0', 'listing:sell:edit',   NULL, 'system', NOW()),
(3104,'房源删除',   310, 4, '', NULL, 'F', '0', '0', 'listing:sell:remove', NULL, 'system', NOW()),
(3105,'房源导入',   310, 5, '', NULL, 'F', '0', '0', 'listing:sell:import', NULL, 'system', NOW()),
(3106,'房源导出',   310, 6, '', NULL, 'F', '0', '0', 'listing:sell:export', NULL, 'system', NOW()),

-- 订单管理
(400, '租房订单',   4, 1, 'leaseOrder',  'order/lease/index',      'C', '0', '0', 'order:lease:list',        'order', 'system', NOW()),
(4001,'订单查询',   400, 1, '', NULL, 'F', '0', '0', 'order:lease:query',  NULL, 'system', NOW()),
(4002,'订单审核',   400, 2, '', NULL, 'F', '0', '0', 'order:lease:audit',  NULL, 'system', NOW()),
(4003,'订单删除',   400, 3, '', NULL, 'F', '0', '0', 'order:lease:remove', NULL, 'system', NOW()),
(4004,'下单',       400, 4, '', NULL, 'F', '0', '0', 'order:lease:add',    NULL, 'system', NOW()),
(4005,'订单支付',   400, 5, '', NULL, 'F', '0', '0', 'order:lease:pay',    NULL, 'system', NOW()),
(4006,'订单导出',   400, 6, '', NULL, 'F', '0', '0', 'order:lease:export', NULL, 'system', NOW()),
(410, '售房订单',   4, 2, 'sellOrder',  'order/sell/index',       'C', '0', '0', 'order:sell:list',        'order', 'system', NOW()),
(4101,'订单查询',   410, 1, '', NULL, 'F', '0', '0', 'order:sell:query',  NULL, 'system', NOW()),
(4102,'订单审核',   410, 2, '', NULL, 'F', '0', '0', 'order:sell:audit',  NULL, 'system', NOW()),
(4103,'订单删除',   410, 3, '', NULL, 'F', '0', '0', 'order:sell:remove', NULL, 'system', NOW()),
(4104,'下单',       410, 4, '', NULL, 'F', '0', '0', 'order:sell:add',    NULL, 'system', NOW()),
(4105,'订单支付',   410, 5, '', NULL, 'F', '0', '0', 'order:sell:pay',    NULL, 'system', NOW()),
(4106,'订单导出',   410, 6, '', NULL, 'F', '0', '0', 'order:sell:export', NULL, 'system', NOW()),
(420, '支付记录',   4, 3, 'pay',        'order/pay/index',        'C', '0', '0', 'order:pay:list',        'money', 'system', NOW()),
(4201,'支付查询',   420, 1, '', NULL, 'F', '0', '0', 'order:pay:query',  NULL, 'system', NOW()),
(4202,'支付导出',   420, 2, '', NULL, 'F', '0', '0', 'order:pay:export', NULL, 'system', NOW()),
(430, '预约看房',   4, 4, 'appointment','order/appointment/index','C', '0', '0', 'order:appointment:list','time',  'system', NOW()),
(4301,'预约查询',   430, 1, '', NULL, 'F', '0', '0', 'order:appointment:query',   NULL, 'system', NOW()),
(4302,'预约处理',   430, 2, '', NULL, 'F', '0', '0', 'order:appointment:process', NULL, 'system', NOW()),
(4303,'预约新增',   430, 3, '', NULL, 'F', '0', '0', 'order:appointment:add',     NULL, 'system', NOW()),
(4304,'预约删除',   430, 4, '', NULL, 'F', '0', '0', 'order:appointment:remove',  NULL, 'system', NOW()),

-- 数据统计
(500, '统计报表',   5, 1, 'dashboard', 'stat/index', 'C', '0', '0', 'stat:dashboard:view',   'chart', 'system', NOW()),
(5001,'统计查询',   500, 1, '', NULL, 'F', '0', '0', 'stat:dashboard:query',  NULL, 'system', NOW()),
(5002,'统计导出',   500, 2, '', NULL, 'F', '0', '0', 'stat:dashboard:export', NULL, 'system', NOW()),

-- 工具
(600, '房贷计算器', 6, 1, 'mortgage', 'tool/mortgage/index', 'C', '0', '0', 'tool:mortgage:view', 'calculator', 'system', NOW()),
(6001,'计算使用',   600, 1, '', NULL, 'F', '0', '0', 'tool:mortgage:calc', NULL, 'system', NOW()),

-- 在线聊天与监管（管理员不给「在线聊天」，只给「聊天监管」）
(450, '在线聊天',   0, 7, 'chat',        'chat/index',          'C', '0', '0', 'chat:conversation:list',  'chat',    'system', NOW()),
(4501,'发起会话',   450, 1, '', NULL, 'F', '0', '0', 'chat:conversation:add',    NULL, 'system', NOW()),
(460, '聊天监管',   0, 8, 'chat/monitor', 'chat/monitor/index', 'C', '0', '0', 'chat:monitor:list',       'monitor', 'system', NOW());

-- ---------------- 角色-菜单授权 ----------------
-- 管理员：拥有除「在线聊天」以外的全部菜单（仅保留聊天监管）
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) SELECT 1, `id` FROM `sys_menu` WHERE `id` NOT IN (450, 4501);

-- 经纪人：小区(查看)、房源(全管理)、订单(查看/审核/支付/导出)、预约(查看/处理)、统计、工具
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES
(2,2),(2,200),(2,2001),(2,210),(2,2101),
(2,3),(2,300),(2,3001),(2,3002),(2,3003),(2,3004),(2,3005),(2,3006),(2,3007),
(2,310),(2,3101),(2,3102),(2,3103),(2,3104),(2,3105),(2,3106),
(2,4),(2,400),(2,4001),(2,4002),(2,4003),(2,4005),(2,4006),
(2,410),(2,4101),(2,4102),(2,4103),(2,4105),(2,4106),
(2,430),(2,4301),(2,4302),
(2,5),(2,500),(2,5001),
(2,6),(2,600),(2,6001),
(2,450),(2,4501);

-- 会员：小区(查看)、房源(浏览)、订单(我的：查看/下单/支付)、预约(查看/新增)、房贷计算器、在线聊天
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES
(3,2),(3,200),(3,2001),
(3,3),(3,300),(3,3001),(3,310),(3,3101),
(3,4),(3,400),(3,4001),(3,4004),(3,4005),
(3,410),(3,4101),(3,4104),(3,4105),
(3,430),(3,4301),(3,4303),
(3,6),(3,600),(3,6001),
(3,450),(3,4501);

-- 房主：小区(查看)、自有房源全管理(含导入导出)、名下房源订单(查看/审核)、预约(查看/处理)、房贷计算器、在线聊天
-- 注意：房主不给订单删除/导出/支付、不给统计与支付流水；数据范围由服务层按 seller_id 强校验
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES
(4,2),(4,200),(4,2001),
(4,3),(4,300),(4,3001),(4,3002),(4,3003),(4,3004),(4,3005),(4,3006),(4,3007),
(4,310),(4,3101),(4,3102),(4,3103),(4,3104),(4,3105),(4,3106),
(4,4),(4,400),(4,4001),(4,4002),
(4,410),(4,4101),(4,4102),
(4,430),(4,4301),(4,4302),
(4,6),(4,600),(4,6001),
(4,450),(4,4501);

-- ---------------- 示例：小区 ----------------
INSERT INTO `community` (`id`, `name`, `address`, `region`, `longitude`, `latitude`, `total_buildings`, `total_households`, `property_company`, `pm_contact`, `facility`, `build_year`, `description`, `create_by`, `create_time`) VALUES
(1, '万科城市花园', '沈阳市浑南区社区路100号', '浑南区', 123.456789, 41.765432, 18, 2000, '万科物业', '024-23456789', '近地铁/幼儿园/商超/健身房/喷泉广场', 2015, '浑南区核心地段，配套成熟，交通便利。', 'system', NOW()),
(2, '恒大绿洲',     '沈阳市铁西区绿洲街8号',   '铁西区', 123.387654, 41.787654, 26, 3200, '金碧物业', '024-23876543', '人工湖/会所/实验小学/商业街',     2018, '铁西区大盘，生态环境优越，学区资源。', 'system', NOW()),
(3, '保利拉卡迪亚', '沈阳市沈北新区拉卡街6号', '沈北新区', 123.521098, 41.987654, 12, 800,  '保利物业', '024-23111222', '别墅区/独立花园/温泉入户/安保',   2020, '低密度别墅社区，私密性强，改善型首选。', 'system', NOW());

-- ---------------- 示例：楼栋 ----------------
INSERT INTO `building` (`id`, `community_id`, `building_no`, `unit_count`, `floor_count`, `total_households`, `description`, `create_by`, `create_time`) VALUES
(1, 1, '1栋', 2, 18, 72,  '高层住宅，两梯四户', 'system', NOW()),
(2, 1, '2栋', 2, 18, 72,  '高层住宅，两梯四户', 'system', NOW()),
(3, 2, '1栋', 3, 26, 156, '高层住宅，三梯六户', 'system', NOW()),
(4, 3, '1栋', 1, 6,  12,  '叠拼别墅，独门独院', 'system', NOW());

-- ---------------- 示例：租房房源 ----------------
INSERT INTO `house_lease` (`id`, `community_id`, `address`, `house_money`, `init_money`, `house_size`, `house_type`, `layout`, `floor`, `total_floor`, `orientation`, `decoration`, `house_owner`, `seller_id`, `mobile`, `image_url`, `description`, `status`, `type`, `create_by`, `create_time`) VALUES
(1, 1, '万科城市花园1栋2单元1501', 2800.00, 2800.00, 89.50,  '住宅', '2室1厅1卫', 15, 18, '南', '精装', '张先生', 2, '13800000001', 'https://picsum.photos/seed/lease1/800/600', '南北通透，家电齐全，拎包入住，近地铁。', 1, 0, 'system', NOW()),
(2, 2, '恒大绿洲1栋1单元802',     3500.00, 3500.00, 120.00, '住宅', '3室2厅2卫', 8,  26, '南北', '精装', '李女士', 2, '13800000002', 'https://picsum.photos/seed/lease2/800/600', '学区房，采光好，小区环境优美的。', 1, 0, 'system', NOW()),
(3, 3, '保利拉卡迪亚1栋别墅',     1800.00, 2000.00, 60.00,  '公寓', '1室1厅1卫', 1,  6,  '东', '简装', '王先生', 2, '13800000003', 'https://picsum.photos/seed/lease3/800/600', '温馨小公寓，适合单身或情侣，独立卫浴。', 1, 0, 'system', NOW());

-- ---------------- 示例：售房房源 ----------------
INSERT INTO `house_sell` (`id`, `community_id`, `address`, `house_money`, `house_size`, `house_type`, `layout`, `floor`, `total_floor`, `orientation`, `decoration`, `house_owner`, `seller_id`, `mobile`, `image_url`, `description`, `status`, `type`, `create_by`, `create_time`) VALUES
(1, 1, '万科城市花园1栋2单元1501', 950000.00, 89.50,  '住宅', '2室1厅1卫', 15, 18, '南', '精装', '张先生', 2, '13800000001', 'https://picsum.photos/seed/sell1/800/600', '满五唯一，产权清晰，随时看房。', 1, 0, 'system', NOW()),
(2, 2, '恒大绿洲1栋1单元802',     1350000.00, 120.00, '住宅', '3室2厅2卫', 8,  26, '南北', '精装', '李女士', 2, '13800000002', 'https://picsum.photos/seed/sell2/800/600', '学区房，南北通透，采光无遮挡。', 1, 0, 'system', NOW()),
(3, 3, '保利拉卡迪亚1栋别墅',     2600000.00, 180.00, '别墅', '4室2厅3卫', 1,  6,  '南', '豪装', '王先生', 2, '13800000003', 'https://picsum.photos/seed/sell3/800/600', '独栋别墅，带花园车库，改善首选。', 1, 0, 'system', NOW());

-- 种子数据完成