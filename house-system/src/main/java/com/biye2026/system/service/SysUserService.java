package com.biye2026.system.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.biye2026.common.exception.BusinessException;
import com.biye2026.common.utils.PageUtil;
import com.biye2026.security.domain.LoginUser;
import com.biye2026.security.token.TokenService;
import com.biye2026.security.utils.SecurityUtils;
import com.biye2026.system.domain.SysRole;
import com.biye2026.system.domain.SysUser;
import com.biye2026.system.domain.dto.ChangePasswordDto;
import com.biye2026.system.domain.dto.SysUserExcel;
import com.biye2026.system.domain.dto.SysUserQuery;
import com.biye2026.system.mapper.SysRoleMapper;
import com.biye2026.system.mapper.SysUserMapper;
import com.biye2026.system.mapper.SysUserRoleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 用户服务：CRUD、角色分配、重置密码、本人改密/改资料、状态变更。
 * 对应论文 5.3 用户信息管理（BCrypt 校验原密码 + 改密后清缓存）。
 */
@Service
public class SysUserService extends ServiceImpl<SysUserMapper, SysUser> {

    @Autowired
    private SysRoleMapper roleMapper;
    @Autowired
    private SysUserRoleMapper userRoleMapper;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private TokenService tokenService;

    /** 按 ID 查询（含角色与角色 ID） */
    public SysUser selectUserById(Long id) {
        SysUser user = this.getById(id);
        if (user != null) {
            List<SysRole> roles = roleMapper.selectRolesByUserId(id);
            user.setRoles(roles);
            user.setRoleIds(roles.stream().map(SysRole::getId).toArray(Long[]::new));
        }
        return user;
    }

    /** 分页查询 */
    public IPage<SysUser> selectUserPage(SysUserQuery query) {
        LambdaQueryWrapper<SysUser> qw = new LambdaQueryWrapper<>();
        if (query != null) {
            if (StrUtil.isNotBlank(query.getUsername())) {
                qw.like(SysUser::getUsername, query.getUsername());
            }
            if (StrUtil.isNotBlank(query.getMobile())) {
                qw.like(SysUser::getMobile, query.getMobile());
            }
            if (query.getStatus() != null) {
                qw.eq(SysUser::getStatus, query.getStatus());
            }
            if (StrUtil.isNotBlank(query.getUserType())) {
                qw.eq(SysUser::getUserType, query.getUserType());
            }
        }
        qw.orderByDesc(SysUser::getCreateTime);
        return this.page(PageUtil.initMpPage(query), qw);
    }

