package com.med.module.metric.support;

import com.med.common.BizException;
import com.med.common.ResultCode;
import com.med.module.patient.mapper.PatientMapper;
import com.med.module.patient.vo.AccessGrantVO;
import com.med.module.patient.vo.PatientVO;
import com.med.security.LoginUser;
import com.med.security.UserContext;
import org.springframework.stereotype.Component;

/**
 * 患者数据范围校验：医生/护士只能访问本团队患者，管理员不受限。
 * 指标与预警模块共用，避免各写一套越权判断。
 */
@Component
public class PatientScope {

    private static final String ROLE_ADMIN = "ADMIN";

    private final PatientMapper patientMapper;

    public PatientScope(PatientMapper patientMapper) {
        this.patientMapper = patientMapper;
    }

    public PatientVO require(Long patientId) {
        if (patientId == null) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "患者不能为空");
        }
        PatientVO patient = patientMapper.selectById(patientId);
        if (patient == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "患者档案不存在");
        }
        LoginUser user = UserContext.require();
        if (!isAdmin(user) && !eq(user.team(), patient.getDoctorTeam())) {
            AccessGrantVO grant = patientMapper.selectValidGrant(patientId, user.id());
            if (grant == null) {
                throw new BizException(ResultCode.FORBIDDEN.code(),
                        "跨团队访问需患者授权：患者属「" + patient.getDoctorTeam()
                                + "」，你属「" + user.team() + "」，请先在健康档案申请授权");
            }
        }
        return patient;
    }

    /** 当前用户的团队过滤条件；管理员返回 null，查询全部。 */
    public String teamFilter() {
        LoginUser user = UserContext.require();
        return isAdmin(user) ? null : user.team();
    }

    public boolean isAdmin(LoginUser user) {
        return user != null && ROLE_ADMIN.equalsIgnoreCase(user.role());
    }

    private boolean eq(String a, String b) {
        return a != null && a.equals(b);
    }
}
