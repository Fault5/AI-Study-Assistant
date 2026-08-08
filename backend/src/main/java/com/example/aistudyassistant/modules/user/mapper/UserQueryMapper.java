package com.example.aistudyassistant.modules.user.mapper;

import com.example.aistudyassistant.modules.user.entity.LoginUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserQueryMapper {

    @Select("""
            SELECT u.id AS userId, u.username, u.nickname, u.avatar_url AS avatarUrl, r.code AS roleCode, u.email, u.phone
            FROM sys_user u
            LEFT JOIN sys_user_role ur ON ur.user_id = u.id
            LEFT JOIN sys_role r ON r.id = ur.role_id
            WHERE u.id = #{userId}
            LIMIT 1
            """)
    LoginUser selectLoginUserByUserId(@Param("userId") Long userId);

    @Select("SELECT COUNT(DISTINCT u.id) FROM sys_user u LEFT JOIN sys_user_role ur ON ur.user_id = u.id LEFT JOIN sys_role r ON r.id = ur.role_id WHERE r.code = #{roleCode}")
    long countByRoleCode(@Param("roleCode") String roleCode);

    @Select("SELECT u.id FROM sys_user u LEFT JOIN sys_user_role ur ON ur.user_id = u.id LEFT JOIN sys_role r ON r.id = ur.role_id WHERE r.code = #{roleCode}")
    List<Long> selectUserIdsByRoleCode(@Param("roleCode") String roleCode);

    @Select("SELECT u.id FROM sys_user u")
    List<Long> selectAllUserIds();
}
