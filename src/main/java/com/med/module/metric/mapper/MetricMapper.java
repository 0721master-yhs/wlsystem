package com.med.module.metric.mapper;

import com.med.module.metric.entity.HealthMetric;
import com.med.module.metric.vo.FocusItemVO;
import com.med.module.metric.vo.MetricItemVO;
import com.med.module.metric.vo.TrendOverlayVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 指标记录数据访问（F2）。
 */
@Mapper
public interface MetricMapper {

    int insert(HealthMetric metric);

    HealthMetric selectById(Long id);

    int updateAbnormal(@Param("id") Long id,
                       @Param("abnormalFlag") Integer abnormalFlag,
                       @Param("alertId") Long alertId);

    List<MetricItemVO> selectPage(@Param("patientId") Long patientId,
                                  @Param("metricType") String metricType,
                                  @Param("from") LocalDate from,
                                  @Param("to") LocalDate to,
                                  @Param("teamName") String teamName,
                                  @Param("limit") int limit,
                                  @Param("offset") int offset);

    long countPage(@Param("patientId") Long patientId,
                   @Param("metricType") String metricType,
                   @Param("from") LocalDate from,
                   @Param("to") LocalDate to,
                   @Param("teamName") String teamName);

    List<HealthMetric> selectTrend(@Param("patientId") Long patientId,
                                   @Param("metricType") String metricType,
                                   @Param("from") LocalDate from);

    /** 按患者聚合达标情况，用于季度对比与重点名单。 */
    List<Map<String, Object>> selectControlByPatient(@Param("diseaseId") Long diseaseId,
                                                     @Param("metricType") String metricType,
                                                     @Param("from") LocalDate from,
                                                     @Param("to") LocalDate to,
                                                     @Param("upper") BigDecimal upper,
                                                     @Param("upper2") BigDecimal upper2,
                                                     @Param("teamName") String teamName);

    Long selectFirstDiseaseId(Long patientId);

    Map<String, Object> selectDisease(Long diseaseId);

    List<TrendOverlayVO> selectMedicationOverlays(@Param("patientId") Long patientId,
                                                  @Param("from") LocalDate from);

    List<TrendOverlayVO> selectFollowupOverlays(@Param("patientId") Long patientId,
                                                @Param("from") LocalDate from);
}
