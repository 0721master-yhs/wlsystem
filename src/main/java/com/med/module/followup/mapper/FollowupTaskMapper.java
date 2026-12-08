package com.med.module.followup.mapper;

import com.med.module.followup.vo.TaskVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * 随访任务 Mapper（F4-01 任务清单），SQL 见 resources/mapper/FollowupTaskMapper.xml。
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
}
