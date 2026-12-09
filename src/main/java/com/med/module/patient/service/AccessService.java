package com.med.module.patient.service;

import com.med.common.BizException;
import com.med.common.ResultCode;
import com.med.module.patient.dto.CreateAccessGrantRequest;
import com.med.module.patient.mapper.PatientMapper;
import com.med.module.patient.vo.AccessCheckVO;
import com.med.module.patient.vo.AccessGrantVO;
import com.med.module.patient.vo.AccessLogVO;
import com.med.module.patient.vo.PatientVO;
import com.med.security.LoginUser;
import com.med.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 档案调阅与授权（F1-05）。
 *
 * <p>规则：</p>
 * <ul>
 *   <li>管理员（ADMIN）可调阅全部档案，记录类型为「管理员」</li>
 *   <li>与患者签约医生同团队：直接可调阅，记录类型为「团队内」</li>
 *   <li>跨团队：必须存在本人对该患者、且未过期的授权，记录类型为「跨团队授权」，并记录用途</li>
 *   <li>跨团队且无授权：拒绝（403），不写调阅记录（只记在业务异常日志里）</li>
 * </ul>
 */
@Service
public class AccessService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int DEFAULT_HOURS = 24;
    private static final String ROLE_ADMIN = "ADMIN";
    private static final String TYPE_SAME_TEAM = "团队内";
    private static final String TYPE_GRANTED = "跨团队授权";
    private static final String TYPE_ADMIN = "管理员";

    private final PatientMapper patientMapper;

    public AccessService(PatientMapper patientMapper) {
        this.patientMapper = patientMapper;
    }

    /** 检查当前用户能否调阅该档案，不写日志 */
    public AccessCheckVO check(Long patientId) {
        PatientVO patient = patientMapper.selectById(patientId);
        if (patient == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "档案不存在或已删除");
        }
        LoginUser user = UserContext.require();

        AccessCheckVO vo = new AccessCheckVO();
        vo.setPatientTeam(patient.getDoctorTeam());
        vo.setUserTeam(user.team());
        boolean admin = ROLE_ADMIN.equalsIgnoreCase(user.role());
        boolean sameTeam = patient.getDoctorTeam() != null && patient.getDoctorTeam().equals(user.team());
        AccessGrantVO grant = patientMapper.selectValidGrant(patientId, user.id());

        vo.setAdmin(admin);
        vo.setSameTeam(sameTeam);
        vo.setGranted(grant != null);

        if (admin) {
            vo.setCanAccess(true);
            vo.setReason("管理员可调阅全部档案");
        } else if (sameTeam) {
            vo.setCanAccess(true);
            vo.setReason("与患者同属「" + patient.getDoctorTeam() + "」，可直接调阅");
        } else if (grant != null) {
            vo.setCanAccess(true);
            vo.setReason("存在有效授权，用途：" + grant.getPurpose());
            vo.setGrantExpireAt(grant.getExpireAt() == null ? null : grant.getExpireAt().format(FMT));
            vo.setGrantPurpose(grant.getPurpose());
        } else {
            vo.setCanAccess(false);
            vo.setReason("跨团队调阅需患者授权：患者属「" + patient.getDoctorTeam()
                    + "」，你属「" + user.team() + "」，请先申请授权");
        }
        return vo;
    }

    /** 只做数据范围校验、不记调阅日志：子资源读写（病种、分层、家属等）先过这一关 */
    public void requireAccess(Long patientId) {
        AccessCheckVO vo = check(patientId);
        if (!Boolean.TRUE.equals(vo.getCanAccess())) {
            throw new BizException(ResultCode.FORBIDDEN.code(), vo.getReason());
        }
    }

    /** 校验并写调阅记录（在查看详情时调用） */
    @Transactional
    public AccessCheckVO checkAndLog(Long patientId) {
        AccessCheckVO vo = check(patientId);
        if (!Boolean.TRUE.equals(vo.getCanAccess())) {
            throw new BizException(ResultCode.FORBIDDEN.code(), vo.getReason());
        }
        LoginUser user = UserContext.require();
        String type = Boolean.TRUE.equals(vo.getAdmin()) ? TYPE_ADMIN
                : Boolean.TRUE.equals(vo.getSameTeam()) ? TYPE_SAME_TEAM
                : TYPE_GRANTED;
        patientMapper.insertAccessLog(patientId, user.id(), user.name(),
                user.role(), user.team(), type, vo.getGrantPurpose());
        return vo;
    }

    /** 登记跨团队调阅授权（本人申请） */
    @Transactional
    public AccessGrantVO grant(Long patientId, CreateAccessGrantRequest req) {
        PatientVO patient = patientMapper.selectById(patientId);
        if (patient == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "档案不存在或已删除");
        }
        LoginUser user = UserContext.require();
        if (patient.getDoctorTeam() != null && patient.getDoctorTeam().equals(user.team())) {
            throw new BizException(ResultCode.PARAM_ERROR.code(),
                    "你与患者同属一个团队，无需跨团队授权");
        }
        int hours = req.getHours() == null ? DEFAULT_HOURS : req.getHours();
        LocalDateTime expireAt = LocalDateTime.now().plusHours(hours);
        patientMapper.insertGrant(patientId, user.id(), user.name(), req.getPurpose().trim(), expireAt);

        List<AccessGrantVO> grants = listGrants(patientId);
        return grants.isEmpty() ? null : grants.get(0);
    }

    /** 授权列表（含是否过期） */
    public List<AccessGrantVO> listGrants(Long patientId) {
        List<AccessGrantVO> list = patientMapper.selectGrants(patientId);
        LocalDateTime now = LocalDateTime.now();
        list.forEach(g -> g.setValid(g.getExpireAt() != null && g.getExpireAt().isAfter(now)));
        return list;
    }

    /** 调阅记录 */
    public List<AccessLogVO> logs(Long patientId) {
        return patientMapper.selectAccessLogs(patientId);
    }
}
