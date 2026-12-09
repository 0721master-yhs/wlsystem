package com.med.module.followup.service;

import com.med.common.PageResult;
import com.med.module.followup.mapper.FollowupTaskMapper;
import com.med.module.followup.vo.TaskSummaryVO;
import com.med.module.followup.vo.TaskVO;
import com.med.security.LoginUser;
import com.med.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * 随访任务清单（F4-01）：医生和护士按日查看待随访任务，
 * 按到期时间升序、风险等级降序排序，逾期任务带「逾期 N 天」标识。
 * 口径与 F3-02 一致：管理员看全部，其他角色按所属团队过滤。
 */
@Service
public class FollowupTaskService {

    private static final String LEVEL_ADMIN = "ADMIN";
    private static final Set<String> STATUSES = Set.of("待执行", "已完成");
    private static final Set<String> RISK_LEVELS = Set.of("低危", "中危", "高危", "极高危");

    private final FollowupTaskMapper taskMapper;

    public FollowupTaskService(FollowupTaskMapper taskMapper) {
        this.taskMapper = taskMapper;
    }

    public PageResult<TaskVO> tasks(LocalDate date, String status, Boolean overdue,
                                    String riskLevel, String way, Long executorId, String keyword,
                                    Integer page, Integer size) {
        if (StringUtils.hasText(status) && !STATUSES.contains(status)) {
            throw new com.med.common.BizException(com.med.common.ResultCode.PARAM_ERROR.code(), "任务状态筛选值不合法");
        }
        if (StringUtils.hasText(riskLevel) && !RISK_LEVELS.contains(riskLevel)) {
            throw new com.med.common.BizException(com.med.common.ResultCode.PARAM_ERROR.code(), "风险分层筛选值不合法");
        }
        LoginUser user = UserContext.require();
        String team = LEVEL_ADMIN.equalsIgnoreCase(user.role()) ? null : user.team();
        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? 10 : Math.min(size, 100);
        List<TaskVO> list = taskMapper.selectTaskPage(
                team, date, trimToNull(status), overdue, trimToNull(riskLevel),
                trimToNull(way), executorId, trimToNull(keyword), (p - 1) * s, s);
        long total = taskMapper.countTaskPage(
                team, date, trimToNull(status), overdue, trimToNull(riskLevel),
                trimToNull(way), executorId, trimToNull(keyword));
        return PageResult.of(total, p, s, list);
    }

    public TaskSummaryVO summary() {
        LoginUser user = UserContext.require();
        String team = LEVEL_ADMIN.equalsIgnoreCase(user.role()) ? null : user.team();
        TaskSummaryVO vo = new TaskSummaryVO();
        vo.setPending(taskMapper.countPending(team));
        vo.setTodayDue(taskMapper.countTodayDue(team));
        vo.setOverdue(taskMapper.countOverdue(team));
        vo.setFinishedThisMonth(taskMapper.countFinishedThisMonth(team));
        vo.setPendingReview(0);
        return vo;
    }

    private String trimToNull(String v) {
        return StringUtils.hasText(v) ? v.trim() : null;
    }
}
