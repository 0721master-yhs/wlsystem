package com.med.module.system.service;

import com.med.common.BizException;
import com.med.common.PageResult;
import com.med.common.ResultCode;
import com.med.common.SqlLike;
import com.med.module.system.dto.UserQuery;
import com.med.module.system.dto.UserSaveRequest;
import com.med.module.system.entity.SysUser;
import com.med.module.system.mapper.SysUserMapper;
import com.med.module.system.vo.SysUserVO;
import com.med.security.LoginUser;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 用户与角色维护（F1-06 的 RBAC 部分）。
 *
 * <p>只做「谁能登录、以什么角色登录」，不涉及患者数据权限——数据范围由 DataScopes 在业务查询里控制。
 * 几条硬约束：</p>
 * <ul>
 *   <li>账号是登录凭据，建好不可改；</li>
 *   <li>不能停用当前登录的账号（会把自己锁在外面）；</li>
 *   <li>系统至少要保留一个启用状态的管理员（否则没人能再进管理端）；</li>
 *   <li>任何接口都不返回密码，只返回是否启用。</li>
 * </ul>
 */
@Service
public class SysUserService {

    private static final Set<String> ROLES = Set.of("ADMIN", "DOCTOR", "NURSE", "PH");

    private static final Map<String, String> ROLE_LABELS = new LinkedHashMap<>();

    static {
        ROLE_LABELS.put("ADMIN", "管理员");
        ROLE_LABELS.put("DOCTOR", "家庭医生");
        ROLE_LABELS.put("NURSE", "护士");
        ROLE_LABELS.put("PH", "公卫人员");
    }

    private final SysUserMapper userMapper;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public SysUserService(SysUserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public PageResult<SysUserVO> page(UserQuery q) {
        q.setPage(q.pageSafe());
        q.setSize(q.sizeSafe());
        if (q.getRoleCode() != null) {
            q.setRoleCode(q.getRoleCode().trim().toUpperCase(Locale.ROOT));
        }
        if (q.getKeyword() != null) {
            // 用户输入的 % _ 当普通字符匹配（SQL 里写了 ESCAPE '!'）
            q.setKeyword(SqlLike.escape(q.getKeyword().trim()));
        }
        long total = userMapper.countList(q);
        List<SysUserVO> list = total == 0 ? List.of() : userMapper.selectList(q);
        list.forEach(this::fillRoleLabel);
        return PageResult.of(total, q.pageSafe(), q.sizeSafe(), list);
    }

    public SysUserVO create(UserSaveRequest req) {
        String username = requireUsername(req.getUsername());
        if (userMapper.countByUsername(username) > 0) {
            throw new BizException(ResultCode.BIZ_ERROR.code(), "账号「" + username + "」已存在");
        }
        String role = normalizeRole(req.getRoleCode());
        String password = requirePassword(req.getPassword());
        String team = normalizeTeam(role, req.getTeamName());

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(encoder.encode(password));
        user.setRealName(req.getRealName().trim());
        user.setRoleCode(role);
        user.setTeamName(team);
        userMapper.insert(user);
        return toVO(userMapper.findById(user.getId()));
    }

    public SysUserVO update(Long id, UserSaveRequest req, LoginUser operator) {
        SysUser old = requireUser(id);
        String role = normalizeRole(req.getRoleCode());
        String team = normalizeTeam(role, req.getTeamName());

        boolean wasEnabledAdmin = "ADMIN".equals(old.getRoleCode()) && old.getStatus() != null && old.getStatus() == 1;
        if (wasEnabledAdmin && !"ADMIN".equals(role) && userMapper.countEnabledAdmin() <= 1) {
            throw new BizException(ResultCode.PARAM_ERROR.code(),
                    "系统至少要保留一个启用状态的管理员，不能把最后一个管理员改成其他角色");
        }
        userMapper.updateProfile(id, req.getRealName().trim(), role, team);
        return toVO(userMapper.findById(id));
    }

    public SysUserVO changeStatus(Long id, Integer status, LoginUser operator) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "状态只能是 0（停用）或 1（启用）");
        }
        SysUser user = requireUser(id);
        if (status == 0 && operator != null && id.equals(operator.id())) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "不能停用当前登录的账号，请换一个管理员操作");
        }
        boolean wasEnabledAdmin = "ADMIN".equals(user.getRoleCode()) && user.getStatus() != null && user.getStatus() == 1;
        if (status == 0 && wasEnabledAdmin && userMapper.countEnabledAdmin() <= 1) {
            throw new BizException(ResultCode.PARAM_ERROR.code(),
                    "系统至少要保留一个启用状态的管理员，不能停用最后一个管理员");
        }
        userMapper.updateStatus(id, status);
        return toVO(userMapper.findById(id));
    }

    public void resetPassword(Long id, String newPassword) {
        requireUser(id);
        userMapper.updatePassword(id, encoder.encode(requirePassword(newPassword)));
    }

    // ---------------------------------------------------------------- 内部

    private SysUser requireUser(Long id) {
        SysUser user = userMapper.findById(id);
        if (user == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "用户不存在");
        }
        return user;
    }

    private String requireUsername(String raw) {
        String username = raw == null ? "" : raw.trim();
        if (!username.matches("^[A-Za-z][A-Za-z0-9_]{2,19}$")) {
            throw new BizException(ResultCode.PARAM_ERROR.code(),
                    "账号需以字母开头，3~20 位字母、数字或下划线");
        }
        return username;
    }

    private String requirePassword(String raw) {
        String password = raw == null ? "" : raw;
        if (password.length() < 6 || password.length() > 32) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "密码长度需在 6～32 之间");
        }
        return password;
    }

    private String normalizeRole(String raw) {
        String role = raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
        if (!ROLES.contains(role)) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "角色只能是 ADMIN / DOCTOR / NURSE / PH");
        }
        return role;
    }

    private String normalizeTeam(String role, String raw) {
        String team = raw == null ? "" : raw.trim();
        if (team.isEmpty()) {
            if (!"ADMIN".equals(role)) {
                throw new BizException(ResultCode.PARAM_ERROR.code(), "医生、护士、公卫人员必须指定所属团队");
            }
            return null;
        }
        return team;
    }

    private SysUserVO toVO(SysUser user) {
        SysUserVO vo = new SysUserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setRoleCode(user.getRoleCode());
        vo.setTeamName(user.getTeamName());
        vo.setStatus(user.getStatus());
        vo.setCreatedAt(user.getCreatedAt());
        fillRoleLabel(vo);
        return vo;
    }

    private void fillRoleLabel(SysUserVO vo) {
        vo.setRoleLabel(ROLE_LABELS.getOrDefault(vo.getRoleCode(), vo.getRoleCode()));
    }
}
