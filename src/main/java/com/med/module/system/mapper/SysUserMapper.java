package com.med.module.system.mapper;

import com.med.module.system.dto.UserQuery;
import com.med.module.system.entity.SysUser;
import com.med.module.system.vo.SysUserVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 系统用户 Mapper。业务模块的 Mapper 放到各自 module 下的 mapper 包，XML 放 resources/mapper。
 */
@Mapper
public interface SysUserMapper {

    String VO_COLUMNS = "id, username, real_name AS realName, role_code AS roleCode, "
            + "team_name AS teamName, status, created_at AS createdAt ";

    String LIST_WHERE = "<where>"
            + "<if test=\"q.keyword != null and q.keyword != ''\">"
            + " AND (username LIKE CONCAT('%', #{q.keyword}, '%') ESCAPE '!' OR real_name LIKE CONCAT('%', #{q.keyword}, '%') ESCAPE '!')"
            + "</if>"
            + "<if test=\"q.roleCode != null and q.roleCode != ''\"> AND role_code = #{q.roleCode}</if>"
            + "<if test=\"q.status != null\"> AND status = #{q.status}</if>"
            + "</where>";

    @Select("SELECT id, username, password, real_name AS realName, role_code AS roleCode, "
            + "team_name AS teamName, status, created_at AS createdAt "
            + "FROM sys_user WHERE username = #{username} LIMIT 1")
    SysUser findByUsername(@Param("username") String username);

    @Select("SELECT id, username, password, real_name AS realName, role_code AS roleCode, "
            + "team_name AS teamName, status, created_at AS createdAt "
            + "FROM sys_user WHERE id = #{id}")
    SysUser findById(@Param("id") Long id);

    @Select("SELECT COUNT(1) FROM sys_user")
    long countAll();

    @Select("SELECT COUNT(1) FROM sys_user WHERE username = #{username}")
    long countByUsername(@Param("username") String username);

    @Select("SELECT COUNT(1) FROM sys_user WHERE role_code = 'ADMIN' AND status = 1")
    long countEnabledAdmin();

    @Select("<script>SELECT " + VO_COLUMNS + "FROM sys_user " + LIST_WHERE
            + " ORDER BY id LIMIT #{q.offset}, #{q.size}</script>")
    List<SysUserVO> selectList(@Param("q") UserQuery q);

    @Select("<script>SELECT COUNT(1) FROM sys_user " + LIST_WHERE + "</script>")
    long countList(@Param("q") UserQuery q);

    @Insert("INSERT INTO sys_user(username, password, real_name, role_code, team_name, status) "
            + "VALUES(#{username}, #{password}, #{realName}, #{roleCode}, #{teamName}, 1)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(SysUser user);

    @Update("UPDATE sys_user SET real_name = #{realName}, role_code = #{roleCode}, "
            + "team_name = #{teamName} WHERE id = #{id}")
    int updateProfile(@Param("id") Long id,
                      @Param("realName") String realName,
                      @Param("roleCode") String roleCode,
                      @Param("teamName") String teamName);

    @Update("UPDATE sys_user SET status = #{status} WHERE id = #{id}")
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    @Update("UPDATE sys_user SET password = #{password} WHERE id = #{id}")
    int updatePassword(@Param("id") Long id, @Param("password") String password);
}
