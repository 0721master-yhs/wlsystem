package com.med.module.system.mapper;

import com.med.module.system.entity.SysUser;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 系统用户 Mapper。业务模块的 Mapper 放到各自 module 下的 mapper 包，XML 放 resources/mapper。
 */
@Mapper
public interface SysUserMapper {

    @Select("SELECT id, username, password, real_name AS realName, role_code AS roleCode, "
            + "team_name AS teamName, status, created_at AS createdAt "
            + "FROM sys_user WHERE username = #{username} LIMIT 1")
    SysUser findByUsername(@Param("username") String username);

    @Select("SELECT COUNT(1) FROM sys_user")
    long countAll();

    @Insert("INSERT INTO sys_user(username, password, real_name, role_code, team_name, status) "
            + "VALUES(#{username}, #{password}, #{realName}, #{roleCode}, #{teamName}, 1)")
    int insert(SysUser user);
}
