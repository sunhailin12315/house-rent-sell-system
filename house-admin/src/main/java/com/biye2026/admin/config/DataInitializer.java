package com.biye2026.admin.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.biye2026.system.domain.SysRole;
import com.biye2026.system.domain.SysUser;
import com.biye2026.system.mapper.SysRoleMapper;
import com.biye2026.system.mapper.SysUserMapper;
import com.biye2026.system.mapper.SysUserRoleMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 默认数据初始化器：启动时确保四类角色与默认演示账号存在（按用户名逐个幂等判断）。
 * 角色/菜单由 sql/data.sql 提供；此处注入用户（密码 BCrypt 加密，避免 SQL 硬编码哈希）。
 * 幂等：每个账号单独判断，已存在则跳过——已初始化的库后续追加新默认账号也安全。
 */
@Slf4j
@Component
public class DataInitializer implements ApplicationRunner {

    @Autowired
    private SysUserMapper userMapper;
    @Autowired
    private SysRoleMapper roleMapper;
    @Autowired
    private SysUserRoleMapper userRoleMapper;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        SysRole adminRole = ensureRole("超级管理员", "ADMIN", "系统最高权限", 1);
        SysRole agentRole = ensureRole("经纪人", "AGENT", "处理房屋租售业务", 2);
        SysRole memberRole = ensureRole("会员", "MEMBER", "浏览下单与支付", 3);
        SysRole ownerRole = ensureRole("房主", "OWNER", "房东直租直售", 4);

        ensureUser("admin", "admin123", "超级管理员", "ADMIN", adminRole, "13800000000");
        ensureUser("agent1", "agent123", "经纪人张三", "AGENT", agentRole, "13800000001");
        ensureUser("agent2", "agent123", "经纪人李四", "AGENT", agentRole, "13800000002");
        ensureUser("owner1", "owner123", "房主孙先生", "OWNER", ownerRole, "13800000005");
        ensureUser("member1", "member123", "会员王五", "MEMBER", memberRole, "13800000003");
        ensureUser("member2", "member123", "会员赵六", "MEMBER", memberRole, "13800000004");

        log.info("===============================================");
        log.info("默认账号就绪（已存在则跳过）：");
        log.info("  管理员 admin    / admin123");
        log.info("  经纪人 agent1   / agent123 （agent2 / agent123）");
        log.info("  房主   owner1   / owner123");
        log.info("  会员   member1  / member123 （member2 / member123）");
        log.info("===============================================");
    }

    private SysRole ensureRole(String name, String roleKey, String desc, int sort) {
        SysRole role = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleKey, roleKey));
        if (role != null) {
            return role;
        }
        SysRole r = new SysRole();
        r.setName(name);
        r.setRoleKey(roleKey);
        r.setRoleSort(sort);
        r.setDescription(desc);
        r.setDataScope("1");
        r.setStatus(0);
        roleMapper.insert(r);
        return r;
    }

    /** 按用户名幂等创建账号并关联角色 */
    private void ensureUser(String username, String password, String nickname,
                            String userType, SysRole role, String mobile) {
        SysUser exists = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (exists != null) {
            return;
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setNickname(nickname);
        user.setUserType(userType);
        user.setMobile(mobile);
        user.setStatus(0);
        user.setGender(0);
        userMapper.insert(user);
        if (role != null) {
            userRoleMapper.insert(user.getId(), role.getId());
        }
    }
}