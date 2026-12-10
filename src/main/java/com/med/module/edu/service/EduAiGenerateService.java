package com.med.module.edu.service;

import com.med.common.BizException;
import com.med.common.ResultCode;
import com.med.module.edu.dto.AiGenerateRequest;
import com.med.module.edu.entity.EduAiDraft;
import com.med.module.edu.entity.EduMaterial;
import com.med.module.edu.entity.EduPushRecord;
import com.med.module.edu.mapper.EduAiDraftMapper;
import com.med.module.edu.mapper.EduMaterialMapper;
import com.med.module.edu.vo.AiApproveVO;
import com.med.module.edu.vo.AiGenerateVO;
import com.med.module.ai.service.AiAssistService;
import com.med.module.patient.mapper.PatientMapper;
import com.med.module.patient.vo.PatientDiseaseVO;
import com.med.module.patient.vo.PatientVO;
import com.med.security.LoginUser;
import com.med.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;

/**
 * AI 宣教生成服务（F7-02，契约 §1）。
 *
 * 口径：
 *   生成结果一律落为 DRAFT 草稿，每次生成新建记录不覆盖旧草稿，草稿不进推送名单；
 *   approve = 人工审核：按患者病种生成一篇「已发布」资料并走 F7-03 真实推送链路
 *   （写入 edu_push_record），返回推送记录 id；
 *   生成限护士/公卫（与资料库编辑口径一致，ADMIN 全权），审核限医生及以上。
 */
@Service
public class EduAiGenerateService {

    /** 可生成宣教的角色（与资料库新建/编辑口径一致） */
    private static final Set<String> GENERATE_ROLES = Set.of("NURSE", "PH", "ADMIN");
    /** 可审核推送的角色（医生及以上） */
    private static final Set<String> APPROVE_ROLES = Set.of("DOCTOR", "ADMIN");

    private static final String STATUS_DRAFT = "DRAFT";
    private static final String DIFFICULTY_BASIC = "BASIC";
    private static final String DIFFICULTY_ADVANCED = "ADVANCED";

    private final EduAiDraftMapper aiDraftMapper;
    private final EduMaterialMapper materialMapper;
    private final PatientMapper patientMapper;
    private final AiGenerateMockTemplates mockTemplates;
    private final AiAssistService aiAssistService;

    public EduAiGenerateService(EduAiDraftMapper aiDraftMapper,
                                EduMaterialMapper materialMapper,
                                PatientMapper patientMapper,
                                AiGenerateMockTemplates mockTemplates,
                                         AiAssistService aiAssistService) {
        this.aiDraftMapper = aiDraftMapper;
        this.materialMapper = materialMapper;
        this.patientMapper = patientMapper;
        this.mockTemplates = mockTemplates;
        this.aiAssistService = aiAssistService;
    }

    /** 生成个性化宣教（契约 §1.1）：结果一律落草稿 */
    public AiGenerateVO generate(AiGenerateRequest req) {
        requireRole(GENERATE_ROLES, "当前角色无权生成宣教内容");
        PatientVO patient = patientMapper.selectById(req.getPatientId());
        if (patient == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "患者档案不存在");
        }
        long start = System.currentTimeMillis();
        String maskedName = aiAssistService.mask("患者：" + patient.getName());
        String content = aiAssistService.guard(
                mockTemplates.content(req.getDifficulty(), maskedName.replace("患者：", "")));

        EduAiDraft draft = new EduAiDraft();
        draft.setPatientId(req.getPatientId());
        draft.setDifficulty(req.getDifficulty());
        draft.setContent(content);
        draft.setStatus(STATUS_DRAFT);
        draft.setCreatorId(UserContext.require().id());
        aiDraftMapper.insertDraft(draft);

        java.util.Map<String, String> digestVars = new java.util.LinkedHashMap<>();
        digestVars.put("patientId", String.valueOf(req.getPatientId()));
        digestVars.put("difficulty", String.valueOf(req.getDifficulty()));
        digestVars.put("scene", "eduGenerate");
        aiAssistService.record(
                "eduGenerate",
                req.getPatientId(),
                aiAssistService.digest(digestVars),
                content,
                "依据：患者档案 + 阅读难度模板",
                System.currentTimeMillis() - start,
                "OK",
                null);

        AiGenerateVO vo = new AiGenerateVO();
        vo.setAiGenId(draft.getId());
        vo.setPatientId(draft.getPatientId());
        vo.setDifficulty(draft.getDifficulty());
        vo.setContent(draft.getContent());
        vo.setStatus(draft.getStatus());
        return vo;
    }

    /**
     * 审核通过并推送（契约 §1.2）：审核即生成已发布资料 + 调 F7-03 推送链路。
     * 单患者推送（生成时选定的患者），写入 edu_push_record 返回记录 id。
     */
    @Transactional
    public AiApproveVO approve(Long aiGenId) {
        requireRole(APPROVE_ROLES, "审核推送仅限医生及以上角色");
        EduAiDraft draft = aiDraftMapper.selectById(aiGenId);
        if (draft == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "生成记录不存在");
        }
        if (!STATUS_DRAFT.equals(draft.getStatus())) {
            throw new BizException("该生成记录已审核推送，请重新生成后再操作");
        }

        PatientVO patient = patientMapper.selectById(draft.getPatientId());
        if (patient == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "患者档案不存在");
        }
        List<PatientDiseaseVO> diseases = patientMapper.selectDiseasesByPatient(draft.getPatientId());
        if (diseases == null || diseases.isEmpty()) {
            throw new BizException("该患者未登记慢病病种，无法确定推送病种");
        }

        // 审核通过即发布：按患者首个病种生成一篇已发布资料（可在资料库追溯）
        EduMaterial material = new EduMaterial();
        material.setTitle(aiMaterialTitle(patient.getName()));
        material.setDiseaseId(diseases.get(0).getDiseaseId());
        material.setMaterialType("图文");
        material.setReadLevel(difficultyLabel(draft.getDifficulty()));
        material.setPublishStatus("已发布");
        material.setContent(draft.getContent());
        material.setCreatorId(UserContext.require().id());
        materialMapper.insert(material);

        // 真实推送链路：写入 F7-03 定稿表 edu_push_record，单患者单条记录
        EduPushRecord record = new EduPushRecord();
        record.setPatientId(draft.getPatientId());
        long pushId = System.currentTimeMillis();
        aiDraftMapper.insertPushRecord(pushId, material.getId(), record);
        if (record.getId() == null) {
            throw new BizException(ResultCode.SYSTEM_ERROR.code(), "推送记录生成失败，请重试");
        }

        // 草稿置已审核并回填追溯字段；重复审核在此被状态条件拦截
        if (aiDraftMapper.markApproved(aiGenId, material.getId(), record.getId()) == 0) {
            throw new BizException("该生成记录已审核推送，请重新生成后再操作");
        }

        AiApproveVO vo = new AiApproveVO();
        vo.setRecordId(record.getId());
        vo.setMaterialId(material.getId());
        return vo;
    }

    // ------------------------------------------------------------------

    private String aiMaterialTitle(String patientName) {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String title = "AI 宣教-" + patientName + "-" + date;
        return title.length() > 64 ? title.substring(0, 64) : title;
    }

    private String difficultyLabel(String difficulty) {
        return DIFFICULTY_ADVANCED.equals(difficulty) ? "进阶" : "基础";
    }

    private void requireRole(Set<String> roles, String message) {
        LoginUser user = UserContext.require();
        if (!roles.contains(user.role())) {
            throw new BizException(ResultCode.FORBIDDEN.code(), message);
        }
    }
}
