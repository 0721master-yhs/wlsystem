package com.med.module.followup.service;

import com.med.common.BizException;
import com.med.common.PageResult;
import com.med.common.ResultCode;
import com.med.module.followup.dto.RecordReviewRequest;
import com.med.module.followup.mapper.FollowupTaskMapper;
import com.med.module.followup.vo.RecordReviewVO;
import com.med.module.followup.vo.TaskSummaryVO;
import com.med.module.followup.vo.TaskVO;
import com.med.security.DataScope;
import com.med.security.DataScopes;
import com.med.security.LoginUser;
import com.med.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * 随访任务清单（F4-01）与随访记录复核（F4-05）。
 * 清单：按到期时间升序、风险等级降序排序，逾期任务带「逾期 N 天」标识。
 * 复核：家庭医生抽查记录，完整率展示，通过/退回修改并留复核意见。
 * 口径与 F3-02 一致：管理员看全部，其他角色按所属团队过滤。
 */
@Service
public class FollowupTaskService {

    private static final String LEVEL_ADMIN = "ADMIN";
    private static final Set<String> STATUSES = Set.of("待执行", "已完成");
    private static final Set<String> RISK_LEVELS = Set.of("低危", "中危", "高危", "极高危");
    private static final Set<String> REVIEW_STATUSES = Set.of("通过", "退回修改");

    private final FollowupTaskMapper taskMapper;

    public FollowupTaskService(FollowupTaskMapper taskMapper) {
        this.taskMapper = taskMapper;
    }

    public PageResult<TaskVO> tasks(LocalDate date, String status, Boolean overdue,
                                    String riskLevel, String way, Long executorId, Boolean mine,
                                    String keyword, Integer page, Integer size) {
        if (StringUtils.hasText(status) && !STATUSES.contains(status)) {
            throw new com.med.common.BizException(com.med.common.ResultCode.PARAM_ERROR.code(), "任务状态筛选值不合法");
        }
        if (StringUtils.hasText(riskLevel) && !RISK_LEVELS.contains(riskLevel)) {
            throw new com.med.common.BizException(com.med.common.ResultCode.PARAM_ERROR.code(), "风险分层筛选值不合法");
        }
        LoginUser user = UserContext.require();
        String team = LEVEL_ADMIN.equalsIgnoreCase(user.role()) ? null : user.team();
        Long executor = resolveExecutor(mine, user, executorId);
        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? 10 : Math.min(size, 100);
        List<TaskVO> list = taskMapper.selectTaskPage(
                team, date, trimToNull(status), overdue, trimToNull(riskLevel),
                trimToNull(way), executor, trimToNull(keyword), (p - 1) * s, s);
        long total = taskMapper.countTaskPage(
                team, date, trimToNull(status), overdue, trimToNull(riskLevel),
                trimToNull(way), executor, trimToNull(keyword));
        return PageResult.of(total, p, s, list);
    }

    public TaskSummaryVO summary(Boolean mine) {
        LoginUser user = UserContext.require();
        String team = LEVEL_ADMIN.equalsIgnoreCase(user.role()) ? null : user.team();
        Long executor = resolveExecutor(mine, user, null);
        TaskSummaryVO vo = new TaskSummaryVO();
        vo.setPending(taskMapper.countPending(team, executor));
        vo.setTodayDue(taskMapper.countTodayDue(team, executor));
        vo.setOverdue(taskMapper.countOverdue(team, executor));
        vo.setFinishedThisMonth(taskMapper.countFinishedThisMonth(team, executor));
        vo.setPendingReview(0);
        return vo;
    }

    /**
     * 「本人」数据范围（F1-06 数据范围的第三层）：显式要求只看我的，或角色范围本身就是 SELF 时，
     * 执行人强制为当前用户，忽略客户端传来的 executorId，避免拿别人的 id 查看他人任务。
     */
    private Long resolveExecutor(Boolean mine, LoginUser user, Long executorId) {
        boolean selfOnly = Boolean.TRUE.equals(mine) || DataScopes.of(user) == DataScope.SELF;
        return selfOnly ? user.id() : executorId;
    }

    // ---------------- F4-05 记录复核 ----------------

    /** 复核列表：近 30 天随访记录 + 完整率 + 最新复核状态（护士可看退回意见待办） */
    public List<RecordReviewVO> reviewList() {
        LoginUser user = UserContext.require();
        String team = LEVEL_ADMIN.equalsIgnoreCase(user.role()) ? null : user.team();
        return taskMapper.selectReviewList(team);
    }

    /** 复核：通过 / 退回修改（退回须填意见，TC-F4-06），每次复核留痕 */
    public RecordReviewVO review(Long recordId, RecordReviewRequest req) {
        if (!REVIEW_STATUSES.contains(req.getReviewStatus())) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "复核结论仅支持：通过/退回修改");
        }
        if ("退回修改".equals(req.getReviewStatus()) && !StringUtils.hasText(req.getReviewNote())) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "退回修改必须填写复核意见");
        }
        if (taskMapper.countRecord(recordId) == 0) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "随访记录不存在");
        }
        LoginUser user = UserContext.require();
        taskMapper.insertReview(recordId, user.id(), req.getReviewStatus(),
                StringUtils.hasText(req.getReviewNote()) ? req.getReviewNote().trim() : null);
        return taskMapper.selectReviewList(null).stream()
                .filter(r -> r.getRecordId().equals(recordId))
                .findFirst()
                .orElseThrow(() -> new BizException(ResultCode.NOT_FOUND.code(), "随访记录不存在"));
    }

    private String trimToNull(String v) {
        return StringUtils.hasText(v) ? v.trim() : null;
    }
}
