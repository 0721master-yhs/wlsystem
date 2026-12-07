package com.med.module.edu.service;

import com.med.common.BizException;
import com.med.common.ResultCode;
import com.med.module.edu.dto.EduPushRequest;
import com.med.module.edu.mapper.EduMaterialMapper;
import com.med.module.edu.mapper.EduPushMapper;
import com.med.module.edu.vo.MaterialVO;
import com.med.module.edu.vo.PushPreviewVO;
import com.med.module.edu.vo.PushRecipientVO;
import com.med.module.edu.vo.PushResultVO;
import com.med.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;

/**
 * 按病种推送服务（F7-03）。
 *
 * 口径：
 *   仅「已发布」资料可推送（TC-F7-01：审核通过后才可推送）；
 *   接收人 = 在管患者 ∩ 资料适用病种（TC-F7-03）；
 *   无接收人时返回空列表且不落库（TC-F7-06）；
 *   推送权限：医生、护士、公卫（与公共层权限字典 edu:push 对齐），ADMIN 全权。
 */
@Service
public class EduPushService {

    /** 可执行推送的角色 */
    private static final Set<String> PUSH_ROLES = Set.of("DOCTOR", "NURSE", "PH", "ADMIN");

    private final EduPushMapper pushMapper;
    private final EduMaterialMapper materialMapper;

    public EduPushService(EduPushMapper pushMapper, EduMaterialMapper materialMapper) {
        this.pushMapper = pushMapper;
        this.materialMapper = materialMapper;
    }

    /** 接收人预览：不落库，供前端弹窗展示名单 */
    public PushPreviewVO preview(Long materialId) {
        MaterialVO material = requirePublished(materialId);
        PushPreviewVO vo = new PushPreviewVO();
        vo.setMaterialId(material.getId());
        vo.setTitle(material.getTitle());
        vo.setDiseaseId(material.getDiseaseId());
        vo.setDiseaseName(material.getDiseaseName());
        vo.setRecipients(pushMapper.selectRecipients(materialId));
        return vo;
    }

    /**
     * 执行推送：按资料适用病种生成推送记录并返回接收人列表；
     * 无接收人时返回空结果且不写库（TC-F7-06）。
     */
    @Transactional
    public PushResultVO push(EduPushRequest req) {
        requirePushRole();
        MaterialVO material = requirePublished(req.getMaterialId());
        List<PushRecipientVO> recipients = pushMapper.selectRecipients(material.getId());

        PushResultVO result = new PushResultVO();
        result.setMaterialId(material.getId());
        result.setTitle(material.getTitle());
        result.setRecipients(recipients);
        result.setTotal(recipients.size());
        if (recipients.isEmpty()) {
            // 空推送：不产生任何记录
            result.setPushId(null);
            return result;
        }

        // 批次号取推送时刻毫秒时间戳，同一次推送的所有记录共享
        long pushId = System.currentTimeMillis();
        pushMapper.insertBatch(pushId, material.getId(), recipients);
        result.setPushId(pushId);
        return result;
    }

    /** 本月推送人次（统计卡） */
    public long monthCount() {
        String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        return pushMapper.countByMonth(month);
    }

    // ------------------------------------------------------------------

    private MaterialVO requirePublished(Long materialId) {
        MaterialVO material = materialMapper.selectById(materialId);
        if (material == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "资料不存在或已删除");
        }
        if (!EduMaterialService.STATUS_PUBLISHED.equals(material.getPublishStatus())) {
            throw new BizException("草稿 / 待审核资料不可推送，请先审核发布");
        }
        return material;
    }

    private void requirePushRole() {
        String role = UserContext.require().role();
        if (!PUSH_ROLES.contains(role)) {
            throw new BizException(ResultCode.FORBIDDEN.code(), "当前角色无权执行推送");
        }
    }
}
