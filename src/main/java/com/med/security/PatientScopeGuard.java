package com.med.security;

import com.med.common.BizException;
import com.med.common.ResultCode;
import com.med.module.patient.mapper.PatientMapper;
import com.med.module.patient.vo.PatientVO;
import org.springframework.stereotype.Component;

/**
 * 患者数据范围校验（F1-06 授权模型落地工具，供各业务模块复用）。
 *
 * <p>背景：F5 用药模块最初没有做团队范围校验，护士可跨团队查看/写入其他团队患者的用药。
 * 这里把「管理员/公卫看全部、医生/护士只看本团队」的规则收敛成一个组件，
 * 写操作调用 {@link #assertAccessible(Long)}，列表查询调用 {@link #teamFilter()}。</p>
 */
@Component
public class PatientScopeGuard {

    private final PatientMapper patientMapper;

    public PatientScopeGuard(PatientMapper patientMapper) {
        this.patientMapper = patientMapper;
    }

    /**
     * 校验当前用户能否操作该患者，不能则抛出 40300。
     */
    public void assertAccessible(Long patientId) {
        LoginUser user = UserContext.require();
        DataScope scope = DataScopes.of(user);
        if (scope == DataScope.ALL) {
            return;
        }
        if (patientId == null) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "请先选择患者");
        }
        PatientVO patient = patientMapper.selectById(patientId);
        if (patient == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "患者不存在或已删除");
        }
        if (scope != DataScope.TEAM) {
            throw new BizException(ResultCode.FORBIDDEN.code(), "当前账号未分配数据范围，无法访问患者数据");
        }
        String team = user.team();
        if (team == null || team.isBlank() || !team.equals(patient.getDoctorTeam())) {
            throw new BizException(ResultCode.FORBIDDEN.code(),
                    "只能操作本团队患者：该患者属「" + patient.getDoctorTeam() + "」，你属「" + team + "」");
        }
    }

    /**
     * 列表查询的团队过滤值：{@code null} 表示不过滤（管理员/公卫），否则为当前用户团队。
     */
    public String teamFilter() {
        LoginUser user = UserContext.require();
        DataScope scope = DataScopes.of(user);
        if (scope == DataScope.ALL) {
            return null;
        }
        if (scope == DataScope.TEAM && user.team() != null && !user.team().isBlank()) {
            return user.team();
        }
        throw new BizException(ResultCode.FORBIDDEN.code(), "当前账号未分配数据范围，无法查询业务数据");
    }
}
