package com.med.module.edu.mapper;

import com.med.module.edu.vo.PushRecipientVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 宣教推送 Mapper。SQL 见 resources/mapper/EduPushMapper.xml。
 */
@Mapper
public interface EduPushMapper {

    /** 按资料的适用病种筛选在管患者（接收人名单，预览与推送共用同一口径） */
    List<PushRecipientVO> selectRecipients(@Param("materialId") Long materialId);

    /** 批量写入推送记录（一个批次一条 SQL） */
    int insertBatch(@Param("pushId") Long pushId,
                    @Param("materialId") Long materialId,
                    @Param("recipients") List<PushRecipientVO> recipients);

    /** 统计指定月份（YYYY-MM）的推送人次 */
    long countByMonth(@Param("month") String month);

    /** 该资料最早一次推送时间（F7-05 效果评估锚点）；无推送记录返回 null */
    LocalDateTime selectFirstPushedAt(@Param("materialId") Long materialId);
}
