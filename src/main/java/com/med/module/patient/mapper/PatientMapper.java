package com.med.module.patient.mapper;

import com.med.module.patient.dto.PatientQuery;
import com.med.module.patient.vo.PatientVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 患者档案 Mapper。SQL 见 resources/mapper/PatientMapper.xml。
 */
@Mapper
public interface PatientMapper {

    /** 分页查询档案列表（含签约医生姓名） */
    List<PatientVO> selectPage(@Param("q") PatientQuery q,
                               @Param("offset") int offset,
                               @Param("limit") int limit);

    /** 统计符合条件的总数，用于分页 */
    long countPage(@Param("q") PatientQuery q);
}