    /** 新增用户（密码加密 + 分配角色） */
    public int insertUser(SysUser user) {
        if (checkUsernameUnique(user.getUsername()) > 0) {
            throw new BusinessException("用户名已存在");
        }
        if (StrUtil.isBlank(user.getPassword())) {
            throw new BusinessException("密码不能为空");
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        int rows = baseMapper.insert(user);
        insertUserRole(user.getId(), user.getRoleIds());
        return rows;
    }

    /** 修改用户（不允许改用户名/密码；可改资料与角色） */
    public int updateUser(SysUser user) {
        SysUser existing = this.getById(user.getId());
        if (existing == null) {
            throw new BusinessException("用户不存在");
        }
        user.setUsername(null);
        user.setPassword(null);
        int rows = baseMapper.updateById(user);
        if (user.getRoleIds() != null) {
            userRoleMapper.deleteByUserId(user.getId());
            insertUserRole(user.getId(), user.getRoleIds());
        }
        // 角色/资料可能变化，清理缓存使其刷新
        tokenService.deleteLoginUser(existing.getUsername());
        return rows;
    }

    /** 批量删除（逻辑删除，保护超管） */
    public int deleteUserByIds(Long[] ids) {
        for (Long id : ids) {
            SysUser u = this.getById(id);
            if (u == null) {
                continue;
            }
            if ("admin".equals(u.getUsername())) {
                throw new BusinessException("不能删除超级管理员账号");
            }
            userRoleMapper.deleteByUserId(id);
            baseMapper.deleteById(id);
            tokenService.deleteLoginUser(u.getUsername());
        }
        return ids.length;
    }

    /** 管理员重置密码（不可见原密码，重置后强制重新登录） */
    public int resetPwd(SysUser user) {
        SysUser u = this.getById(user.getId());
        if (u == null) {
            throw new BusinessException("用户不存在");
        }
        if (StrUtil.isBlank(user.getPassword())) {
            throw new BusinessException("新密码不能为空");
        }
        SysUser update = new SysUser();
        update.setId(user.getId());
        update.setPassword(passwordEncoder.encode(user.getPassword()));
        baseMapper.updateById(update);
        tokenService.deleteLoginUser(u.getUsername());
        return 1;
    }

    /** 本人修改密码：BCrypt 校验原密码 → 加密新密码 → 清缓存 */
    public void changePassword(ChangePasswordDto dto) {
        Long userId = SecurityUtils.getUserId();
        SysUser u = this.getById(userId);
        if (u == null) {
            throw new BusinessException("用户不存在");
        }
        if (!passwordEncoder.matches(dto.getOldPassword(), u.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        SysUser update = new SysUser();
        update.setId(userId);
        update.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        baseMapper.updateById(update);
        tokenService.deleteLoginUser(u.getUsername());
    }

    /** 本人修改资料（仅允许改昵称/手机/邮箱/头像/性别） */
    public int updateUserProfile(SysUser user) {
        Long userId = SecurityUtils.getUserId();
        SysUser update = new SysUser();
        update.setId(userId);
        update.setNickname(user.getNickname());
        update.setMobile(user.getMobile());
        update.setEmail(user.getEmail());
        update.setAvatar(user.getAvatar());
        update.setGender(user.getGender());
        int rows = baseMapper.updateById(update);
        tokenService.deleteLoginUser(SecurityUtils.getUsername());
        return rows;
    }

    /** 启用/停用用户（停用则强制下线） */
    public int updateUserStatus(SysUser user) {
        SysUser u = this.getById(user.getId());
        if (u == null) {
            throw new BusinessException("用户不存在");
        }
        SysUser update = new SysUser();
        update.setId(user.getId());
        update.setStatus(user.getStatus());
        baseMapper.updateById(update);
        if (user.getStatus() != null && user.getStatus() == 1) {
            tokenService.deleteLoginUser(u.getUsername());
        }
        return 1;
    }

    /** 用户名是否唯一（>0 表示已存在） */
    public int checkUsernameUnique(String username) {
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        return count == null ? 0 : count.intValue();
    }

    /** 按用户名查询（登录用，逻辑删除自动生效） */
    public SysUser selectByUsername(String username) {
        return this.getOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
    }

    private void insertUserRole(Long userId, Long[] roleIds) {
        if (roleIds == null) {
            return;
        }
        for (Long roleId : roleIds) {
            if (roleId != null) {
                userRoleMapper.insert(userId, roleId);
            }
        }
    }

    // ---------------- Excel 导入导出 ----------------

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String DEFAULT_IMPORT_PASSWORD = "123456";

    /** Excel 导出（按查询条件全量） */
    public List<SysUserExcel> exportList(SysUserQuery query) {
        LambdaQueryWrapper<SysUser> qw = new LambdaQueryWrapper<>();
        if (query != null) {
            if (StrUtil.isNotBlank(query.getUsername())) {
                qw.like(SysUser::getUsername, query.getUsername());
            }
            if (StrUtil.isNotBlank(query.getMobile())) {
                qw.like(SysUser::getMobile, query.getMobile());
            }
            if (query.getStatus() != null) {
                qw.eq(SysUser::getStatus, query.getStatus());
            }
            if (StrUtil.isNotBlank(query.getUserType())) {
                qw.eq(SysUser::getUserType, query.getUserType());
            }
        }
        qw.orderByDesc(SysUser::getCreateTime);
        List<SysUser> users = this.list(qw);
        List<SysUserExcel> result = new ArrayList<>();
        for (SysUser u : users) {
            SysUserExcel e = new SysUserExcel();
            e.setUsername(u.getUsername());
            e.setNickname(u.getNickname());
            e.setMobile(u.getMobile());
            e.setEmail(u.getEmail());
            e.setGenderText(genderText(u.getGender()));
            e.setUserTypeText(userTypeText(u.getUserType()));
            e.setStatusText(Integer.valueOf(1).equals(u.getStatus()) ? "停用" : "正常");
            e.setCreateTime(u.getCreateTime() != null ? u.getCreateTime().format(DT) : "");
            result.add(e);
        }
        return result;
    }

    /**
     * Excel 导入：整表校验（用户名必填、文件内与库内唯一），全部通过才落库；
     * 初始密码留空默认 123456；按用户类型自动关联角色（ADMIN/AGENT/MEMBER）。
     */
    @Transactional(rollbackFor = Exception.class)
    public String importUsers(List<SysUserExcel> rows) {
        if (rows == null || rows.isEmpty()) {
            throw new BusinessException("Excel 内容为空");
        }
        List<String> errors = new ArrayList<>();
        Set<String> fileUsernames = new HashSet<>();
        List<SysUser> users = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            SysUserExcel row = rows.get(i);
            int excelRow = i + 2;
            String username = StrUtil.trimToEmpty(row.getUsername());
            if (StrUtil.isBlank(username)) {
                errors.add("第" + excelRow + "行: 用户名必填");
                continue;
            }
            if (!fileUsernames.add(username)) {
                errors.add("第" + excelRow + "行: 文件内用户名重复【" + username + "】");
                continue;
            }
            if (checkUsernameUnique(username) > 0) {
                errors.add("第" + excelRow + "行: 用户名已存在【" + username + "】");
                continue;
            }
            SysUser user = new SysUser();
            user.setUsername(username);
            String rawPwd = StrUtil.blankToDefault(StrUtil.trimToEmpty(row.getPassword()), DEFAULT_IMPORT_PASSWORD);
            user.setPassword(passwordEncoder.encode(rawPwd));
            user.setNickname(StrUtil.blankToDefault(row.getNickname(), username));
            user.setMobile(row.getMobile());
            user.setEmail(row.getEmail());
            user.setGender(parseGender(row.getGenderText()));
            String userType = parseUserType(row.getUserTypeText());
            user.setUserType(userType);
            user.setStatus(0);
            users.add(user);
        }
        if (!errors.isEmpty()) {
            String preview = errors.stream().limit(5).reduce((a, b) -> a + "；" + b).orElse("");
            throw new BusinessException("导入校验失败（共 " + errors.size() + " 行错误）：" + preview);
        }
        this.saveBatch(users);
        // 按用户类型关联角色
        for (SysUser u : users) {
            SysRole role = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                    .eq(SysRole::getRoleKey, u.getUserType()));
            if (role != null) {
                userRoleMapper.insert(u.getId(), role.getId());
            }
        }
        return "成功导入 " + users.size() + " 个用户（初始密码 " + DEFAULT_IMPORT_PASSWORD + "）";
    }

    private Integer parseGender(String text) {
        if ("男".equals(text)) {
            return 1;
        }
        if ("女".equals(text)) {
            return 2;
        }
        return 0;
    }

    private String genderText(Integer gender) {
        if (gender == null) {
            return "未知";
        }
        return switch (gender) {
            case 1 -> "男";
            case 2 -> "女";
            default -> "未知";
        };
    }

    private String parseUserType(String text) {
        if (text == null) {
            return "MEMBER";
        }
        String t = text.trim().toUpperCase();
        if (t.contains("ADMIN") || t.contains("管理员")) {
            return "ADMIN";
        }
        if (t.contains("AGENT") || t.contains("经纪人")) {
            return "AGENT";
        }
        return "MEMBER";
    }

    private String userTypeText(String userType) {
        if (userType == null) {
            return "";
        }
        return switch (userType) {
            case "ADMIN" -> "管理员";
            case "AGENT" -> "经纪人";
            case "MEMBER" -> "会员";
            default -> userType;
        };
    }
}