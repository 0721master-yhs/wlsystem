package com.med.module.system.mapper;

import com.med.module.system.vo.DiseaseOption;
import com.med.module.system.vo.DoctorOption;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 基础数据（字典）只读查询：医生、病种。
 * 后续由公共基础模块扩展为完整数据字典。
 */
@Mapper
public interface MetaMapper {

    @Select("SELECT id, name, title, team_name AS teamName "
            + "FROM doctor WHERE status = '在岗' ORDER BY id")
    List<DoctorOption> selectDoctors();

    @Select("SELECT id, name, title, team_name AS teamName "
            + "FROM doctor WHERE status = '在岗' AND team_name = #{teamName} ORDER BY id")
    List<DoctorOption> selectDoctorsByTeam(@Param("teamName") String teamName);

    @Select("SELECT id, disease_code AS diseaseCode, disease_name AS diseaseName "
            + "FROM disease WHERE status = '启用' ORDER BY id")
    List<DiseaseOption> selectDiseases();
}
