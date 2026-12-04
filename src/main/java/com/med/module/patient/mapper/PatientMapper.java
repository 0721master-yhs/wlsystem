package com.med.module.patient.mapper;

import com.med.module.patient.dto.PatientQuery;
import com.med.module.patient.entity.Patient;
import com.med.module.patient.vo.PatientDiseaseVO;
import com.med.module.patient.vo.PatientVO;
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
}
