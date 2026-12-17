package com.med.module.edu.service;

import com.med.common.BizException;
import com.med.common.ResultCode;
import com.med.module.ai.service.AiAssistService;
import com.med.module.edu.dto.AiGenerateRequest;
import com.med.module.edu.entity.EduAiDraft;
import com.med.module.edu.entity.EduMaterial;
import com.med.module.edu.entity.EduPushRecord;
import com.med.module.edu.mapper.EduAiDraftMapper;
import com.med.module.edu.mapper.EduMaterialMapper;
import com.med.module.edu.vo.AiApproveVO;
import com.med.module.edu.vo.AiGenerateVO;
import com.med.module.metric.entity.HealthMetric;
import com.med.module.metric.mapper.MetricMapper;
import com.med.module.metric.service.MetricRules;
import com.med.module.metric.service.MetricStats;
import com.med.module.metric.support.PatientScope;
import com.med.module.patient.mapper.PatientMapper;
import com.med.module.patient.vo.PatientDiseaseVO;
import com.med.module.patient.vo.PatientVO;
import com.med.security.LoginUser;
import com.med.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * AI 宣教生成服务（F7-02，契约 §1）。
 *
 * 口径：
 *   生成走 AiAssistService 底座：内容基于患者真实病种与近 30 天指标规则化拼装，
 *   经 sanitize 清洗后拼接契约标注行，≤300 字（TC-F7-02）；
 *   结果一律落为 DRAFT 草稿，每次生成新建记录不覆盖旧草稿，草稿不进推送名单；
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

    /** 契约固定标注行（300 字口径内） */
    private static final String DISCLAIMER = "——本文由智能生成，仅供参考，不能替代医生诊疗。";
    /** 内容字数上限（含标注行，TC-F7-02） */
    private static final int MAX_CONTENT_CHARS = 300;

    private final EduAiDraftMapper aiDraftMapper;
    private final EduMaterialMapper materialMapper;
    private final PatientMapper patientMapper;
    private final MetricMapper metricMapper;
    private final AiAssistService aiAssistService;
    private final PatientScope patientScope;

    public EduAiGenerateService(EduAiDraftMapper aiDraftMapper,
                                EduMaterialMapper materialMapper,
                                PatientMapper patientMapper,
                                MetricMapper metricMapper,
                                AiAssistService aiAssistService,
                                PatientScope patientScope) {
        this.aiDraftMapper = aiDraftMapper;
        this.materialMapper = materialMapper;
        this.patientMapper = patientMapper;
        this.metricMapper = metricMapper;
        this.aiAssistService = aiAssistService;
        this.patientScope = patientScope;
    }

    /** 生成个性化宣教（契约 §1.1）：结果一律落草稿 */
    public AiGenerateVO generate(AiGenerateRequest req) {
        requireRole(GENERATE_ROLES, "当前角色无权生成宣教内容");
        // 归属校验（复用 F1 access-check 模式）：admin 放行、同团队放行、跨团队需有效调阅授权
        PatientVO patient = patientScope.require(req.getPatientId());
        List<PatientDiseaseVO> diseases = patientMapper.selectDiseasesByPatient(req.getPatientId());
        if (diseases == null || diseases.isEmpty()) {
            throw new BizException("该患者未登记慢病病种，无法生成针对性宣教");
        }
        PatientDiseaseVO disease = diseases.get(0);

        long start = System.currentTimeMillis();
        // 真实取数：病种对应的核心指标近 30 天记录（脱敏上下文，内容不含姓名）
        String metricType = resolveMetricType(disease.getDiseaseId());
        LocalDate from = LocalDate.now().minusDays(30);
        List<HealthMetric> metrics = metricMapper.selectTrend(req.getPatientId(), metricType, from);
        MetricStats stats = MetricStats.of(metrics);

        String content = buildContent(req.getDifficulty(), disease.getDiseaseName(), metricType, stats, metrics);

        EduAiDraft draft = new EduAiDraft();
        draft.setPatientId(req.getPatientId());
        draft.setDifficulty(req.getDifficulty());
        draft.setContent(content);
        draft.setStatus(STATUS_DRAFT);
        draft.setCreatorId(UserContext.require().id());
        aiDraftMapper.insertDraft(draft);

        // AiAssistService 留痕：脱敏输入摘要 + 清洗后输出 + 依据 + 耗时
        long duration = System.currentTimeMillis() - start;
        java.util.Map<String, String> digestVars = new java.util.LinkedHashMap<>();
        digestVars.put("patientId", String.valueOf(req.getPatientId()));
        digestVars.put("difficulty", req.getDifficulty());
        digestVars.put("diseaseName", disease.getDiseaseName());
        digestVars.put("metricType", metricType);
        digestVars.put("recordCount", String.valueOf(stats.getCount()));
        digestVars.put("latest", stats.getLatest() == null ? "" : format(stats.getLatest()));
        aiAssistService.record(
                "eduGenerate",
                req.getPatientId(),
                aiAssistService.digest(digestVars),
                content,
                basisOf(disease.getDiseaseName(), metricType, stats),
                duration,
                "DEGRADED",
                "规则生成（大模型未接入）");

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

        // 归属校验（复用 F1 access-check 模式）：以草稿所属患者为准，防跨团队审核推送
        PatientVO patient = patientScope.require(draft.getPatientId());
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

    /** 基于真实病种 + 近 30 天指标规则化拼装内容，清洗后拼契约标注行，≤300 字 */
    private String buildContent(String difficulty, String diseaseName, String metricType,
                                MetricStats stats, List<HealthMetric> metrics) {
        String body;
        if (stats.getCount() == 0) {
            body = "针对" + diseaseName + "的宣教提示：近 30 天暂无" + metricType
                    + "测量记录，建议先完成测量再看个性化提示。日常请保持规律作息、均衡饮食、"
                    + "遵医嘱用药并按随访计划复诊；如有不适请及时联系家庭医生。";
        } else {
            HealthMetric latestMetric = metrics.stream()
                    .max(Comparator.comparing(HealthMetric::getMeasureDate)
                            .thenComparing(HealthMetric::getId))
                    .orElse(null);
            String latestDate = latestMetric != null
                    ? latestMetric.getMeasureDate().format(DateTimeFormatter.ofPattern("MM-dd")) : "";
            String latest = format(stats.getLatest());
            String rate = stats.getControlRate() == null ? "—" : format(stats.getControlRate());
            if (DIFFICULTY_ADVANCED.equals(difficulty)) {
                body = "针对" + diseaseName + "的宣教要点：近 30 天" + metricType + "记录 " + stats.getCount()
                        + " 次，最近一次 " + latest + MetricRules.unitOf(metricType) + "（" + latestDate
                        + "），达标率 " + rate + "%（目标：" + MetricRules.controlTarget(metricType) + "）。"
                        + "建议：一、规律监测并记录数值，关注变化趋势；二、严格遵医嘱用药，勿自行调整剂量或停药；"
                        + "三、饮食与运动管理相结合，控制体重；四、按随访计划复诊，就诊时携带测量记录。"
                        + "若" + metricType + "持续异常或出现不适，请尽快就医。";
            } else {
                body = "针对" + diseaseName + "的宣教提示：近 30 天共记录 " + stats.getCount() + " 次"
                        + metricType + "，最近一次 " + latest + MetricRules.unitOf(metricType) + "（" + latestDate
                        + "），达标率 " + rate + "%。请保持规律作息与均衡饮食，遵医嘱按时服药，适量运动，"
                        + "并按随访计划定期复诊；如有不适请及时联系家庭医生。";
            }
        }
        // AiAssistService 清洗（去诊断性措辞、截超长），再统一拼接契约标注行并控制 300 字
        String cleaned = aiAssistService.sanitize(body);
        String full = cleaned.endsWith(DISCLAIMER) ? cleaned : cleaned + DISCLAIMER;
        if (full.length() > MAX_CONTENT_CHARS) {
            full = full.substring(0, MAX_CONTENT_CHARS - DISCLAIMER.length()) + DISCLAIMER;
        }
        return full;
    }

    /** 病种 → 核心指标类型（与趋势解读口径一致：糖尿病看空腹血糖，其余看血压） */
    private String resolveMetricType(Long diseaseId) {
        if (diseaseId != null) {
            java.util.Map<String, Object> disease = metricMapper.selectDisease(diseaseId);
            if (disease != null) {
                String name = String.valueOf(disease.get("diseaseName"));
                return name.contains("糖尿") ? "空腹血糖" : "血压";
            }
        }
        return "血压";
    }

    private String basisOf(String diseaseName, String metricType, MetricStats stats) {
        return "依据：" + diseaseName + "病种 + 近 30 天" + metricType
                + "记录 " + stats.getCount() + " 次 + 阅读难度";
    }

    private String aiMaterialTitle(String patientName) {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String title = "AI 宣教-" + patientName + "-" + date;
        return title.length() > 64 ? title.substring(0, 64) : title;
    }

    private String difficultyLabel(String difficulty) {
        return DIFFICULTY_ADVANCED.equals(difficulty) ? "进阶" : "基础";
    }

    private String format(BigDecimal value) {
        if (value == null) {
            return "—";
        }
        return value.setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    private void requireRole(Set<String> roles, String message) {
        LoginUser user = UserContext.require();
        if (!roles.contains(user.role())) {
            throw new BizException(ResultCode.FORBIDDEN.code(), message);
        }
    }
}
