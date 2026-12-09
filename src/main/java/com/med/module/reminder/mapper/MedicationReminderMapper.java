package com.med.module.reminder.mapper;

import com.med.module.reminder.dto.ReminderUpdateRequest;
import com.med.module.reminder.entity.MedicationReminder;
import com.med.module.reminder.entity.MedicationReminderRecord;
import com.med.module.reminder.vo.MedicationReminderVO;
import com.med.module.reminder.vo.FollowupVO;
import com.med.module.reminder.vo.ReminderRecordVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * 用药提醒 Mapper（F5-02）。
 */
@Mapper
public interface MedicationReminderMapper {

    String VO_COLUMNS = "r.id, r.medication_id AS medicationId, r.patient_id AS patientId, "
            + "p.name AS patientName, p.patient_no AS patientNo, "
            + "m.drug_name AS drugName, m.dosage, m.freq, "
            + "r.remind_time AS remindTime, r.remind_type AS remindType, "
            + "r.receiver, r.receiver_name AS receiverName, r.receiver_phone AS receiverPhone, "
            + "r.status, r.created_at AS createdAt";

    String RECORD_COLUMNS = "rec.id, rec.reminder_id AS reminderId, rec.patient_id AS patientId, "
            + "p.name AS patientName, p.patient_no AS patientNo, "
            + "rec.remind_date AS remindDate, rec.remind_time AS remindTime, "
            + "r.remind_type AS remindType, r.receiver, "
            + "rec.confirm_status AS confirmStatus, rec.confirm_time AS confirmTime, rec.confirm_by AS confirmBy";

    /** 按用药方案取所属患者ID（写入前做数据范围校验用） */
    @Select("SELECT patient_id FROM medication WHERE id = #{medicationId}")
    Long findPatientIdByMedication(@Param("medicationId") Long medicationId);

    /** patient_id 从用药记录带出，避免请求方可传错患者 */
    @Insert("INSERT INTO medication_reminder(medication_id, patient_id, remind_time, remind_type, "
            + "receiver, receiver_name, receiver_phone, status) "
            + "SELECT #{medicationId}, patient_id, #{remindTime}, #{remindType}, "
            + "#{receiver}, #{receiverName}, #{receiverPhone}, #{status} "
            + "FROM medication WHERE id = #{medicationId}")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(MedicationReminder reminder);

    @Update("<script>"
            + "UPDATE medication_reminder"
            + "<set>"
            + "<if test='req.remindTime != null'>remind_time = #{req.remindTime},</if>"
            + "<if test='req.remindType != null'>remind_type = #{req.remindType},</if>"
            + "<if test='req.receiver != null'>receiver = #{req.receiver},</if>"
            + "<if test='req.receiverName != null'>receiver_name = #{req.receiverName},</if>"
            + "<if test='req.receiverPhone != null'>receiver_phone = #{req.receiverPhone},</if>"
            + "<if test='req.status != null'>status = #{req.status},</if>"
            + "</set>"
            + "WHERE id = #{id}"
            + "</script>")
    int update(@Param("id") Long id, @Param("req") ReminderUpdateRequest req);

    @Select("SELECT " + VO_COLUMNS + " FROM medication_reminder r "
            + "JOIN patient p ON p.id = r.patient_id "
            + "JOIN medication m ON m.id = r.medication_id "
            + "WHERE r.id = #{id}")
    MedicationReminderVO findById(@Param("id") Long id);

