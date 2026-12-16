package com.med.module.system.mapper;

import com.med.module.system.entity.Disease;
import com.med.module.system.vo.DiseaseVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 病种目录维护（F1-06 数据字典：病种）。
 *
 * <p>用注解写 SQL 与 {@link MetaMapper} 保持一致；动态条件用 &lt;script&gt; 包起来。
 */
@Mapper
public interface DiseaseMapper {

    String VO_COLUMNS = "d.id, d.disease_code AS diseaseCode, d.disease_name AS diseaseName, "
            + "d.manage_type AS manageType, d.followup_freq AS followupFreq, d.level_rule AS levelRule, "
            + "d.status, d.created_at AS createdAt, "
            + "(SELECT COUNT(*) FROM patient_disease pd WHERE pd.disease_id = d.id) AS patientCount, "
            + "(SELECT COUNT(*) FROM followup_spec fs WHERE fs.disease_id = d.id) AS specCount ";

    @Select("<script>"
            + "SELECT " + VO_COLUMNS
            + "FROM disease d "
            + "<where>"
            + "  <if test=\"keyword != null and keyword != ''\">"
            + "    AND (d.disease_code LIKE CONCAT('%', #{keyword}, '%') ESCAPE '!'"
            + "         OR d.disease_name LIKE CONCAT('%', #{keyword}, '%') ESCAPE '!')"
            + "  </if>"
            + "  <if test=\"status != null and status != ''\">AND d.status = #{status} </if>"
            + "</where>"
            + "ORDER BY d.id"
            + "</script>")
    List<DiseaseVO> selectList(@Param("keyword") String keyword, @Param("status") String status);

    @Select("SELECT " + VO_COLUMNS + "FROM disease d WHERE d.id = #{id}")
    DiseaseVO selectById(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM disease WHERE disease_code = #{code}")
    int countByCode(@Param("code") String code);

    @Insert("INSERT INTO disease (disease_code, disease_name, manage_type, followup_freq, level_rule, status) "
            + "VALUES (#{diseaseCode}, #{diseaseName}, #{manageType}, #{followupFreq}, #{levelRule}, '启用')")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Disease disease);

    @Update("UPDATE disease SET disease_name = #{diseaseName}, manage_type = #{manageType}, "
            + "followup_freq = #{followupFreq}, level_rule = #{levelRule} WHERE id = #{id}")
    int update(Disease disease);

    @Update("UPDATE disease SET status = #{status} WHERE id = #{id}")
    int updateStatus(@Param("id") Long id, @Param("status") String status);
}
