package com.med.module.medication.mapper;

import com.med.module.medication.dto.MedicationUpdateRequest;
import com.med.module.medication.entity.Medication;
import com.med.module.medication.vo.MedicationVO;
import com.med.module.medication.vo.PatientOptionVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 用药记录 Mapper。
 */
@Mapper
public interface MedicationMapper {

    String VO_COLUMNS = "m.id, m.patient_id AS patientId, p.name AS patientName, p.patient_no AS patientNo, "
            + "p.risk_level AS riskLevel, m.drug_name AS drugName, m.dosage, m.freq, "
            + "m.start_date AS startDate, m.end_date AS endDate, m.adherence_level AS adherenceLevel";

    @Insert("INSERT INTO medication(patient_id, drug_name, dosage, freq, start_date, end_date, adherence_level) "
            + "VALUES(#{patientId}, #{drugName}, #{dosage}, #{freq}, #{startDate}, #{endDate}, #{adherenceLevel})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Medication med);

    @Update("<script>"
            + "UPDATE medication"
            + "<set>"
            + "<if test='req.dosage != null'>dosage = #{req.dosage},</if>"
            + "<if test='req.freq != null'>freq = #{req.freq},</if>"
            + "<if test='req.endDate != null'>end_date = #{req.endDate},</if>"
            + "<if test='req.adherenceLevel != null'>adherence_level = #{req.adherenceLevel},</if>"
            + "</set>"
            + "WHERE id = #{id}"
            + "</script>")
    int update(@Param("id") Long id, @Param("req") MedicationUpdateRequest req);

    @Select("SELECT " + VO_COLUMNS + " FROM medication m JOIN patient p ON p.id = m.patient_id "
            + "WHERE m.id = #{id}")
    MedicationVO findById(@Param("id") Long id);

    @Select("<script>"
            + "SELECT " + VO_COLUMNS + " FROM medication m JOIN patient p ON p.id = m.patient_id"
            + "<where>"
            + "<if test='patientId != null'> AND m.patient_id = #{patientId}</if>"
            + "<if test='keyword != null and keyword != \"\"'>"
            + " AND (p.name LIKE CONCAT('%', #{keyword}, '%') OR p.patient_no LIKE CONCAT('%', #{keyword}, '%'))"
            + "</if>"
            + "<if test='adherence != null and adherence != \"\"'> AND m.adherence_level = #{adherence}</if>"
            + "<if test='teamName != null and teamName != \"\"'>"
            + " AND EXISTS (SELECT 1 FROM doctor d WHERE d.id = p.doctor_id AND d.team_name = #{teamName})"
            + "</if>"
            + "</where>"
            + " ORDER BY m.start_date DESC, m.id DESC LIMIT #{size} OFFSET #{offset}"
            + "</script>")
    List<MedicationVO> selectPage(@Param("patientId") Long patientId, @Param("keyword") String keyword,
                                  @Param("adherence") String adherence,
                                  @Param("teamName") String teamName,
                                  @Param("offset") int offset, @Param("size") int size);

    @Select("<script>"
            + "SELECT COUNT(1) FROM medication m JOIN patient p ON p.id = m.patient_id"
            + "<where>"
            + "<if test='patientId != null'> AND m.patient_id = #{patientId}</if>"
            + "<if test='keyword != null and keyword != \"\"'>"
            + " AND (p.name LIKE CONCAT('%', #{keyword}, '%') OR p.patient_no LIKE CONCAT('%', #{keyword}, '%'))"
            + "</if>"
            + "<if test='adherence != null and adherence != \"\"'> AND m.adherence_level = #{adherence}</if>"
            + "<if test='teamName != null and teamName != \"\"'>"
            + " AND EXISTS (SELECT 1 FROM doctor d WHERE d.id = p.doctor_id AND d.team_name = #{teamName})"
            + "</if>"
            + "</where>"
            + "</script>")
    long countPage(@Param("patientId") Long patientId, @Param("keyword") String keyword,
                   @Param("adherence") String adherence, @Param("teamName") String teamName);

    /** 患者是否存在且在管（建档前不允许登记用药） */
    @Select("SELECT COUNT(1) FROM patient WHERE id = #{patientId} AND status = '在管'")
    long countActivePatient(@Param("patientId") Long patientId);

    @Select("<script>"
            + "SELECT p.id, p.patient_no AS patientNo, p.name, p.risk_level AS riskLevel"
            + " FROM patient p LEFT JOIN doctor d ON d.id = p.doctor_id"
            + "<where>"
            + " p.status = '在管'"
            + "<if test='keyword != null and keyword != \"\"'>"
            + " AND (p.name LIKE CONCAT('%', #{keyword}, '%') OR p.patient_no LIKE CONCAT('%', #{keyword}, '%'))"
            + "</if>"
            + "<if test='teamName != null and teamName != \"\"'> AND d.team_name = #{teamName}</if>"
            + "</where>"
            + " ORDER BY p.id DESC LIMIT 20"
            + "</script>")
    List<PatientOptionVO> selectPatientOptions(@Param("keyword") String keyword,
                                              @Param("teamName") String teamName);
}
