package com.med.module.adherence.mapper;

import com.med.module.adherence.entity.MedicationAdherenceRecord;
import com.med.module.adherence.vo.AdherenceAnalyzeVO;
import com.med.module.adherence.vo.AdherenceCalcVO;
import com.med.module.adherence.vo.AdherenceRecordVO;
import com.med.module.adherence.vo.FollowupBriefVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;
import java.util.List;

/**
 * 服药依从性记录 Mapper（F5-03）。确认率统计直接查 F5-02 的提醒记录表，不跨模块引入 Java 类。
 */
@Mapper
public interface MedicationAdherenceMapper {

    String VO_COLUMNS = "a.id, a.medication_id AS medicationId, a.patient_id AS patientId, "
            + "p.name AS patientName, p.patient_no AS patientNo, "
            + "m.drug_name AS drugName, m.dosage, m.freq, "
            + "a.record_date AS recordDate, a.missed_count AS missedCount, a.stop_flag AS stopFlag, "
            + "a.missed_detail AS missedDetail, a.level_result AS levelResult, "
            + "a.rule_basis AS ruleBasis, a.created_at AS createdAt";

    /** patient_id 从用药记录带出，与提醒设置保持同一口径 */
    @Insert("INSERT INTO medication_adherence_record(medication_id, patient_id, record_date, "
            + "missed_count, stop_flag, missed_detail, level_result, rule_basis) "
            + "SELECT #{medicationId}, patient_id, #{recordDate}, #{missedCount}, #{stopFlag}, "
            + "#{missedDetail}, #{levelResult}, #{ruleBasis} "
            + "FROM medication WHERE id = #{medicationId}")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(MedicationAdherenceRecord record);

    /** 规则计算完成后回写用药登记的依从性等级 */
    @Update("UPDATE medication SET adherence_level = #{level} WHERE id = #{medicationId}")
    int updateMedicationLevel(@Param("medicationId") Long medicationId, @Param("level") String level);

    /** 用药记录是否存在且关联患者在管 */
    @Select("SELECT COUNT(1) FROM medication m JOIN patient p ON p.id = m.patient_id "
            + "WHERE m.id = #{medicationId} AND p.status = '在管'")
    long countMedicationOfActivePatient(@Param("medicationId") Long medicationId);

    /** 按用药方案取所属患者ID（写入前做数据范围校验用） */
    @Select("SELECT patient_id FROM medication WHERE id = #{medicationId}")
    Long findPatientIdByMedication(@Param("medicationId") Long medicationId);

    @Select("SELECT " + VO_COLUMNS + " FROM medication_adherence_record a "
            + "JOIN patient p ON p.id = a.patient_id "
            + "JOIN medication m ON m.id = a.medication_id "
            + "WHERE a.id = #{id}")
    AdherenceRecordVO findById(@Param("id") Long id);

    @Select("<script>"
            + "SELECT " + VO_COLUMNS + " FROM medication_adherence_record a "
            + "JOIN patient p ON p.id = a.patient_id "
            + "JOIN medication m ON m.id = a.medication_id"
            + "<where>"
            + "<if test='patientId != null'> AND a.patient_id = #{patientId}</if>"
            + "<if test='medicationId != null'> AND a.medication_id = #{medicationId}</if>"
            + "<if test='keyword != null and keyword != \"\"'>"
            + " AND (p.name LIKE CONCAT('%', #{keyword}, '%') OR p.patient_no LIKE CONCAT('%', #{keyword}, '%') OR m.drug_name LIKE CONCAT('%', #{keyword}, '%'))"
            + "</if>"
            + "<if test='level != null and level != \"\"'> AND a.level_result = #{level}</if>"
            + "<if test='startDate != null'> AND a.record_date &gt;= #{startDate}</if>"
            + "<if test='endDate != null'> AND a.record_date &lt;= #{endDate}</if>"
            + "<if test='teamName != null and teamName != \"\"'>"
            + " AND EXISTS (SELECT 1 FROM doctor td WHERE td.id = p.doctor_id AND td.team_name = #{teamName})"
            + "</if>"
            + "</where>"
            + " ORDER BY a.record_date DESC, a.id DESC LIMIT #{size} OFFSET #{offset}"
            + "</script>")
    List<AdherenceRecordVO> selectPage(@Param("patientId") Long patientId, @Param("medicationId") Long medicationId,
                                       @Param("keyword") String keyword, @Param("level") String level,
                                       @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate,
                                       @Param("teamName") String teamName,
                                       @Param("offset") int offset, @Param("size") int size);

