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
 * 默认数据初始化器：首次启动（无 admin 用户）时创建三类默认账号并关联角色。
 * 角色/菜单由 sql/data.sql 提供；此处仅注入用户（密码 BCrypt 加密，避免 SQL 硬编码哈希）。
 * 幂等：已存在 admin 用户则跳过。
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
        SysUser admin = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, "admin"));
        if (admin != null) {
            log.info("检测到已存在用户数据，跳过默认账号初始化");
            return;
        }

        SysRole adminRole = ensureRole("超级管理员", "ADMIN", "系统最高权限", 1);
        SysRole agentRole = ensureRole("经纪人", "AGENT", "处理房屋租售业务", 2);
        SysRole memberRole = ensureRole("会员", "MEMBER", "浏览下单与支付", 3);

        createUser("admin", "admin123", "超级管理员", "ADMIN", adminRole, "13800000000");
        createUser("agent1", "agent123", "经纪人张三", "AGENT", agentRole, "13800000001");
        createUser("agent2", "agent123", "经纪人李四", "AGENT", agentRole, "13800000002");
        createUser("member1", "member123", "会员王五", "MEMBER", memberRole, "13800000003");
        createUser("member2", "member123", "会员赵六", "MEMBER", memberRole, "13800000004");

        log.info("===============================================");
        log.info("默认账号初始化完成：");
        log.info("  管理员 admin / admin123");
        log.info("  经纪人 agent1 / agent123 （agent2 / agent123）");
        log.info("  会员   member1 / member123 （member2 / member123）");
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

    private void createUser(String username, String password, String nickname,
                            String userType, SysRole role, String mobile) {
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