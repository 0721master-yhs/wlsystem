package com.med.module.edu.service;

import com.med.common.BizException;
import com.med.common.ResultCode;
import com.med.module.edu.dto.FeedbackQuery;
import com.med.module.edu.dto.ReadReceiptRequest;
import com.med.module.edu.entity.EduPushFeedback;
import com.med.module.edu.mapper.EduFeedbackMapper;
import com.med.module.edu.vo.FavoriteStatsVO;
import com.med.module.edu.vo.FeedbackItemVO;
import com.med.module.edu.vo.ReadReceiptVO;
import com.med.module.edu.vo.UnreadItemVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 阅读反馈服务（F7-04）。
 *
 * 口径：
 *   首次回执将 status 置 READ 并写 first_read_at；重复回执不覆盖首次时间，
 *   阅读时长累加；家属代收人仅在原值为空时回填（沿用 F7-03 设计）；
 *   未读名单固定按 status='UNREAD' 查询。
 */
@Service
public class EduFeedbackService {

    private final EduFeedbackMapper feedbackMapper;

    public EduFeedbackService(EduFeedbackMapper feedbackMapper) {
        this.feedbackMapper = feedbackMapper;
    }

    /** 患者端阅读回执：记录首次阅读时间与时长，家属代收时回填代收人 */
    @Transactional
    public ReadReceiptVO readReceipt(Long recordId, ReadReceiptRequest req) {
        EduPushFeedback record = requireRecord(recordId);

        feedbackMapper.updateReadFeedback(recordId, req.getDurationSec(), trimToNull(req.getReceiver()));

        // 重新读取：首次时间可能为本次写入（新纪录），也可能为历史已存值
        EduPushFeedback updated = requireRecord(recordId);
        ReadReceiptVO vo = new ReadReceiptVO();
        vo.setRecordId(recordId);
        vo.setFirstReadAt(updated.getFirstReadAt());
        vo.setReadStatus(updated.getStatus());
        return vo;
    }

    /** 收藏 */
    public Boolean favorite(Long recordId) {
        requireRecord(recordId);
        feedbackMapper.updateFavorited(recordId, true);
        return true;
    }

    /** 取消收藏 */
    public Boolean unfavorite(Long recordId) {
        requireRecord(recordId);
        feedbackMapper.updateFavorited(recordId, false);
        return false;
    }

    /** 未读名单：status='UNREAD' */
    public List<UnreadItemVO> unreadList(FeedbackQuery query) {
        return feedbackMapper.selectUnread(query);
    }

    /** 推送记录反馈列表（阅读状态列数据源），可按批次 / 患者过滤 */
    public List<FeedbackItemVO> feedbackList(FeedbackQuery query) {
        return feedbackMapper.selectFeedback(query);
    }

    /** 收藏统计，可按批次过滤 */
    public FavoriteStatsVO favoriteStats(FeedbackQuery query) {
        List<Map<String, Object>> rows = feedbackMapper.countFavoriteStats(query);
        Map<String, Object> row = rows.isEmpty() ? Map.of() : rows.get(0);
        long total = ((Number) row.getOrDefault("total", 0L)).longValue();
        long favorited = ((Number) row.getOrDefault("favorited", 0L)).longValue();
        FavoriteStatsVO vo = new FavoriteStatsVO();
        vo.setTotal(total);
        vo.setFavorited(favorited);
        vo.setFavoritedRate(total == 0 ? 0.0 : Math.round(favorited * 1000.0 / total) / 10.0);
        return vo;
    }

    private EduPushFeedback requireRecord(Long recordId) {
        EduPushFeedback record = feedbackMapper.selectById(recordId);
        if (record == null) {
            throw new BizException(ResultCode.NOT_FOUND);
        }
        return record;
    }

    private String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
