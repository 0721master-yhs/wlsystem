package com.med.module.followup.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

/**
 * 随访计划建议（F3-03）所需的只读统计查询。
 */
@Mapper
public interface FollowupSuggestionMapper {

    /** 患者登记的第一条病种（未指定病种时使用） */
    @Select("SELECT disease_id FROM patient_disease WHERE patient_id = #{patientId} "
            + "ORDER BY id LIMIT 1")
    Long firstDiseaseId(@Param("patientId") Long patientId);

    /** 近 N 天异常指标次数 */
    @Select("SELECT COUNT(1) FROM health_metric "
            + "WHERE patient_id = #{patientId} AND measure_date >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY) "
            + "AND abnormal_flag = 1")
    int countAbnormalMetric(@Param("patientId") Long patientId, @Param("days") int days);

    /** 近 N 天未闭环预警数 */
    @Select("SELECT COUNT(1) FROM alert "
            + "WHERE patient_id = #{patientId} AND trigger_date >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY) "
            + "AND handle_status <> '已闭环'")
    int countOpenAlert(@Param("patientId") Long patientId, @Param("days") int days);

    /** 近 N 天最高预警等级（无则 null） */
    @Select("SELECT MAX(CASE level WHEN '紧急' THEN 3 WHEN '较重' THEN 2 WHEN '一般' THEN 1 ELSE 0 END) "
            + "FROM alert WHERE patient_id = #{patientId} "
            + "AND trigger_date >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY)")
    Integer maxAlertLevel(@Param("patientId") Long patientId, @Param("days") int days);

    /** 最近一次依从性等级（无则 null） */
    @Select("SELECT level_result FROM medication_adherence_record "
            + "WHERE patient_id = #{patientId} ORDER BY record_date DESC, id DESC LIMIT 1")
    String latestAdherenceLevel(@Param("patientId") Long patientId);

    /** 最近一次随访：方式 + 依从性 + 日期 */
    @Select("SELECT r.followup_way AS way, r.compliance AS compliance, r.followup_date AS followupDate "
            + "FROM followup_record r "
            + "JOIN followup_task t ON t.id = r.task_id "
            + "JOIN followup_plan fp ON fp.id = t.plan_id "
            + "WHERE fp.patient_id = #{patientId} "
            + "ORDER BY r.followup_date DESC, r.id DESC LIMIT 1")
    Map<String, Object> lastFollowup(@Param("patientId") Long patientId);

    /** 是否曾被标记失访 */
    @Select("SELECT COUNT(1) FROM followup_lost_log WHERE patient_id = #{patientId} AND action = '标记失访'")
    int countLostHistory(@Param("patientId") Long patientId);
}
