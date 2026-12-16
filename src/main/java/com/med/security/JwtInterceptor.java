package com.med.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.med.common.ApiResponse;
import com.med.common.ResultCode;
import com.med.module.system.entity.SysUser;
import com.med.module.system.mapper.SysUserMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * 校验 Authorization: Bearer &lt;token&gt;，放行登录与文档相关路径。
 *
 * <p>token 只证明“当初登录过”。用户可能已经被停用、改了角色或团队，
 * 所以每次请求都按 token 里的用户 id 查一次库：账号不存在或已停用 → 401；
 * 角色/团队以库里当前值为准，旧 token 不会带着过期的权限继续用。</p>
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;
    private final SysUserMapper userMapper;

    public JwtInterceptor(JwtUtil jwtUtil, ObjectMapper objectMapper, SysUserMapper userMapper) {
        this.jwtUtil = jwtUtil;
        this.objectMapper = objectMapper;
        this.userMapper = userMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            writeUnauthorized(response);
            return false;
        }
        try {
            LoginUser claimUser = jwtUtil.parse(header.substring(7));
            SysUser dbUser = userMapper.findById(claimUser.id());
            if (dbUser == null || dbUser.getStatus() == null || dbUser.getStatus() != 1) {
                writeUnauthorized(response);
                return false;
            }
            UserContext.set(new LoginUser(dbUser.getId(), dbUser.getUsername(),
                    dbUser.getRealName(), dbUser.getRoleCode(), dbUser.getTeamName()));
            return true;
        } catch (Exception ex) {
            writeUnauthorized(response);
            return false;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }

    private void writeUnauthorized(HttpServletResponse response) throws Exception {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(
                ApiResponse.fail(ResultCode.UNAUTHORIZED)));
    }
}