    @Select("<script>"
            + "SELECT " + VO_COLUMNS + " FROM medication_reminder r "
            + "JOIN patient p ON p.id = r.patient_id "
            + "JOIN medication m ON m.id = r.medication_id"
            + "<where>"
            + "<if test='patientId != null'> AND r.patient_id = #{patientId}</if>"
            + "<if test='keyword != null and keyword != \"\"'>"
            + " AND (p.name LIKE CONCAT('%', #{keyword}, '%') OR p.patient_no LIKE CONCAT('%', #{keyword}, '%') OR m.drug_name LIKE CONCAT('%', #{keyword}, '%'))"
            + "</if>"
            + "<if test='status != null and status != \"\"'> AND r.status = #{status}</if>"
+ "<if test='teamName != null and teamName != \"\"'>"
            + " AND EXISTS (SELECT 1 FROM patient tp JOIN doctor td ON td.id = tp.doctor_id"
            + " WHERE tp.id = r.patient_id AND td.team_name = #{teamName})"
            + "</if>"
            + "</where>"
            + " ORDER BY p.id, r.remind_time, r.id LIMIT #{size} OFFSET #{offset}"
            + "</script>")
    List<MedicationReminderVO> selectPage(@Param("patientId") Long patientId, @Param("keyword") String keyword,
                                          @Param("status") String status, @Param("teamName") String teamName,
                                          @Param("offset") int offset, @Param("size") int size);

    @Select("<script>"
            + "SELECT COUNT(1) FROM medication_reminder r "
            + "JOIN patient p ON p.id = r.patient_id "
            + "JOIN medication m ON m.id = r.medication_id"
            + "<where>"
            + "<if test='patientId != null'> AND r.patient_id = #{patientId}</if>"
            + "<if test='keyword != null and keyword != \"\"'>"
            + " AND (p.name LIKE CONCAT('%', #{keyword}, '%') OR p.patient_no LIKE CONCAT('%', #{keyword}, '%') OR m.drug_name LIKE CONCAT('%', #{keyword}, '%'))"
            + "</if>"
            + "<if test='status != null and status != \"\"'> AND r.status = #{status}</if>"
+ "<if test='teamName != null and teamName != \"\"'>"
            + " AND EXISTS (SELECT 1 FROM patient tp JOIN doctor td ON td.id = tp.doctor_id"
            + " WHERE tp.id = r.patient_id AND td.team_name = #{teamName})"
            + "</if>"
            + "</where>"
            + "</script>")
    long countPage(@Param("patientId") Long patientId, @Param("keyword") String keyword,
                   @Param("status") String status, @Param("teamName") String teamName);

    /** 同一用药方案下同一时间点是否已设置提醒 */
    @Select("SELECT COUNT(1) FROM medication_reminder "
            + "WHERE medication_id = #{medicationId} AND remind_time = #{remindTime}")
    long countDuplicate(@Param("medicationId") Long medicationId, @Param("remindTime") LocalTime remindTime);

    /** 用药记录是否存在且关联患者在管 */
    @Select("SELECT COUNT(1) FROM medication m JOIN patient p ON p.id = m.patient_id "
            + "WHERE m.id = #{medicationId} AND p.status = '在管'")
    long countMedicationOfActivePatient(@Param("medicationId") Long medicationId);

    @Insert("INSERT INTO medication_reminder_record(reminder_id, patient_id, remind_date, remind_time, confirm_status) "
            + "VALUES(#{reminderId}, #{patientId}, #{remindDate}, #{remindTime}, '未确认')")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertRecord(MedicationReminderRecord record);

    /** 当日该提醒是否已生成发送记录 */
    @Select("SELECT COUNT(1) FROM medication_reminder_record "
            + "WHERE reminder_id = #{reminderId} AND remind_date = #{remindDate}")
    long countRecordOfDay(@Param("reminderId") Long reminderId, @Param("remindDate") LocalDate remindDate);

    @Select("SELECT rec.id FROM medication_reminder_record rec "
            + "WHERE rec.reminder_id = #{reminderId} AND rec.remind_date = #{remindDate}")
    Long findRecordIdOfDay(@Param("reminderId") Long reminderId, @Param("remindDate") LocalDate remindDate);

    @Select("SELECT " + RECORD_COLUMNS + " FROM medication_reminder_record rec "
            + "JOIN medication_reminder r ON r.id = rec.reminder_id "
            + "JOIN patient p ON p.id = rec.patient_id "
            + "WHERE rec.id = #{id}")
    ReminderRecordVO findRecordById(@Param("id") Long id);

