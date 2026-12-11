package com.med.module.ai.service;

import com.med.module.ai.vo.AiBasisVO;
import com.med.module.ai.vo.AiMeasurementsVO;
import com.med.module.ai.vo.AiSuggestionVO;
import com.med.module.ai.vo.AiTrendVO;
import com.med.module.metric.entity.HealthMetric;
import com.med.module.metric.mapper.MetricMapper;
import com.med.module.metric.service.MetricRules;
import com.med.module.metric.service.MetricStats;
import com.med.module.metric.support.PatientScope;
import com.med.module.patient.vo.PatientVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 趋势解读（F2-05）：默认使用可解释的规则解读，模型服务未启用时返回 DEGRADED，
 * 保留依据、测量概况与降级原因，不输出诊断结论。
 */
@Service
public class AiTrendService {

    private static final String CAPABILITY = "trendExplain";
    private static final String WARNING = "智能生成，仅供参考，不构成诊断";
    private static final String DEGRADED = "智能服务未启用（规则解读）";

    private final MetricMapper metricMapper;
    private final PatientScope patientScope;
    private final AiAssistService aiAssistService;

    public AiTrendService(MetricMapper metricMapper, PatientScope patientScope,
                          AiAssistService aiAssistService) {
        this.metricMapper = metricMapper;
        this.patientScope = patientScope;
        this.aiAssistService = aiAssistService;
    }

    public AiTrendVO explain(Long patientId, Long diseaseId) {
        long start = System.currentTimeMillis();
        PatientVO patient = patientScope.require(patientId);
        String metricType = resolveMetricType(patientId, diseaseId);

        LocalDate from = LocalDate.now().minusMonths(6);
        List<HealthMetric> metrics = metricMapper.selectTrend(patientId, metricType, from);
        MetricStats stats = MetricStats.of(metrics);

        AiTrendVO vo = new AiTrendVO();
        vo.setStatus("DEGRADED");
        vo.setWarning(WARNING);
        vo.setDegradedReason(DEGRADED);
        vo.setConfirmRequired(true);
        vo.setBasis(new ArrayList<>());
        AiMeasurementsVO measurements = new AiMeasurementsVO();
        measurements.setCount(stats.getCount());
        measurements.setControlRate(stats.getControlRate());
        measurements.setFluctuation(stats.getFluctuation());
        vo.setMeasurements(measurements);

        if (stats.getCount() == 0) {
            vo.setContent("近 6 个月未记录" + metricType + "，暂时无法判断趋势。建议先补录至少 3 次测量，"
                    + "并确认测量单位与时间。当前分层「" + patient.getRiskLevel() + "」沿用档案记录。");
            vo.getBasis().add(new AiBasisVO("近 6 个月无" + metricType + "记录"));
            vo.getBasis().add(new AiBasisVO("当前档案分层：" + patient.getRiskLevel()));
            vo.setSuggestion(new AiSuggestionVO(patient.getRiskLevel(), "缺少指标数据，暂沿用现有分层"));
        } else {
            String latest = format(stats.getLatest());
            String content = "近 6 个月共记录 " + stats.getCount() + " 次" + metricType
                    + "，平均 " + format(stats.getAvg())
                    + (stats.getAvg2() != null ? "/" + format(stats.getAvg2()) : "")
                    + "，达标率 " + format(stats.getControlRate()) + "%；最近一次 " + latest
                    + "，波动幅度约 " + format(stats.getFluctuation()) + "%。"
                    + evaluation(stats.getControlRate())
                    + "建议结合用药、饮食与随访情况综合判断，必要时调整随访频次。";
            vo.setContent(content);
            vo.getBasis().add(new AiBasisVO("近 6 个月记录 " + stats.getCount() + " 次" + metricType));
            vo.getBasis().add(new AiBasisVO("达标率 " + format(stats.getControlRate()) + "%"));
            vo.getBasis().add(new AiBasisVO("最近一次 " + latest + " " + MetricRules.unitOf(metricType)));
            vo.getBasis().add(new AiBasisVO(MetricRules.controlTarget(metricType)));
            vo.setSuggestion(new AiSuggestionVO(suggestLevel(stats.getControlRate(), patient.getRiskLevel()),
                    "近 6 个月达标率 " + format(stats.getControlRate())
                            + "%，波动约 " + format(stats.getFluctuation()) + "%"));
        }

        long duration = System.currentTimeMillis() - start;
        vo.setContent(aiAssistService.sanitize(vo.getContent()));
        vo.setDurationMs(duration);

        java.util.Map<String, String> digestVars = new java.util.LinkedHashMap<>();
        digestVars.put("patientId", String.valueOf(patientId));
        digestVars.put("metricType", metricType);
        digestVars.put("months", "6");
        Long recordId = aiAssistService.record(
                CAPABILITY,
                patientId,
                aiAssistService.digest(digestVars),
                aiAssistService.sanitize(vo.getContent()),
                vo.getBasis().stream().map(AiBasisVO::getLabel).collect(Collectors.joining("；")),
                duration,
                vo.getStatus(),
                vo.getDegradedReason());
        vo.setRecordId(recordId);
        return vo;
    }

    private String resolveMetricType(Long patientId, Long diseaseId) {
        Long id = diseaseId != null ? diseaseId : metricMapper.selectFirstDiseaseId(patientId);
        if (id != null) {
            Map<String, Object> disease = metricMapper.selectDisease(id);
            if (disease != null) {
                String name = String.valueOf(disease.get("diseaseName"));
                return name.contains("糖尿") ? "空腹血糖" : "血压";
            }
        }
        return "血压";
    }

    private String evaluation(BigDecimal controlRate) {
        double rate = controlRate == null ? 0 : controlRate.doubleValue();
        if (rate >= 80) {
            return "整体控制较稳定，可维持当前随访频次。";
        }
        if (rate >= 60) {
            return "控制情况一般，仍有提升空间。";
        }
        if (rate >= 30) {
            return "控制不理想，建议加强随访与用药依从性管理。";
        }
        return "控制较差，建议尽快门诊复诊并评估治疗方案。";
    }

    private String suggestLevel(BigDecimal controlRate, String currentRisk) {
        double rate = controlRate == null ? 0 : controlRate.doubleValue();
        String level;
        if (rate < 30) {
            level = "高危";
        } else if (rate < 60) {
            level = "中危";
        } else {
            level = "低危";
        }
        if ("极高危".equals(currentRisk) && rate < 50) {
            return "极高危";
        }
        return level;
    }

    private String format(BigDecimal value) {
        if (value == null) {
            return "—";
        }
        return value.setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
