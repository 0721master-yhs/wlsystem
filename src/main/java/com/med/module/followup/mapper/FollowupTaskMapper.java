package com.med.module.followup.mapper;

import com.med.module.followup.vo.AttachmentVO;
import com.med.module.followup.vo.LastRecordVO;
import com.med.module.followup.vo.TaskVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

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

    long countPending(@Param("teamName") String teamName);

    long countTodayDue(@Param("teamName") String teamName);

    long countOverdue(@Param("teamName") String teamName);

    long countFinishedThisMonth(@Param("teamName") String teamName);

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
    List<AttachmentVO> selectAttachments(@Param("taskId") Long taskId);

    /** 按 id 取附件（下载用） */
    AttachmentVO findAttachment(@Param("id") Long id);

    /** 按 id 取附件存储路径（仅下载用，不外泄到列表接口） */
    String findAttachmentPath(@Param("id") Long id);
}
