package com.med.module.patient.service;

import com.med.common.BizException;
import com.med.common.ResultCode;
import com.med.module.patient.dto.UpdateRiskLevelRequest;
import com.med.module.patient.entity.RiskLevelLog;
import com.med.module.patient.mapper.PatientMapper;
import com.med.module.patient.vo.MetricStatVO;
import com.med.module.patient.vo.PatientVO;
import com.med.module.patient.vo.RiskLevelLogVO;
import com.med.module.patient.vo.RiskSuggestionVO;
import com.med.security.LoginUser;
import com.med.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;

/**
 * 风险分层评分与确认（F1-03）。
 *
 * <p>评分口径（与《数据可视化设计》《项目开发分工》一致）：
 * 指标 40 + 并发症 30 + 依从性 20 + 年龄病程 10 = 100 分；
 * ≥70 极高危，≥50 高危，≥25 中危，其余低危。</p>
 *
 * <p>注意：系统只给“建议”，必须由医生确认后才写入档案，并记录变更人与原因。</p>
 */
@Service
public class RiskLevelService {

    private static final int METRIC_WINDOW_DAYS = 180;

    private static final String LEVEL_LOW = "低危";
    private static final String LEVEL_MID = "中危";
    private static final String LEVEL_HIGH = "高危";
    private static final String LEVEL_CRITICAL = "极高危";

    private final PatientMapper patientMapper;
    private final AccessService accessService;

    public RiskLevelService(PatientMapper patientMapper, AccessService accessService) {
        this.patientMapper = patientMapper;
        this.accessService = accessService;
    }

    /** 计算建议分层，不修改任何数据 */
    public RiskSuggestionVO suggest(Long patientId) {
        PatientVO patient = patientMapper.selectById(patientId);
        if (patient == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "档案不存在或已删除");
        }
        accessService.requireAccess(patientId);

        List<String> missing = new ArrayList<>();
        List<RiskSuggestionVO.RiskFactorVO> factors = new ArrayList<>();

        // 1) 指标（40 分）：近 180 天异常测量占比
        MetricStatVO stat = patientMapper.selectMetricStat(patientId, METRIC_WINDOW_DAYS);
        int total = stat == null || stat.getTotal() == null ? 0 : stat.getTotal();
        int abnormal = stat == null || stat.getAbnormal() == null ? 0 : stat.getAbnormal();
        int metricScore = total == 0 ? 0 : (int) Math.round(40.0 * abnormal / total);
        String metricDetail;
        if (total == 0) {
            metricDetail = "近 6 个月无指标记录，按 0 分计";
            missing.add("指标记录");
        } else {
            metricDetail = String.format("近 6 个月 %d 次测量中 %d 次异常，异常率 %d%%",
                    total, abnormal, Math.round(100.0 * abnormal / total));
        }
        factors.add(new RiskSuggestionVO.RiskFactorVO("指标", 40, metricScore, metricDetail));

        // 2) 并发症（30 分）：有并发症描述的已登记病种数量
        int complications = patientMapper.countComplications(patientId);
        int compScore = complications >= 2 ? 30 : complications == 1 ? 20 : 0;
        String compDetail = complications == 0
                ? "未登记并发症"
                : String.format("已登记 %d 个带并发症说明的病种", complications);
        factors.add(new RiskSuggestionVO.RiskFactorVO("并发症", 30, compScore, compDetail));

        // 3) 依从性（20 分）：取最差等级
        String adherence = patientMapper.selectWorstAdherence(patientId);
        int adhScore = 0;
        String adhDetail;
        if (adherence == null) {
            adhDetail = "无用药记录，按 0 分计";
            missing.add("用药记录");
        } else if ("不服药".equals(adherence)) {
            adhScore = 20;
            adhDetail = "用药依从性：不服药";
        } else if ("间断".equals(adherence)) {
            adhScore = 12;
            adhDetail = "用药依从性：间断";
        } else {
            adhDetail = "用药依从性：规律";
        }
        factors.add(new RiskSuggestionVO.RiskFactorVO("依从性", 20, adhScore, adhDetail));

