package com.example.aistudyassistant.modules.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.aistudyassistant.common.BusinessException;
import com.example.aistudyassistant.common.storage.FileStorageService;
import com.example.aistudyassistant.modules.admin.dto.AdminUserResponse;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import com.example.aistudyassistant.modules.user.entity.SysRole;
import com.example.aistudyassistant.modules.user.entity.SysUser;
import com.example.aistudyassistant.modules.user.entity.SysUserRole;
import com.example.aistudyassistant.modules.user.enums.RoleCode;
import com.example.aistudyassistant.modules.user.mapper.SysRoleMapper;
import com.example.aistudyassistant.modules.user.mapper.SysUserMapper;
import com.example.aistudyassistant.modules.user.mapper.SysUserRoleMapper;
import com.example.aistudyassistant.modules.user.mapper.UserQueryMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Service
public class UserService {

    private static final List<String> ALLOWED_IMAGE_TYPES = List.of(
            "image/jpeg", "image/png", "image/gif", "image/webp");

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final UserQueryMapper userQueryMapper;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;

    public UserService(SysUserMapper sysUserMapper,
                       SysRoleMapper sysRoleMapper,
                       SysUserRoleMapper sysUserRoleMapper,
                       UserQueryMapper userQueryMapper,
                       PasswordEncoder passwordEncoder,
                       FileStorageService fileStorageService) {
        this.sysUserMapper = sysUserMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.sysUserRoleMapper = sysUserRoleMapper;
        this.userQueryMapper = userQueryMapper;
        this.passwordEncoder = passwordEncoder;
        this.fileStorageService = fileStorageService;
    }

    public SysUser getById(Long userId) {
        return sysUserMapper.selectById(userId);
    }