    @Select("<script>"
            + "SELECT COUNT(1) FROM medication_adherence_record a "
            + "JOIN patient p ON p.id = a.patient_id "
            + "JOIN medication m ON m.id = a.medication_id"
            + "<where>"
            + "<if test='patientId != null'> AND a.patient_id = #{patientId}</if>"
            + "<if test='medicationId != null'> AND a.medication_id = #{medicationId}</if>"
            + "<if test='keyword != null and keyword != \"\"'>"
            + " AND (p.name LIKE CONCAT('%', #{keyword}, '%') OR p.patient_no LIKE CONCAT('%', #{keyword}, '%') OR m.drug_name LIKE CONCAT('%', #{keyword}, '%'))"
            + "</if>"
            + "<if test='level != null and level != \"\"'> AND a.level_result = #{level}</if>"
            + "<if test='startDate != null'> AND a.record_date &gt;= #{startDate}</if>"
            + "<if test='endDate != null'> AND a.record_date &lt;= #{endDate}</if>"
            + "<if test='teamName != null and teamName != \"\"'>"
            + " AND EXISTS (SELECT 1 FROM doctor td WHERE td.id = p.doctor_id AND td.team_name = #{teamName})"
            + "</if>"
            + "</where>"
            + "</script>")
    long countPage(@Param("patientId") Long patientId, @Param("medicationId") Long medicationId,
                   @Param("keyword") String keyword, @Param("level") String level,
                   @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate,
                   @Param("teamName") String teamName);

    @Select("SELECT m.id AS medicationId, m.patient_id AS patientId, p.name AS patientName, m.drug_name AS drugName "
            + "FROM medication m JOIN patient p ON p.id = m.patient_id "
            + "WHERE m.id = #{medicationId}")
    AdherenceCalcVO findMedicationInfo(@Param("medicationId") Long medicationId);

    /** 近 30 天提醒记录总数（F5-02 表） */
    @Select("SELECT COUNT(1) FROM medication_reminder_record "
            + "WHERE patient_id = #{patientId} AND remind_date >= DATE_SUB(CURDATE(), INTERVAL 29 DAY)")
    long countReminderTotal30d(@Param("patientId") Long patientId);

    /** 近 30 天提醒已确认数（F5-02 表） */
    @Select("SELECT COUNT(1) FROM medication_reminder_record "
            + "WHERE patient_id = #{patientId} AND remind_date >= DATE_SUB(CURDATE(), INTERVAL 29 DAY) "
            + "AND confirm_status = '已确认'")
    long countReminderConfirmed30d(@Param("patientId") Long patientId);

    /** 患者是否存在（分析入口校验） */
    @Select("SELECT COUNT(1) FROM patient WHERE id = #{patientId}")
    long countPatient(@Param("patientId") Long patientId);

    @Select("SELECT id AS patientId, name AS patientName, patient_no AS patientNo "
            + "FROM patient WHERE id = #{patientId}")
    AdherenceAnalyzeVO findPatientBrief(@Param("patientId") Long patientId);

    /** 最近一次依从性记录 */
    @Select("SELECT " + VO_COLUMNS + " FROM medication_adherence_record a "
            + "JOIN patient p ON p.id = a.patient_id "
            + "JOIN medication m ON m.id = a.medication_id "
            + "WHERE a.patient_id = #{patientId} "
            + "ORDER BY a.record_date DESC, a.id DESC LIMIT 1")
    AdherenceRecordVO findLastRecord(@Param("patientId") Long patientId);

    /** 最近一次随访记录摘要（随访记录→任务→计划关联患者） */
    @Select("SELECT r.followup_date AS followupDate, r.compliance, r.medication_desc AS medicationDesc "
            + "FROM followup_record r "
            + "JOIN followup_task t ON t.id = r.task_id "
            + "JOIN followup_plan pl ON pl.id = t.plan_id "
            + "WHERE pl.patient_id = #{patientId} "
            + "ORDER BY r.followup_date DESC, r.id DESC LIMIT 1")
    FollowupBriefVO findLastFollowup(@Param("patientId") Long patientId);

    /** 近 30 天血压均值（无数据时为 null） */
    @Select("SELECT AVG(metric_value) FROM health_metric "
            + "WHERE patient_id = #{patientId} AND metric_type = '血压' "
            + "AND measure_date >= DATE_SUB(CURDATE(), INTERVAL 30 DAY)")
    Double avgSystolic30d(@Param("patientId") Long patientId);

    /** 前 30 天血压均值（无数据时为 null） */
    @Select("SELECT AVG(metric_value) FROM health_metric "
            + "WHERE patient_id = #{patientId} AND metric_type = '血压' "
            + "AND measure_date >= DATE_SUB(CURDATE(), INTERVAL 60 DAY) "
            + "AND measure_date < DATE_SUB(CURDATE(), INTERVAL 30 DAY)")
    Double avgSystolicPrev30d(@Param("patientId") Long patientId);
}