        // 4) 年龄病程（10 分）
        int ageScore = 0;
        String ageDetail;
        // selectById 不返回 age（列表/详情接口才计算），这里用生日兜底
        Integer age = patient.getAge() != null ? patient.getAge() : ageOf(patient.getBirthday());
        if (age == null) {
            ageDetail = "未填写出生日期，按 0 分计";
            missing.add("出生日期");
        } else if (age >= 75) {
            ageScore = 10;
            ageDetail = String.format("%d 岁（≥75）", age);
        } else if (age >= 65) {
            ageScore = 6;
            ageDetail = String.format("%d 岁（65-74）", age);
        } else {
            ageDetail = String.format("%d 岁（<65）", age);
        }
        factors.add(new RiskSuggestionVO.RiskFactorVO("年龄病程", 10, ageScore, ageDetail));

        int totalScore = factors.stream().mapToInt(RiskSuggestionVO.RiskFactorVO::getScore).sum();
        String suggested = totalScore >= 70 ? LEVEL_CRITICAL
                : totalScore >= 50 ? LEVEL_HIGH
                : totalScore >= 25 ? LEVEL_MID
                : LEVEL_LOW;

        RiskSuggestionVO vo = new RiskSuggestionVO();
        vo.setCurrentLevel(patient.getRiskLevel());
        vo.setSuggestedLevel(suggested);
        vo.setTotalScore(totalScore);
        vo.setSameAsCurrent(suggested.equals(patient.getRiskLevel()));
        vo.setFactors(factors);
        vo.setMissingData(missing);
        return vo;
    }

    /** 医生确认或调整分层，写入档案并留痕 */
    @Transactional
    public RiskLevelLogVO confirm(Long patientId, UpdateRiskLevelRequest req) {
        PatientVO patient = patientMapper.selectById(patientId);
        if (patient == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "档案不存在或已删除");
        }
        accessService.requireAccess(patientId);
        String from = patient.getRiskLevel();
        String to = req.getRiskLevel();
        if (to.equals(from)) {
            throw new BizException("与当前分层一致，无需变更");
        }

        RiskSuggestionVO suggestion = suggest(patientId);
        String reason = req.getReason();
        if (reason == null || reason.isBlank()) {
            if (!to.equals(suggestion.getSuggestedLevel())) {
                throw new BizException(ResultCode.PARAM_ERROR.code(),
                        "与系统建议分层不一致时，请填写调整原因");
            }
            reason = "采纳系统建议（" + suggestion.getTotalScore() + " 分）";
        }

        patientMapper.updateRiskLevel(patientId, to);

        LoginUser operator = UserContext.get();
        RiskLevelLog log = new RiskLevelLog();
        log.setPatientId(patientId);
        log.setFromLevel(from);
        log.setToLevel(to);
        log.setTotalScore(suggestion.getTotalScore());
        log.setFactorJson(buildFactorSummary(suggestion));
        log.setReason(reason);
        log.setOperator(operator == null ? "system" : operator.name());
        log.setOperatorId(operator == null ? null : operator.id());
        patientMapper.insertRiskLog(log);

        List<RiskLevelLogVO> logs = patientMapper.selectRiskLogs(patientId);
        return logs.isEmpty() ? null : logs.get(0);
    }

    /** 分层变更历史 */
    public List<RiskLevelLogVO> history(Long patientId) {
        accessService.requireAccess(patientId);
        return patientMapper.selectRiskLogs(patientId);
    }

    private String buildFactorSummary(RiskSuggestionVO suggestion) {
        StringBuilder sb = new StringBuilder();
        for (RiskSuggestionVO.RiskFactorVO f : suggestion.getFactors()) {
            if (sb.length() > 0) {
                sb.append("；");
            }
            sb.append(f.getName()).append(" ").append(f.getScore()).append("/").append(f.getWeight());
        }
        return sb.length() > 512 ? sb.substring(0, 512) : sb.toString();
    }

    /** 供其它模块复用的等级大小比较（低→高） */
    public static int rank(String level) {
        return switch (level == null ? "" : level) {
            case LEVEL_LOW -> 1;
            case LEVEL_MID -> 2;
            case LEVEL_HIGH -> 3;
            case LEVEL_CRITICAL -> 4;
            default -> 0;
        };
    }

    /** 日期差工具：仅用于年龄兜底（patient.age 为空时由生日推） */
    static Integer ageOf(LocalDate birthday) {
        return birthday == null ? null : Period.between(birthday, LocalDate.now()).getYears();
    }
}
