package com.med.module.edu.mapper;

import com.med.module.metric.entity.HealthMetric;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * 宣教效果评估（F7-05）指标查询 Mapper。SQL 见 resources/mapper/EduEffectMapper.xml。
 *
 * 口径：资料适用病种的在管患者，在指定测量日期区间内的全部指标记录；
 * 达标判断不在 SQL 里做，统一复用 F2 的 MetricRules.isControlled（口径唯一来源）。
 */
@Mapper
public interface EduEffectMapper {

    /** 查询适用病种在管患者在测量区间内的指标记录（供 MetricStats 计算达标率） */
    List<HealthMetric> selectDiseaseMetrics(@Param("diseaseId") Long diseaseId,
                                            @Param("start") LocalDate start,
                                            @Param("end") LocalDate end);
}
