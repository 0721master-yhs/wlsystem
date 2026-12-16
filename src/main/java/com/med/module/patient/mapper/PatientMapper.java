package com.med.module.patient.mapper;

import com.med.module.patient.dto.PatientQuery;
import com.med.module.patient.entity.Patient;
import com.med.module.patient.entity.RiskLevelLog;
import com.med.module.patient.vo.AccessGrantVO;
import com.med.module.patient.vo.AccessLogVO;
import com.med.module.patient.vo.DoctorBriefVO;
import com.med.module.patient.vo.TeamRiskSummaryVO;
import com.med.module.patient.vo.MetricStatVO;
import com.med.module.patient.vo.PatientFamilyVO;
import com.med.module.patient.vo.PatientDiseaseVO;
import com.med.module.patient.vo.PatientVO;
import com.med.module.patient.vo.RiskLevelLogVO;
import com.med.module.system.vo.DiseaseOption;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * 患者档案 Mapper。SQL 见 resources/mapper/PatientMapper.xml。
 */
@Mapper
public interface PatientMapper {

    /** 分页查询档案列表（含签约医生姓名、病种名称） */
    List<PatientVO> selectPage(@Param("q") PatientQuery q,
                               @Param("offset") int offset,
                               @Param("limit") int limit);

    /** 统计符合条件的总数，用于分页 */
    long countPage(@Param("q") PatientQuery q);

    /** 按 ID 查询单条（含医生与病种），建档后回显用 */
    PatientVO selectById(@Param("id") Long id);

    /** 新增档案，回填自增主键 */
    int insert(Patient patient);

    /** 修改档案基本信息（不改档案号与风险分层） */
    int update(Patient patient);

    /** 同名同生日档案数量（排除当前档案），编辑时判重用 */
    int countSamePersonExcluding(@Param("name") String name,
                                 @Param("birthday") LocalDate birthday,
                                 @Param("excludeId") Long excludeId);

    /** 批量写入患者病种关联 */
    int insertDiseases(@Param("patientId") Long patientId,
                       @Param("diseaseIds") List<Long> diseaseIds);

    /** 查询当年最大档案号，用于生成下一个序号 */
    String selectMaxNo(@Param("prefix") String prefix);

    /** 同名同生日档案数量，用于重复建档提醒 */
    int countSamePerson(@Param("name") String name,
                        @Param("birthday") LocalDate birthday);

    /** 校验病种 ID 是否都存在 */
    int countDiseases(@Param("diseaseIds") List<Long> diseaseIds);

    /** 查询某患者已登记的病种（含病种名称、确诊日期、并发症） */
    List<PatientDiseaseVO> selectDiseasesByPatient(@Param("patientId") Long patientId);

    /** 为患者登记单个病种 */
    int insertPatientDisease(@Param("patientId") Long patientId,
                             @Param("diseaseId") Long diseaseId,
                             @Param("confirmedAt") LocalDate confirmedAt,
                             @Param("complication") String complication);

    /** 取消患者某个病种登记 */
    int deletePatientDisease(@Param("patientId") Long patientId,
                             @Param("diseaseId") Long diseaseId);

    // ---------- F1-03 风险分层 ----------

    /** 近 N 天指标统计：测量次数、异常次数、最近测量日期 */
    MetricStatVO selectMetricStat(@Param("patientId") Long patientId,
                                  @Param("days") int days);

    /** 有并发症描述的已登记病种数量 */
    int countComplications(@Param("patientId") Long patientId);

    /** 取最差依从性等级（不服药 > 间断 > 规律），无用药记录返回 null */
    String selectWorstAdherence(@Param("patientId") Long patientId);

    /** 更新患者风险分层 */
    int updateRiskLevel(@Param("id") Long id, @Param("riskLevel") String riskLevel);

    /** 写入分层变更记录 */
    int insertRiskLog(RiskLevelLog log);

    /** 查询分层变更历史（最近 20 条） */
    List<RiskLevelLogVO> selectRiskLogs(@Param("patientId") Long patientId);

    // ---------- F1-04 家庭成员 ----------

    /** 某患者的家属列表 */
    List<PatientFamilyVO> selectFamilies(@Param("patientId") Long patientId);

    /** 家属数量（限制上限用） */
    int countFamilies(@Param("patientId") Long patientId);

    /** 新增家属 */
    int insertFamily(@Param("patientId") Long patientId,
                     @Param("name") String name,
                     @Param("relation") String relation,
                     @Param("phone") String phone,
                     @Param("isCaregiver") Integer isCaregiver,
                     @Param("authorized") Integer authorized,
                     @Param("remark") String remark);

    /** 修改家属授权 / 联系信息 */
    int updateFamily(@Param("patientId") Long patientId,
                     @Param("id") Long id,
                     @Param("phone") String phone,
                     @Param("isCaregiver") Integer isCaregiver,
                     @Param("authorized") Integer authorized,
                     @Param("remark") String remark);

    /** 删除家属 */
    int deleteFamily(@Param("patientId") Long patientId, @Param("id") Long id);

    // ---------- F1-05 调阅授权 ----------

    /** 某患者的全部授权（含已过期） */
    List<AccessGrantVO> selectGrants(@Param("patientId") Long patientId);

    /** 当前用户对该患者的有效授权（未过期） */
    AccessGrantVO selectValidGrant(@Param("patientId") Long patientId,
                                   @Param("userId") Long userId);

    /** 新增授权 */
    int insertGrant(@Param("patientId") Long patientId,
                    @Param("userId") Long userId,
                    @Param("userName") String userName,
                    @Param("purpose") String purpose,
                    @Param("expireAt") java.time.LocalDateTime expireAt);

    /** 调阅记录（最近 50 条） */
    List<AccessLogVO> selectAccessLogs(@Param("patientId") Long patientId);

    /** 写调阅记录 */
    int insertAccessLog(@Param("patientId") Long patientId,
                        @Param("userId") Long userId,
                        @Param("userName") String userName,
                        @Param("roleCode") String roleCode,
                        @Param("teamName") String teamName,
                        @Param("accessType") String accessType,
                        @Param("purpose") String purpose);

    // ---------- F1-06 导入导出 ----------

    /** 按工号批量查签约医生（导入时把工号换成本系统 doctor.id） */
    List<DoctorBriefVO> selectDoctorsByNos(@Param("nos") List<String> nos);

    /** 按 id 查签约医生（建档时校验存在、在岗与团队范围） */
    DoctorBriefVO selectDoctorById(@Param("id") Long id);

    /** 按病种编码批量查病种（导入时把编码换成 disease.id） */
    List<DiseaseOption> selectDiseasesByCodes(@Param("codes") List<String> codes);

    /** 导出用：按条件取一批（不分页，上限由调用方控制） */
    List<PatientVO> selectForExport(@Param("q") PatientQuery q, @Param("limit") int limit);

    /** 统计报表：按团队 × 风险分层计数，teamName 为空表示不限团队 */
    List<TeamRiskSummaryVO> selectTeamRiskSummary(@Param("teamName") String teamName);
}
