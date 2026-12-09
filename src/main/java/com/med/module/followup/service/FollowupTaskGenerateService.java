package com.med.module.followup.service;

import com.med.common.BizException;
import com.med.common.ResultCode;
import com.med.module.followup.mapper.FollowupTaskMapper;
import com.med.module.followup.vo.TaskGenerateResultVO;
import com.med.security.LoginUser;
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

    public FollowupTaskGenerateService(FollowupTaskMapper taskMapper) {
        this.taskMapper = taskMapper;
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