    public SysUser getByUsername(String username) {
        return sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username)
                .last("limit 1"));
    }

    public SysUser getByEmail(String email) {
        return sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getEmail, email)
                .last("limit 1"));
    }

    public boolean existsByEmail(String email) {
        if (!StringUtils.hasText(email)) {
            return false;
        }
        return getByEmail(email.trim()) != null;
    }

    @Transactional
    public SysUser register(String username, String nickname, String rawPassword, String email) {
        if (getByUsername(username) != null) {
            throw new BusinessException("用户名已存在");
        }
        if (StringUtils.hasText(email) && existsByEmail(email)) {
            throw new BusinessException("邮箱已被绑定");
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setNickname(nickname);
        user.setPassword(passwordEncoder.encode(rawPassword));
        if (StringUtils.hasText(email)) {
            user.setEmail(email.trim());
        }
        user.setStatus(1);
        sysUserMapper.insert(user);

        SysRole userRole = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getCode, RoleCode.USER.name())
                .last("limit 1"));
        if (userRole == null) {
            throw new BusinessException(500, "默认角色不存在");
        }

        SysUserRole userRoleRelation = new SysUserRole();
        userRoleRelation.setUserId(user.getId());
        userRoleRelation.setRoleId(userRole.getId());
        sysUserRoleMapper.insert(userRoleRelation);
        return user;
    }

    public SysUser verifyLogin(String username, String rawPassword) {
        SysUser user = getByUsername(username);
        if (user == null || !passwordEncoder.matches(rawPassword, user.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() == 0) {
            throw new BusinessException("账号已被禁用");
        }
        return user;
    }

    public LoginUser getLoginUser(Long userId) {
        LoginUser loginUser = userQueryMapper.selectLoginUserByUserId(userId);
        if (loginUser == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return loginUser;
    }

    public void updateStatus(Long userId, Integer status) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        user.setStatus(status);
        sysUserMapper.updateById(user);
    }

    public IPage<AdminUserResponse> listPage(int pageNum, int pageSize, String username) {
        Page<SysUser> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .orderByDesc(SysUser::getCreateTime);
        if (StringUtils.hasText(username)) {
            wrapper.like(SysUser::getUsername, username);
        }
        IPage<SysUser> userPage = sysUserMapper.selectPage(page, wrapper);
        return userPage.convert(user -> {
            AdminUserResponse resp = new AdminUserResponse();
            resp.setId(user.getId());
            resp.setUsername(user.getUsername());
            resp.setNickname(user.getNickname());
            resp.setStatus(user.getStatus());
            resp.setCreateTime(user.getCreateTime());
            LoginUser loginUser = userQueryMapper.selectLoginUserByUserId(user.getId());
            if (loginUser != null) {
                resp.setRoleCode(loginUser.getRoleCode());
            }
            return resp;
        });
    }

    public void resetPassword(Long userId, String newPassword) {
        if (!StringUtils.hasText(newPassword) || newPassword.length() < 8 || newPassword.length() > 100) {
            throw new BusinessException(400, "新密码长度需为8-100位");
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        sysUserMapper.updateById(user);
    }

    public void updateProfile(Long userId, String nickname, String email, String phone) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (StringUtils.hasText(nickname)) {
            user.setNickname(nickname);
        }
        if (email != null) {
            String normalizedEmail = email.trim();
            if (normalizedEmail.isEmpty()) {
                user.setEmail(null);
            } else {
                SysUser existing = getByEmail(normalizedEmail);
                if (existing != null && !existing.getId().equals(userId)) {
                    throw new BusinessException("邮箱已被绑定");
                }
                user.setEmail(normalizedEmail);
            }
        }
        if (phone != null) {
            user.setPhone(phone);
        }
        sysUserMapper.updateById(user);
    }

    public String uploadAvatar(Long userId, MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType)) {
            throw new BusinessException("仅支持 JPG / PNG / GIF / WEBP 格式");
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new BusinessException("图片不能超过 5 MB");
        }
        String original = file.getOriginalFilename();
        String ext = (original != null && original.contains("."))
                ? original.substring(original.lastIndexOf("."))
                : ".jpg";
        String filename = UUID.randomUUID().toString().replace("-", "") + ext;
        String avatarUrl;
        try {
            avatarUrl = fileStorageService.upload("avatars", filename, file);
        } catch (IOException e) {
            throw new BusinessException(500, "头像保存失败");
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        user.setAvatarUrl(avatarUrl);
        sysUserMapper.updateById(user);
        return avatarUrl;
    }

    public void changePassword(Long userId, String oldPassword, String newPassword) {
        if (!StringUtils.hasText(newPassword) || newPassword.length() < 8 || newPassword.length() > 100) {
            throw new BusinessException(400, "新密码长度需为8-100位");
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new BusinessException("旧密码不正确");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        sysUserMapper.updateById(user);
    }

    @Transactional
    public SysUser createUser(String username, String nickname, String rawPassword, String email, String roleCode) {
        if (getByUsername(username) != null) {
            throw new BusinessException("用户名已存在");
        }
        if (StringUtils.hasText(email) && existsByEmail(email)) {
            throw new BusinessException("邮箱已被绑定");
        }

        SysRole role = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getCode, roleCode)
                .last("limit 1"));
        if (role == null) {
            throw new BusinessException(400, "角色不存在: " + roleCode);
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setNickname(nickname);
        user.setPassword(passwordEncoder.encode(rawPassword));
        if (StringUtils.hasText(email)) {
            user.setEmail(email.trim());
        }
        user.setStatus(1);
        sysUserMapper.insert(user);

        SysUserRole userRoleRelation = new SysUserRole();
        userRoleRelation.setUserId(user.getId());
        userRoleRelation.setRoleId(role.getId());
        sysUserRoleMapper.insert(userRoleRelation);
        return user;
    }

    @Transactional
    public void updateRole(Long userId, String roleCode) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        SysRole role = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getCode, roleCode)
                .last("limit 1"));
        if (role == null) {
            throw new BusinessException(400, "角色不存在: " + roleCode);
        }

        SysUserRole existingRelation = sysUserRoleMapper.selectOne(
                new LambdaQueryWrapper<SysUserRole>()
                        .eq(SysUserRole::getUserId, userId)
                        .last("limit 1"));

        if (existingRelation != null) {
            existingRelation.setRoleId(role.getId());
            sysUserRoleMapper.updateById(existingRelation);
        } else {
            SysUserRole newRelation = new SysUserRole();
            newRelation.setUserId(userId);
            newRelation.setRoleId(role.getId());
            sysUserRoleMapper.insert(newRelation);
        }
    }
}
