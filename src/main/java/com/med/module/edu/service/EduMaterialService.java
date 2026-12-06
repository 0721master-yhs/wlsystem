package com.med.module.edu.service;

import com.med.common.BizException;
import com.med.common.PageResult;
import com.med.common.ResultCode;
import com.med.module.edu.dto.MaterialQuery;
import com.med.module.edu.dto.MaterialSaveRequest;
import com.med.module.edu.entity.EduMaterial;
import com.med.module.edu.mapper.EduMaterialMapper;
import com.med.module.edu.vo.MaterialSummaryVO;
import com.med.module.edu.vo.MaterialVO;
import com.med.security.LoginUser;
import com.med.security.UserContext;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 资料库服务（F7-01）。
 *
 * 权限口径（与权限字典对齐，如字典调整只需改这两个集合）：
 *   新建 / 编辑 / 提交审核：护士（NURSE）、公卫（PH），管理员（ADMIN）全权；
 *   审核 / 发布：医生（DOCTOR）及以上，即 DOCTOR、ADMIN。
 */
@Service
public class EduMaterialService {

    /** 资料类型 */
    private static final Set<String> MATERIAL_TYPES = Set.of("图文", "音频", "问答");
    /** 阅读难度 */
    private static final Set<String> READ_LEVELS = Set.of("基础", "进阶");
    /** 资料状态 */
    private static final Set<String> STATUSES = Set.of("草稿", "待审核", "已发布");

    static final String STATUS_DRAFT = "草稿";
    static final String STATUS_PENDING = "待审核";
    static final String STATUS_PUBLISHED = "已发布";

    /** 可新建 / 编辑资料的角色 */
    private static final Set<String> EDIT_ROLES = Set.of("NURSE", "PH", "ADMIN");
    /** 可审核 / 发布资料的角色（医生及以上） */
    private static final Set<String> REVIEW_ROLES = Set.of("DOCTOR", "ADMIN");

    private final EduMaterialMapper materialMapper;

    public EduMaterialService(EduMaterialMapper materialMapper) {
        this.materialMapper = materialMapper;
    }

    /** 分页查询，支持按病种 / 类型 / 状态筛选 */
    public PageResult<MaterialVO> page(MaterialQuery query) {
        int page = query.pageSafe();
        int size = query.sizeSafe();
        long total = materialMapper.countPage(query);
        List<MaterialVO> list = total == 0
                ? List.of()
                : materialMapper.selectPage(query, query.offset(), size);
        return PageResult.of(total, page, size, list);
    }

    public MaterialVO detail(Long id) {
        MaterialVO vo = materialMapper.selectById(id);
        if (vo == null) {
            throw notFound();
        }
        return vo;
    }

    /** 新建资料，初始状态固定为草稿，创建人取当前登录用户 */
    public MaterialVO create(MaterialSaveRequest req) {
        requireRole(EDIT_ROLES, "仅护士、公卫人员可新建资料");
        validateSave(req);

        EduMaterial material = new EduMaterial();
        material.setTitle(req.getTitle().trim());
        material.setDiseaseId(req.getDiseaseId());
        material.setMaterialType(req.getMaterialType());
        material.setReadLevel(req.getReadLevel());
        material.setPublishStatus(STATUS_DRAFT);
        material.setContent(req.getContent());
        material.setCreatorId(UserContext.require().id());
        materialMapper.insert(material);
        return detail(material.getId());
    }

    /** 编辑资料：已发布的资料不允许直接改，需先走流程重新起草 */
    public MaterialVO update(Long id, MaterialSaveRequest req) {
        requireRole(EDIT_ROLES, "仅护士、公卫人员可编辑资料");
        validateSave(req);
        MaterialVO existing = requireMaterial(id);
        if (STATUS_PUBLISHED.equals(existing.getPublishStatus())) {
            throw new BizException("已发布的资料不可编辑，请先重新起草");
        }
        EduMaterial material = new EduMaterial();
        material.setTitle(req.getTitle().trim());
        material.setDiseaseId(req.getDiseaseId());
        material.setMaterialType(req.getMaterialType());
        material.setReadLevel(req.getReadLevel());
        material.setContent(req.getContent());
        materialMapper.update(id, material);
        return detail(id);
    }

