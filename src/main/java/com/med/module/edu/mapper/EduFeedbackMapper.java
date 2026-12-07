package com.med.module.edu.mapper;

import com.med.module.edu.dto.FeedbackQuery;
import com.med.module.edu.entity.EduPushFeedback;
import com.med.module.edu.vo.FeedbackItemVO;
import com.med.module.edu.vo.UnreadItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 阅读反馈 Mapper（F7-04）。SQL 见 resources/mapper/EduFeedbackMapper.xml。
 */
@Mapper
public interface EduFeedbackMapper {

    /** 按记录主键查询推送记录（含 F7-04 扩展三列） */
    EduPushFeedback selectById(@Param("id") Long id);

    /** 阅读回执：置 READ、首次时间取最早、时长累加、代收人只在为空时回填 */
    int updateReadFeedback(@Param("id") Long id,
                           @Param("durationSec") Integer durationSec,
                           @Param("receiver") String receiver);

    /** 收藏 / 取消收藏 */
    int updateFavorited(@Param("id") Long id, @Param("favorited") boolean favorited);

    /** 未读名单：status='UNREAD'，命中 (patient_id, status) 索引 */
    List<UnreadItemVO> selectUnread(@Param("q") FeedbackQuery q);

    /** 推送记录反馈列表（阅读状态列数据源），可按批次 / 患者过滤 */
    List<FeedbackItemVO> selectFeedback(@Param("q") FeedbackQuery q);

    /** 收藏统计：total 与 favorited 两列 */
    List<java.util.Map<String, Object>> countFavoriteStats(@Param("q") FeedbackQuery q);
}
