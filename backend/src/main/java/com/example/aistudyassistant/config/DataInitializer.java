package com.example.aistudyassistant.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aistudyassistant.modules.user.entity.SysRole;
import com.example.aistudyassistant.modules.user.entity.SysUser;
import com.example.aistudyassistant.modules.user.entity.SysUserRole;
import com.example.aistudyassistant.modules.user.enums.RoleCode;
import com.example.aistudyassistant.modules.user.mapper.SysRoleMapper;
import com.example.aistudyassistant.modules.user.mapper.SysUserMapper;
import com.example.aistudyassistant.modules.user.mapper.SysUserRoleMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final AdminInitProperties adminInitProperties;
    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(AdminInitProperties adminInitProperties,
                           SysUserMapper sysUserMapper,
                           SysRoleMapper sysRoleMapper,
                           SysUserRoleMapper sysUserRoleMapper,
                           PasswordEncoder passwordEncoder) {
        this.adminInitProperties = adminInitProperties;
        this.sysUserMapper = sysUserMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.sysUserRoleMapper = sysUserRoleMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (!StringUtils.hasText(adminInitProperties.getInitUsername())
                || !StringUtils.hasText(adminInitProperties.getInitPassword())) {
            log.warn("跳过初始化管理员：未提供 app.admin.init-username 或 app.admin.init-password");
            return;
        }

        SysUser admin = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, adminInitProperties.getInitUsername())
                .last("limit 1"));
        if (admin != null) {
            return;
        }

        SysRole adminRole = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getCode, RoleCode.ADMIN.name())
                .last("limit 1"));
        if (adminRole == null) {
            return;
        }

        SysUser user = new SysUser();
        user.setUsername(adminInitProperties.getInitUsername());
        user.setNickname("系统管理员");
        user.setPassword(passwordEncoder.encode(adminInitProperties.getInitPassword()));
        user.setStatus(1);
        sysUserMapper.insert(user);

        SysUserRole relation = new SysUserRole();
        relation.setUserId(user.getId());
        relation.setRoleId(adminRole.getId());
        sysUserRoleMapper.insert(relation);
    }
}