    @Update("UPDATE medication_reminder_record "
            + "SET confirm_status = '已确认', confirm_time = #{confirmTime}, confirm_by = #{confirmBy} "
            + "WHERE id = #{id}")
    int confirmRecord(@Param("id") Long id, @Param("confirmTime") LocalDateTime confirmTime,
                      @Param("confirmBy") String confirmBy);

    @Select("<script>"
            + "SELECT " + RECORD_COLUMNS + " FROM medication_reminder_record rec "
            + "JOIN medication_reminder r ON r.id = rec.reminder_id "
            + "JOIN patient p ON p.id = rec.patient_id"
            + "<where>"
            + "<if test='patientId != null'> AND rec.patient_id = #{patientId}</if>"
            + "<if test='keyword != null and keyword != \"\"'>"
            + " AND (p.name LIKE CONCAT('%', #{keyword}, '%') OR p.patient_no LIKE CONCAT('%', #{keyword}, '%'))"
            + "</if>"
            + "<if test='confirmStatus != null and confirmStatus != \"\"'> AND rec.confirm_status = #{confirmStatus}</if>"
            + "<if test='startDate != null'> AND rec.remind_date &gt;= #{startDate}</if>"
            + "<if test='endDate != null'> AND rec.remind_date &lt;= #{endDate}</if>"
            + "<if test='teamName != null and teamName != \"\"'>"
            + " AND EXISTS (SELECT 1 FROM patient tp JOIN doctor td ON td.id = tp.doctor_id"
            + " WHERE tp.id = rec.patient_id AND td.team_name = #{teamName})"
            + "</if>"
            + "</where>"
            + " ORDER BY rec.remind_date DESC, rec.remind_time DESC, rec.id DESC LIMIT #{size} OFFSET #{offset}"
            + "</script>")
    List<ReminderRecordVO> selectRecordPage(@Param("patientId") Long patientId, @Param("keyword") String keyword,
                                            @Param("confirmStatus") String confirmStatus,
                                            @Param("startDate") LocalDate startDate,
                                            @Param("endDate") LocalDate endDate, @Param("teamName") String teamName,
                                            @Param("offset") int offset, @Param("size") int size);

    @Select("<script>"
            + "SELECT COUNT(1) FROM medication_reminder_record rec "
            + "JOIN medication_reminder r ON r.id = rec.reminder_id "
            + "JOIN patient p ON p.id = rec.patient_id"
            + "<where>"
            + "<if test='patientId != null'> AND rec.patient_id = #{patientId}</if>"
            + "<if test='keyword != null and keyword != \"\"'>"
            + " AND (p.name LIKE CONCAT('%', #{keyword}, '%') OR p.patient_no LIKE CONCAT('%', #{keyword}, '%'))"
            + "</if>"
            + "<if test='confirmStatus != null and confirmStatus != \"\"'> AND rec.confirm_status = #{confirmStatus}</if>"
            + "<if test='startDate != null'> AND rec.remind_date &gt;= #{startDate}</if>"
            + "<if test='endDate != null'> AND rec.remind_date &lt;= #{endDate}</if>"
            + "<if test='teamName != null and teamName != \"\"'>"
            + " AND EXISTS (SELECT 1 FROM patient tp JOIN doctor td ON td.id = tp.doctor_id"
            + " WHERE tp.id = rec.patient_id AND td.team_name = #{teamName})"
            + "</if>"
            + "</where>"
            + "</script>")
    long countRecordPage(@Param("patientId") Long patientId, @Param("keyword") String keyword,
                         @Param("confirmStatus") String confirmStatus,
                         @Param("startDate") LocalDate startDate,
                         @Param("endDate") LocalDate endDate, @Param("teamName") String teamName);

    @Select("<script>SELECT COUNT(1) FROM medication_reminder_record rec"
            + " WHERE rec.remind_date = CURDATE()"
            + "<if test='teamName != null and teamName != \"\"'>"
            + " AND EXISTS (SELECT 1 FROM patient tp JOIN doctor td ON td.id = tp.doctor_id"
            + " WHERE tp.id = rec.patient_id AND td.team_name = #{teamName})</if>"
            + "</script>")
    long countTodayTotal(@Param("teamName") String teamName);

