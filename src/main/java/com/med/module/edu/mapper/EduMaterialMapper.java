package com.med.module.edu.mapper;

import com.med.module.edu.dto.MaterialQuery;
import com.med.module.edu.entity.EduMaterial;
import com.med.module.edu.vo.MaterialVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 健康教育资料 Mapper。SQL 见 resources/mapper/EduMaterialMapper.xml。
 */
@Mapper
public interface EduMaterialMapper {

    /** 分页查询资料列表（含病种名称、创建人姓名） */
    List<MaterialVO> selectPage(@Param("q") MaterialQuery q,
                                @Param("offset") int offset,
                                @Param("limit") int limit);

    /** 统计符合条件的总数，用于分页 */
    long countPage(@Param("q") MaterialQuery q);

    /** 按 ID 查询单条 */
    MaterialVO selectById(@Param("id") Long id);

    /** 新增资料，回填自增主键 */
    int insert(EduMaterial material);

    /** 编辑资料（不含状态字段） */
    int update(@Param("id") Long id, @Param("m") EduMaterial material);

    /** 推进状态：草稿→待审核→已发布，仅允许按既定方向更新 */
    int updateStatus(@Param("id") Long id,
                     @Param("from") String from,
                     @Param("to") String to);

    /** 删除资料 */
    int deleteById(@Param("id") Long id);

    /** 校验病种 ID 是否有效 */
    int countDisease(@Param("diseaseId") Long diseaseId);

    /** 统计卡片：按状态统计篇数 */
    List<Map<String, Object>> countByStatus();

    /** 统计卡片：按类型统计篇数 */
    List<Map<String, Object>> countByType();
}