    /** 提交审核：草稿 → 待审核 */
    public MaterialVO submit(Long id) {
        requireRole(EDIT_ROLES, "仅护士、公卫人员可提交审核");
        requireMaterial(id);
        transition(id, STATUS_DRAFT, STATUS_PENDING, "只有草稿可以提交审核");
        return detail(id);
    }

    /** 审核发布：待审核 → 已发布，仅医生及以上 */
    public MaterialVO publish(Long id) {
        requireRole(REVIEW_ROLES, "审核发布仅限医生及以上角色");
        requireMaterial(id);
        transition(id, STATUS_PENDING, STATUS_PUBLISHED, "只有待审核资料可以发布");
        return detail(id);
    }

    /** 删除资料：已发布的资料可能已被推送，不允许删除 */
    public void delete(Long id) {
        requireRole(EDIT_ROLES, "仅护士、公卫人员可删除资料");
        MaterialVO existing = requireMaterial(id);
        if (STATUS_PUBLISHED.equals(existing.getPublishStatus())) {
            throw new BizException("已发布的资料不可删除");
        }
        materialMapper.deleteById(id);
    }

    /** 统计卡数据：总数、各类型篇数、各状态篇数 */
    public MaterialSummaryVO summary() {
        MaterialSummaryVO vo = new MaterialSummaryVO();
        Map<String, Long> byStatus = toCountMap(materialMapper.countByStatus(), "statusKey");
        Map<String, Long> byType = toCountMap(materialMapper.countByType(), "typeKey");
        vo.setDraftCount(byStatus.getOrDefault(STATUS_DRAFT, 0L));
        vo.setPendingReviewCount(byStatus.getOrDefault(STATUS_PENDING, 0L));
        vo.setPublishedCount(byStatus.getOrDefault(STATUS_PUBLISHED, 0L));
        vo.setImageTextCount(byType.getOrDefault("图文", 0L));
        vo.setAudioCount(byType.getOrDefault("音频", 0L));
        vo.setQaCount(byType.getOrDefault("问答", 0L));
        vo.setTotal(vo.getDraftCount() + vo.getPendingReviewCount() + vo.getPublishedCount());
        return vo;
    }

    // ------------------------------------------------------------------

    private void validateSave(MaterialSaveRequest req) {
        if (!MATERIAL_TYPES.contains(req.getMaterialType())) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "资料类型只支持图文 / 音频 / 问答");
        }
        if (!READ_LEVELS.contains(req.getReadLevel())) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "阅读难度只支持基础 / 进阶");
        }
        if (materialMapper.countDisease(req.getDiseaseId()) == 0) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "适用病种不存在或已停用");
        }
    }

    /** 状态单向流转：草稿 → 待审核 → 已发布，带前置状态条件防并发回退 */
    private void transition(Long id, String from, String to, String message) {
        if (materialMapper.updateStatus(id, from, to) == 0) {
            throw new BizException(message);
        }
    }

    private MaterialVO requireMaterial(Long id) {
        MaterialVO vo = materialMapper.selectById(id);
        if (vo == null) {
            throw notFound();
        }
        return vo;
    }

    private void requireRole(Set<String> roles, String message) {
        LoginUser user = UserContext.require();
        if (!roles.contains(user.role())) {
            throw new BizException(ResultCode.FORBIDDEN.code(), message);
        }
    }

    private BizException notFound() {
        return new BizException(ResultCode.NOT_FOUND.code(), "资料不存在或已删除");
    }

    private Map<String, Long> toCountMap(List<Map<String, Object>> rows, String keyColumn) {
        return rows.stream().collect(java.util.stream.Collectors.toMap(
                row -> String.valueOf(row.get(keyColumn)),
                row -> ((Number) row.get("cnt")).longValue()));
    }
}