    @Select("<script>SELECT COUNT(1) FROM medication_reminder_record rec"
            + " WHERE rec.remind_date = CURDATE() AND rec.confirm_status = '已确认'"
            + "<if test='teamName != null and teamName != \"\"'>"
            + " AND EXISTS (SELECT 1 FROM patient tp JOIN doctor td ON td.id = tp.doctor_id"
            + " WHERE tp.id = rec.patient_id AND td.team_name = #{teamName})</if>"
            + "</script>")
    long countTodayConfirmed(@Param("teamName") String teamName);

    @Select("<script>SELECT COUNT(1) FROM medication_reminder_record rec "
            + "WHERE rec.remind_date >= DATE_SUB(CURDATE(), INTERVAL 29 DAY)"
            + "<if test='teamName != null and teamName != \"\"'>"
            + " AND EXISTS (SELECT 1 FROM patient tp JOIN doctor td ON td.id = tp.doctor_id"
            + " WHERE tp.id = rec.patient_id AND td.team_name = #{teamName})</if>"
            + "</script>")
    long countLast30dTotal(@Param("teamName") String teamName);

    @Select("<script>SELECT COUNT(1) FROM medication_reminder_record rec "
            + "WHERE rec.remind_date >= DATE_SUB(CURDATE(), INTERVAL 29 DAY) AND rec.confirm_status = '已确认'"
            + "<if test='teamName != null and teamName != \"\"'>"
            + " AND EXISTS (SELECT 1 FROM patient tp JOIN doctor td ON td.id = tp.doctor_id"
            + " WHERE tp.id = rec.patient_id AND td.team_name = #{teamName})</if>"
            + "</script>")
    long countLast30dConfirmed(@Param("teamName") String teamName);

    /**
     * 漏服跟进名单（F5-05）：每个患者最近 3 条发送记录全部未确认即进入名单，
     * 附最近一条启用提醒的接收人信息，便于护士电话核实。
     */
    @Select("SELECT t.patient_id AS patientId, p.name AS patientName, p.patient_no AS patientNo, "
            + "t.unconfirmed_count AS unconfirmedCount, t.last_date AS lastRemindDate, t.last_time AS lastRemindTime, "
            + "r.remind_type AS remindType, r.receiver, r.receiver_name AS receiverName, r.receiver_phone AS receiverPhone "
            + "FROM ("
            + "  SELECT rec.patient_id, COUNT(1) AS unconfirmed_count, MAX(rec.remind_date) AS last_date, "
            + "         SUBSTRING_INDEX(GROUP_CONCAT(rec.remind_time ORDER BY rec.remind_date DESC, rec.remind_time DESC), ',', 1) AS last_time "
            + "  FROM ("
            + "    SELECT rec0.*, ROW_NUMBER() OVER (PARTITION BY rec0.patient_id "
            + "            ORDER BY rec0.remind_date DESC, rec0.remind_time DESC, rec0.id DESC) AS rn "
            + "    FROM medication_reminder_record rec0"
            + "  ) rec "
            + "  WHERE rec.rn <= 3 "
            + "  GROUP BY rec.patient_id "
            + "  HAVING SUM(rec.confirm_status = '已确认') = 0"
            + ") t "
            + "JOIN patient p ON p.id = t.patient_id AND p.status = '在管' "
            + "AND (#{teamName} IS NULL OR EXISTS (SELECT 1 FROM doctor td WHERE td.id = p.doctor_id AND td.team_name = #{teamName})) "
            + "LEFT JOIN medication_reminder r ON r.id = ("
            + "  SELECT r2.id FROM medication_reminder r2 "
            + "  WHERE r2.patient_id = t.patient_id AND r2.status = '启用' "
            + "  ORDER BY r2.remind_time LIMIT 1) "
            + "ORDER BY t.unconfirmed_count DESC, t.last_date DESC")
    List<FollowupVO> selectFollowupList(@Param("teamName") String teamName);
}
