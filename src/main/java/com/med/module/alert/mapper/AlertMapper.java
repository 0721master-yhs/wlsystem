package com.med.module.alert.mapper;

import com.med.module.alert.entity.AlertRecord;
import com.med.module.alert.vo.AlertDetailVO;
import com.med.module.alert.vo.AlertItemVO;
import com.med.module.alert.vo.AlertRuleVO;
import com.med.module.alert.vo.LevelStatVO;
import com.med.module.alert.vo.TypeStatVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 预警数据访问（F6）。
 */
@Mapper
public interface AlertMapper {

    int insert(AlertRecord alert);

    AlertRecord selectById(Long id);

    /** 同一患者同一类型未闭环预警，用于去重。 */
    AlertRecord selectOpen(@Param("patientId") Long patientId,
                           @Param("alertType") String alertType);

    List<AlertItemVO> selectPage(@Param("level") String level,
                                 @Param("handleStatus") String handleStatus,
                                 @Param("teamName") String teamName,
                                 @Param("limit") int limit,
                                 @Param("offset") int offset);

    long countPage(@Param("level") String level,
                   @Param("handleStatus") String handleStatus,
                   @Param("teamName") String teamName);

    AlertDetailVO selectDetail(@Param("id") Long id,
                               @Param("teamName") String teamName);

    int updateHandle(@Param("id") Long id,
                     @Param("handleStatus") String handleStatus,
                     @Param("handleNote") String handleNote,
                     @Param("closedAt") java.time.LocalDateTime closedAt,
                     @Param("responseHours") BigDecimal responseHours);

    int updateDispatch(@Param("id") Long id,
                       @Param("handlerId") Long handlerId,
                       @Param("deadline") java.time.LocalDateTime deadline);

    /** 同一患者同类型已有未闭环预警时，用最新指标刷新等级、原因、时限与关联指标。 */
    int updateFromMetric(@Param("id") Long id,
                         @Param("level") String level,
                         @Param("reason") String reason,
                         @Param("triggerDate") java.time.LocalDate triggerDate,
                         @Param("metricId") Long metricId,
                         @Param("deadline") java.time.LocalDateTime deadline);

    /** 指标复核取消异常时，关闭关联的未闭环预警。 */
    int closeByMetric(@Param("metricId") Long metricId,
                      @Param("note") String note);

    Map<String, Object> selectSummary(@Param("from") LocalDate from,
                                      @Param("to") LocalDate to,
                                      @Param("teamName") String teamName);

    List<LevelStatVO> selectLevelStats(@Param("from") LocalDate from,
                                       @Param("to") LocalDate to,
                                       @Param("teamName") String teamName);

    List<TypeStatVO> selectTypeStats(@Param("from") LocalDate from,
                                     @Param("to") LocalDate to,
                                     @Param("teamName") String teamName);

    int countRecentAbnormal(@Param("patientId") Long patientId,
                            @Param("metricType") String metricType,
                            @Param("since") LocalDate since);

    Map<String, Object> selectActivePlan(Long patientId);

    int insertTask(@Param("planId") Long planId,
                   @Param("planDate") LocalDate planDate,
                   @Param("executorId") Long executorId,
                   @Param("riskLevel") String riskLevel);

    List<AlertRuleVO> selectRules(@Param("diseaseId") Long diseaseId);

    AlertRuleVO selectRuleByMetric(@Param("diseaseId") Long diseaseId,
                                   @Param("metricType") String metricType);

    int updateRule(@Param("id") Long id,
                   @Param("upperLimit") BigDecimal upperLimit,
                   @Param("lowerLimit") BigDecimal lowerLimit,
                   @Param("level") String level,
                   @Param("windowDays") Integer windowDays);
}
