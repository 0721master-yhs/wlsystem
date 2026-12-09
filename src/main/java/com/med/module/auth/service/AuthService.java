package com.med.module.auth.service;

import com.med.common.BizException;
import com.med.common.ResultCode;
import com.med.module.auth.dto.LoginRequest;
import com.med.module.auth.vo.LoginVO;
import com.med.module.auth.vo.UserVO;
import com.med.module.system.entity.SysUser;
import com.med.module.system.mapper.SysUserMapper;
import com.med.security.JwtUtil;
import com.med.security.LoginUser;
import com.med.security.RolePermissions;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 登录与用户信息。
 */
@Service
public class AuthService {

    private final SysUserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(SysUserMapper userMapper, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.jwtUtil = jwtUtil;
    }

    public LoginVO login(LoginRequest req) {
        SysUser user;
        try {
            user = userMapper.findByUsername(req.getUsername());
        } catch (Exception ex) {
            throw new BizException(ResultCode.SYSTEM_ERROR.code(),
                    "数据库连接失败，请先执行 docker compose up -d 启动 MySQL");
        }
        if (user == null || user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(ResultCode.BIZ_ERROR.code(), "账号不存在或已停用");
        }
        if (!encoder.matches(req.getPassword(), user.getPassword())) {
            throw new BizException(ResultCode.BIZ_ERROR.code(), "账号或密码错误");
        }
        LoginUser loginUser = new LoginUser(user.getId(), user.getUsername(),
                user.getRealName(), user.getRoleCode(), user.getTeamName());
        String token = jwtUtil.generate(loginUser);
        return new LoginVO(token, "Bearer", jwtUtil.expireSeconds(),
                new UserVO(user.getId(), user.getUsername(), user.getRealName(),
                        user.getRoleCode(), user.getTeamName(),
                        RolePermissions.of(user.getRoleCode())));
    }

    public UserVO toVO(LoginUser user) {
        return new UserVO(user.id(), user.username(), user.name(), user.role(), user.team(),
                RolePermissions.of(user.role()));
    }
}
