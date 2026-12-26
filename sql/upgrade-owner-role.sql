-- 增量：房主（OWNER）角色 + 菜单授权（对已初始化库执行；全新安装走 data.sql 全量）
USE `house_rebuild`;

INSERT INTO `sys_role` (`id`, `name`, `role_key`, `role_sort`, `data_scope`, `status`, `description`, `create_by`, `create_time`) VALUES
(4, '房主', 'OWNER', 4, '3', 0, '房东直租直售：发布与管理自有房源、审核名下房源订单、处理预约看房', 'system', NOW());

-- 房主授权：小区(查看)、房源全管理(含导入导出)、名下订单(查看/查询/审核)、预约(查看/查询/处理)、房贷计算器
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES
(4,2),(4,200),(4,2001),
(4,3),(4,300),(4,3001),(4,3002),(4,3003),(4,3004),(4,3005),(4,3006),(4,3007),
(4,310),(4,3101),(4,3102),(4,3103),(4,3104),(4,3105),(4,3106),
(4,4),(4,400),(4,4001),(4,4002),
(4,410),(4,4101),(4,4102),
(4,430),(4,4301),(4,4302),
(4,6),(4,600),(4,6001);

SELECT role_key, name FROM sys_role ORDER BY id;
SELECT COUNT(*) AS owner_menu_grants FROM sys_role_menu WHERE role_id = 4;