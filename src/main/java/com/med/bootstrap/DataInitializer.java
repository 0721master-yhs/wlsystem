package com.med.bootstrap;

import com.med.module.system.entity.SysUser;
import com.med.module.system.mapper.SysUserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 首次启动时写入演示账号（admin / 123456）。
 * 仅在 sys_user 为空时执行；数据库不可用时只打印警告，不影响服务启动。
 */
@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final SysUserMapper userMapper;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public DataInitializer(SysUserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            if (userMapper.countAll() == 0) {
                insert("admin", "系统管理员", "ADMIN", "管理组");
                insert("huangdeliang", "黄德亮", "DOCTOR", "三团队");
                insert("tangxin", "唐鑫", "NURSE", "三团队");
                insert("yangtao", "杨涛", "NURSE", "二团队");
                insert("jiangqiyang", "蒋齐洋", "ADMIN", "管理组");
                insert("ph", "公卫演示", "PH", "公卫科");
                log.info("已初始化 6 个演示账号，默认密码 123456");
                return;
            }
            // 老库补齐公卫（PH）演示账号：之前种子里没有 PH，权限表里的 PH 角色没法演示
            if (userMapper.findByUsername("ph") == null) {
                insert("ph", "公卫演示", "PH", "公卫科");
                log.info("已补齐公卫（PH）演示账号 ph，默认密码 123456");
            }
        } catch (Exception ex) {
            log.warn("初始化演示账号失败（可能是数据库未启动）：{}", ex.getMessage());
        }
    }

    private void insert(String username, String realName, String roleCode, String team) {
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(encoder.encode("123456"));
        user.setRealName(realName);
        user.setRoleCode(roleCode);
        user.setTeamName(team);
        userMapper.insert(user);
    }
}
