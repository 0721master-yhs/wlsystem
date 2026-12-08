package com.med.module.followup.mapper;

import com.med.module.followup.vo.PlanVO;
import com.med.module.followup.vo.SpecVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * 随访规范与计划 Mapper（F3-01 / F3-02），SQL 见 resources/mapper/FollowupMapper.xml。
 */
@Mapper
public interface FollowupMapper {

    // ---------- F3-01 规范 ----------

    List<SpecVO> selectSpecs(@Param("diseaseId") Long diseaseId,
                             @Param("riskLevel") String riskLevel);

    SpecVO selectSpecById(@Param("id") Long id);

    /** 按病种 + 分层取启用的规范 */
    SpecVO selectEnabledSpec(@Param("diseaseId") Long diseaseId,
                             @Param("riskLevel") String riskLevel);

    int updateSpec(@Param("id") Long id,
                   @Param("freqDays") Integer freqDays,
                   @Param("way") String way,
                   @Param("items") String items,
                   @Param("enabled") Integer enabled);

    // ---------- F3-02 计划 ----------

    /** 计划列表（可按患者、年度、状态过滤） */
    List<PlanVO> selectPlans(@Param("keyword") String keyword,
                             @Param("planYear") String planYear,
                             @Param("status") String status,
                             @Param("teamName") String teamName,
                             @Param("offset") int offset,
                             @Param("limit") int limit);

    long countPlans(@Param("keyword") String keyword,
                    @Param("planYear") String planYear,
                    @Param("status") String status,
                    @Param("teamName") String teamName);

    /** 待生成计划的「患者-病种」组合 */
    List<PatientDiseaseRow> selectPatientDiseases(@Param("teamName") String teamName,
                                                  @Param("patientId") Long patientId);

    /** 写计划（同患者+病种+年度唯一，重复则更新） */
    int upsertPlan(@Param("patientId") Long patientId,
                   @Param("diseaseId") Long diseaseId,
                   @Param("planYear") String planYear,
                   @Param("freqDays") Integer freqDays,
                   @Param("way") String way,
                   @Param("nextDate") LocalDate nextDate,
                   @Param("doctorId") Long doctorId);

    /** 该患者最近一次随访日期（用于推算下次随访） */
    LocalDate selectLastFollowupDate(@Param("patientId") Long patientId);

    /** 是否已存在计划，用于统计新增/更新 */
    int countPlan(@Param("patientId") Long patientId,
                  @Param("diseaseId") Long diseaseId,
                  @Param("planYear") String planYear);

    /**
     * 生成计划的输入行：患者 + 病种 + 分层 + 团队。
     */
    class PatientDiseaseRow {
        private Long patientId;
        private String patientNo;
        private String patientName;
        private String riskLevel;
        private Long diseaseId;
        private Long doctorId;
        private String teamName;

        public Long getPatientId() {
            return patientId;
        }

        public void setPatientId(Long patientId) {
            this.patientId = patientId;
        }

        public String getPatientNo() {
            return patientNo;
        }

        public void setPatientNo(String patientNo) {
            this.patientNo = patientNo;
        }

        public String getPatientName() {
            return patientName;
        }

        public void setPatientName(String patientName) {
            this.patientName = patientName;
        }

        public String getRiskLevel() {
            return riskLevel;
        }

        public void setRiskLevel(String riskLevel) {
            this.riskLevel = riskLevel;
        }

        public Long getDiseaseId() {
            return diseaseId;
        }

        public void setDiseaseId(Long diseaseId) {
            this.diseaseId = diseaseId;
        }

        public Long getDoctorId() {
            return doctorId;
        }

        public void setDoctorId(Long doctorId) {
            this.doctorId = doctorId;
        }

        public String getTeamName() {
            return teamName;
        }

        public void setTeamName(String teamName) {
            this.teamName = teamName;
        }
    }
}
