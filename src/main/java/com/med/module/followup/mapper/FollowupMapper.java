package com.med.module.followup.mapper;

import com.med.module.followup.vo.LostFollowupVO;
import com.med.module.followup.vo.PlanChangeVO;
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

    // ---------- F3-05 失访识别 ----------

    /** 超期未随访的计划（超期天数 > days，状态执行中，患者仍在管） */
    List<LostFollowupVO> selectOverduePlans(@Param("days") int days,
                                            @Param("teamName") String teamName,
                                            @Param("patientId") Long patientId);

    /** 失访名单（患者状态=失访） */
    List<LostFollowupVO> selectLostList(@Param("teamName") String teamName);

    int markPlanLost(@Param("planId") Long planId);

    int markPatientLost(@Param("patientId") Long patientId);

    int recoverPlans(@Param("patientId") Long patientId);

    int recoverPatient(@Param("patientId") Long patientId);

    int insertLostLog(@Param("patientId") Long patientId,
                      @Param("planId") Long planId,
                      @Param("diseaseId") Long diseaseId,
                      @Param("planDate") java.time.LocalDate planDate,
                      @Param("overdueDays") Integer overdueDays,
                      @Param("action") String action,
                      @Param("operator") String operator);

    // ---------- F3-04 计划调整 ----------

    /** 取计划当前值（含团队，用于范围校验） */
    com.med.module.followup.vo.LostFollowupVO selectPlanForAdjust(@Param("planId") Long planId);

    /** 更新计划的日期 / 频次 / 方式 */
    int updatePlanSchedule(@Param("planId") Long planId,
                           @Param("nextDate") java.time.LocalDate nextDate,
                           @Param("freqText") String freqText,
                           @Param("way") String way);

    int insertPlanChange(@Param("planId") Long planId,
                         @Param("patientId") Long patientId,
                         @Param("fromDate") java.time.LocalDate fromDate,
                         @Param("toDate") java.time.LocalDate toDate,
                         @Param("fromFreq") String fromFreq,
                         @Param("toFreq") String toFreq,
                         @Param("fromWay") String fromWay,
                         @Param("toWay") String toWay,
                         @Param("reason") String reason,
                         @Param("operator") String operator);

    java.util.List<PlanChangeVO> selectPlanChanges(@Param("planId") Long planId);

    /** 取已存在计划的 ID（同患者+病种+年度） */
    Long selectPlanId(@Param("patientId") Long patientId,
                      @Param("diseaseId") Long diseaseId,
                      @Param("planYear") String planYear);

    /** 该计划的手工调整次数（>0 表示被人工调整过，重新生成时应保留） */
    int countChangesByPlan(@Param("planId") Long planId);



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
