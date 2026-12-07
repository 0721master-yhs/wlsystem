package com.med.module.edu.mapper;

import com.med.module.edu.entity.EduAiDraft;
import com.med.module.edu.entity.EduPushRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * AI 宣教生成 Mapper。SQL 见 resources/mapper/EduAiDraftMapper.xml。
 */
@Mapper
public interface EduAiDraftMapper {

    /** 新建生成草稿记录，回填自增主键（每次生成新建，不覆盖旧草稿） */
    int insertDraft(EduAiDraft draft);

    /** 按 ID 查询生成记录 */
    EduAiDraft selectById(@Param("id") Long id);

    /**
     * 审核通过：置 APPROVED 并回填 material_id / record_id。
     * 仅当当前状态为 DRAFT 时生效，防止重复审核；返回影响行数。
     */
    int markApproved(@Param("id") Long id,
                     @Param("materialId") Long materialId,
                     @Param("recordId") Long recordId);

    /**
     * 审核通过后的单患者推送：向 edu_push_record 写入一条 UNREAD 记录
     * （复用 F7-03 定稿表结构，接收人即生成时选定的患者）。
     * useGeneratedKeys 回填 rec.id 作为契约出参 recordId。
     */
    int insertPushRecord(@Param("pushId") Long pushId,
                         @Param("materialId") Long materialId,
                         @Param("rec") EduPushRecord rec);
}
