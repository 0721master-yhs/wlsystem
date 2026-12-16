package com.med.module.followup.service;

import com.med.common.BizException;
import com.med.common.ResultCode;
import com.med.module.followup.mapper.FollowupTaskMapper;
import com.med.module.followup.vo.FollowupInitiateVO;
import com.med.module.followup.vo.TaskGenerateResultVO;
import com.med.security.LoginUser;
import com.med.security.PatientScopeGuard;
import com.med.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 随访任务生成（F4 与 F3-02 的衔接）。
 *
 * <p>背景：F4-01 只负责列出任务，但没有任何入口把「随访计划」变成「随访任务」，
 * 导致任务清单永远是空的。本服务按计划的下次随访日期批量生成任务：</p>
 * <ul>
 *   <li>只处理「执行中」计划且患者在管；</li>
 *   <li>计划日期 &lt;= 今天 + days（默认 0，即只生成今天及已逾期的）；</li>
 *   <li>同一计划 + 同一计划日期只生成一次（幂等）；</li>
 *   <li>非管理员只处理本团队。</li>
 * </ul>
 */
@Service
public class FollowupTaskGenerateService {

    private final FollowupTaskMapper taskMapper;
    private final PatientScopeGuard patientScopeGuard;

    public FollowupTaskGenerateService(FollowupTaskMapper taskMapper,
                                       PatientScopeGuard patientScopeGuard) {
        this.taskMapper = taskMapper;
        this.patientScopeGuard = patientScopeGuard;
    }

    /**
     * 为患者发起随访：取其执行中计划中最早到期的一条，生成一条「今天」的待执行任务；
     * 若该计划已有待执行任务则直接返回该任务（不重复生成）。
     */
    @Transactional
    public FollowupInitiateVO initiate(Long patientId) {
        if (patientId == null) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "请先选择患者");
        }
        patientScopeGuard.assertAccessible(patientId);
        LoginUser user = UserContext.require();

        Map<String, Object> plan = taskMapper.selectPatientActivePlan(patientId);
        if (plan == null) {
            throw new BizException(ResultCode.BIZ_ERROR.code(),
                    "该患者没有执行中的随访计划，请先在「随访计划」中生成年度计划");
        }
        Long planId = ((Number) plan.get("planId")).longValue();

        FollowupInitiateVO vo = new FollowupInitiateVO();
        vo.setPatientId(patientId);
        vo.setPlanId(planId);

        Map<String, Object> pending = taskMapper.selectPendingTaskForPlan(planId);
        if (pending != null) {
            vo.setTaskId(((Number) pending.get("id")).longValue());
            vo.setCreated(false);
            vo.setMessage("该患者已有待执行的随访任务，已为你定位到任务列表");
            return vo;
        }

        Long executorId = plan.get("doctorId") == null
                ? user.id() : ((Number) plan.get("doctorId")).longValue();
        String riskLevel = plan.get("riskLevel") == null ? "低危" : String.valueOf(plan.get("riskLevel"));
        LocalDate today = LocalDate.now();
        taskMapper.insertGeneratedTask(planId, today, executorId, riskLevel);
        Long taskId = taskMapper.selectTaskIdByPlanDate(planId, today);
        vo.setTaskId(taskId);
        vo.setCreated(true);
        vo.setMessage("已为患者发起随访，生成今日待执行任务，请前往随访任务页执行");
        return vo;
    }

    @Transactional
    public TaskGenerateResultVO generate(Integer days) {
        int ahead = days == null ? 0 : Math.min(Math.max(days, 0), 30);
        LoginUser user = UserContext.require();
        boolean admin = "ADMIN".equalsIgnoreCase(user.role());
        String team = admin ? null : user.team();
        if (!admin && (team == null || team.isBlank())) {
            throw new BizException(ResultCode.FORBIDDEN.code(), "当前账号未分配团队，无法生成随访任务");
        }

        LocalDate limit = LocalDate.now().plusDays(ahead);
        List<Map<String, Object>> plans = taskMapper.selectPlansForTask(limit, team);

        TaskGenerateResultVO result = new TaskGenerateResultVO();
        result.setScanned(plans.size());
        int created = 0;
        int skipped = 0;
        for (Map<String, Object> row : plans) {
            Long planId = ((Number) row.get("planId")).longValue();
            Object planDateObj = row.get("planDate");
            LocalDate planDate = planDateObj instanceof java.sql.Date d ? d.toLocalDate()
                    : (LocalDate) planDateObj;
            if (taskMapper.existsTask(planId, planDate) > 0) {
                skipped++;
                continue;
            }
            Long executorId = row.get("doctorId") == null
                    ? user.id() : ((Number) row.get("doctorId")).longValue();
            String riskLevel = row.get("riskLevel") == null ? "低危" : String.valueOf(row.get("riskLevel"));
            taskMapper.insertGeneratedTask(planId, planDate, executorId, riskLevel);
            created++;
        }
        result.setCreated(created);
        result.setSkipped(skipped);
        result.setMessage(String.format("扫描 %d 条到期计划，新增 %d 条任务，跳过 %d 条（已存在）",
                result.getScanned(), created, skipped));
        return result;
    }
}
