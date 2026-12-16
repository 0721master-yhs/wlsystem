package com.med.module.followup.mapper;

import com.med.module.followup.vo.AttachmentVO;
import com.med.module.followup.vo.LastRecordVO;
import com.med.module.followup.vo.RecordReviewVO;
import com.med.module.followup.vo.TaskVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 随访任务 Mapper（F4-01 任务清单 + F4-02/F4-03 随访执行），
 * SQL 见 resources/mapper/FollowupTaskMapper.xml。
 */
@Mapper
public interface FollowupTaskMapper {

    /** 任务清单：到期时间升序、风险等级降序，带逾期天数 */
    List<TaskVO> selectTaskPage(@Param("teamName") String teamName,
                                @Param("date") LocalDate date,
                                @Param("status") String status,
                                @Param("overdue") Boolean overdue,
                                @Param("riskLevel") String riskLevel,
                                @Param("way") String way,
                                @Param("executorId") Long executorId,
                                @Param("keyword") String keyword,
                                @Param("offset") int offset,
                                @Param("limit") int limit);

    long countTaskPage(@Param("teamName") String teamName,
                       @Param("date") LocalDate date,
                       @Param("status") String status,
                       @Param("overdue") Boolean overdue,
                       @Param("riskLevel") String riskLevel,
                       @Param("way") String way,
                       @Param("executorId") Long executorId,
                       @Param("keyword") String keyword);

    long countPending(@Param("teamName") String teamName, @Param("executorId") Long executorId);

    long countTodayDue(@Param("teamName") String teamName, @Param("executorId") Long executorId);

    long countOverdue(@Param("teamName") String teamName, @Param("executorId") Long executorId);

    long countFinishedThisMonth(@Param("teamName") String teamName, @Param("executorId") Long executorId);

    // ---------- F4-02/F4-03 随访执行 ----------

    /** 按 id 取任务（执行详情/提交校验用） */
    TaskVO findTaskById(@Param("id") Long id);

    /** 患者最近一次随访记录（上次随访结论） */
    LastRecordVO findLastRecordByPatient(@Param("patientId") Long patientId);

    /** 写随访记录（返回自增主键） */
    int insertRecord(@Param("taskId") Long taskId,
                     @Param("followupDate") LocalDate followupDate,
                     @Param("followupWay") String followupWay,
                     @Param("content") String content,
                     @Param("metricSummary") String metricSummary,
                     @Param("medicationDesc") String medicationDesc,
                     @Param("compliance") String compliance,
                     @Param("nextAdvice") String nextAdvice);

    /** 完成任务：状态置已完成并记完成日期 */
    int completeTask(@Param("id") Long id, @Param("finishDate") LocalDate finishDate);

    /** 写附件记录 */
    int insertAttachment(@Param("taskId") Long taskId,
                         @Param("patientId") Long patientId,
                         @Param("fileName") String fileName,
                         @Param("filePath") String filePath,
                         @Param("fileSize") long fileSize);

    /** 任务的附件列表 */

    // ---------- 任务生成（F4 与 F3-02 衔接） ----------

    /** 到期待生成任务的计划：执行中 + 患者在管 + next_date <= limit */
    List<Map<String, Object>> selectPlansForTask(@Param("limit") LocalDate limit,
                                                 @Param("teamName") String teamName);

    /** 同一计划 + 同一计划日期是否已有任务 */
    int existsTask(@Param("planId") Long planId, @Param("planDate") LocalDate planDate);

    /** 生成任务 */
    int insertGeneratedTask(@Param("planId") Long planId,
                            @Param("planDate") LocalDate planDate,
                            @Param("executorId") Long executorId,
                            @Param("riskLevel") String riskLevel);

    /** 患者最早的执行中计划（发起随访时取用）：planId / doctorId / patientId / riskLevel */
    Map<String, Object> selectPatientActivePlan(@Param("patientId") Long patientId);

    /** 某计划已有的待执行任务（避免重复发起） */
    Map<String, Object> selectPendingTaskForPlan(@Param("planId") Long planId);

    /** 某计划 + 计划日期对应的最新任务 ID */
    Long selectTaskIdByPlanDate(@Param("planId") Long planId, @Param("planDate") LocalDate planDate);

    List<AttachmentVO> selectAttachments(@Param("taskId") Long taskId);

    /** 按 id 取附件（下载用） */
    AttachmentVO findAttachment(@Param("id") Long id);

    /** 按 id 取附件存储路径（仅下载用，不外泄到列表接口） */
    String findAttachmentPath(@Param("id") Long id);

    // ---------- F4-05 记录复核 ----------

    /** 近 30 天随访记录 + 完整率 + 最新复核状态（复核列表，团队口径过滤） */
    List<RecordReviewVO> selectReviewList(@Param("teamName") String teamName);

    /** 记录是否存在 */
    long countRecord(@Param("recordId") Long recordId);

    /** 最新复核状态（是否存在任一复核） */
    String latestReviewStatus(@Param("recordId") Long recordId);

    /** 写复核记录（留痕，重复复核为新增一条） */
    int insertReview(@Param("recordId") Long recordId,
                     @Param("reviewerId") Long reviewerId,
                     @Param("reviewStatus") String reviewStatus,
                     @Param("reviewNote") String reviewNote);
}
