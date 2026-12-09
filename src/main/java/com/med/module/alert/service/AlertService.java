package com.med.module.alert.service;

import com.med.common.BizException;
import com.med.common.PageResult;
import com.med.common.ResultCode;
import com.med.module.alert.dto.AlertDispatchRequest;
import com.med.module.alert.dto.AlertHandleRequest;
import com.med.module.alert.dto.AlertRuleUpdateRequest;
import com.med.module.alert.entity.AlertRecord;
import com.med.module.alert.mapper.AlertMapper;
import com.med.module.alert.vo.AlertDetailVO;
import com.med.module.alert.vo.AlertHandleResultVO;
import com.med.module.alert.vo.AlertItemVO;
import com.med.module.alert.vo.AlertRuleVO;
import com.med.module.alert.vo.AlertStatisticsVO;
import com.med.module.alert.vo.LevelStatVO;
import com.med.module.alert.vo.TypeStatVO;
import com.med.module.metric.entity.HealthMetric;
import com.med.module.metric.mapper.MetricMapper;
import com.med.module.metric.service.MetricRules;
import com.med.module.metric.support.PatientScope;
import com.med.module.patient.vo.PatientVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 预警干预（F6）：由指标异常生成预警，支持分派、处置、闭环统计与规则维护。
 */
@Service
public class AlertService {

    private static final String TYPE_METRIC = "指标异常";
    private static final String STATUS_WAIT = "待处置";
    private static final String STATUS_DOING = "处置中";
    private static final String STATUS_CLOSED = "已闭环";
    private static final List<String> LEVELS = List.of("一般", "较重", "紧急");

    private final AlertMapper alertMapper;
    private final MetricMapper metricMapper;
    private final PatientScope patientScope;

    public AlertService(AlertMapper alertMapper, MetricMapper metricMapper, PatientScope patientScope) {
        this.alertMapper = alertMapper;
        this.metricMapper = metricMapper;
        this.patientScope = patientScope;
    }

    /**
     * 指标入库后判定并生成预警：按超出幅度分级，连续异常升一级，同患者同类型未闭环则复用。
     */
    @Transactional
    public AlertRecord evaluate(HealthMetric metric, PatientVO patient) {
        AlertRuleVO rule = metric.getDiseaseId() == null ? null
                : alertMapper.selectRuleByMetric(metric.getDiseaseId(), metric.getMetricType());
        BigDecimal ratio = maxRatio(metric);
        int recent = alertMapper.countRecentAbnormal(metric.getPatientId(), metric.getMetricType(),
                metric.getMeasureDate().minusDays(7));
        String level = resolveLevel(ratio, recent, rule);
        String reason = buildReason(metric, ratio, recent);

        AlertRecord existing = alertMapper.selectOpen(metric.getPatientId(), TYPE_METRIC);
        if (existing != null) {
            String merged = higher(existing.getLevel(), level);
            LocalDateTime deadline = LocalDateTime.now().plusHours(deadlineHours(merged));
            alertMapper.updateFromMetric(existing.getId(), merged, reason, metric.getMeasureDate(),
                    metric.getId(), deadline);
            metricMapper.updateAbnormal(metric.getId(), 1, existing.getId());
            existing.setLevel(merged);
            existing.setTriggerReason(reason);
            existing.setTriggerDate(metric.getMeasureDate());
            existing.setMetricId(metric.getId());
            existing.setDeadline(deadline);
            return existing;
        }

        AlertRecord alert = new AlertRecord();
        alert.setPatientId(metric.getPatientId());
        alert.setAlertType(TYPE_METRIC);
        alert.setLevel(level);
        alert.setTriggerReason(reason);
        alert.setTriggerDate(metric.getMeasureDate());
        alert.setHandlerId(patient.getDoctorId());
        alert.setHandleStatus(STATUS_WAIT);
        alert.setDeadline(LocalDateTime.now().plusHours(deadlineHours(level)));
        alert.setMetricId(metric.getId());
        alert.setEscalateFlag(0);
        alertMapper.insert(alert);
        metricMapper.updateAbnormal(metric.getId(), 1, alert.getId());
        return alert;
    }

    /** 人工取消异常时同步关闭关联预警，避免列表长期挂起。 */
    @Transactional
    public void cancelByMetric(Long metricId) {
        alertMapper.closeByMetric(metricId, "指标复核后取消异常");
    }

    public PageResult<AlertItemVO> page(String level, String handleStatus, Integer page, Integer size) {
        int current = page == null || page < 1 ? 1 : page;
        int limit = size == null || size < 1 ? 10 : Math.min(size, 100);
        String team = patientScope.teamFilter();
        long total = alertMapper.countPage(level, handleStatus, team);
        List<AlertItemVO> list = alertMapper.selectPage(level, handleStatus, team,
                limit, (current - 1) * limit);
        return PageResult.of(total, current, limit, list);
    }

    public AlertDetailVO detail(Long id) {
        requireAlert(id);
        // requireAlert 已按团队/授权校验，详情不再重复过滤
        return alertMapper.selectDetail(id, null);
    }

    @Transactional
    public AlertHandleResultVO handle(Long id, AlertHandleRequest req) {
        AlertRecord alert = requireAlert(id);
        String status = req.getHandleStatus();
        if (!STATUS_WAIT.equals(status) && !STATUS_DOING.equals(status) && !STATUS_CLOSED.equals(status)) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "处置状态只能是 待处置/处置中/已闭环");
        }
        if (STATUS_CLOSED.equals(status) && isBlank(req.getHandleNote())) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "闭环前请填写处置说明");
        }
        LocalDateTime now = LocalDateTime.now();
        BigDecimal responseHours = alert.getResponseHours();
        if (responseHours == null && alert.getCreatedAt() != null) {
            responseHours = BigDecimal.valueOf(
                            ChronoUnit.MINUTES.between(alert.getCreatedAt(), now) / 60.0)
                    .setScale(2, RoundingMode.HALF_UP);
        }
        LocalDateTime closedAt = STATUS_CLOSED.equals(status) ? now : null;
        alertMapper.updateHandle(id, status, req.getHandleNote(), closedAt, responseHours);

        if (req.getNextPlanDate() != null) {
            createFollowupTask(alert, req.getNextPlanDate());
        }
        return new AlertHandleResultVO(id, status, closedAt);
    }

    @Transactional
    public void dispatch(Long id, AlertDispatchRequest req) {
        AlertRecord alert = requireAlert(id);
        LocalDateTime deadline = req.getDeadline();
        if (deadline == null) {
            deadline = LocalDateTime.now().plusHours(deadlineHours(alert.getLevel()));
        }
        alertMapper.updateDispatch(id, req.getHandlerId(), deadline);
    }

    public AlertStatisticsVO statistics(LocalDate from, LocalDate to, String teamName) {
        String team = patientScope.teamFilter();
        if (team == null && teamName != null && !teamName.isBlank()) {
            team = teamName;
        }
        Map<String, Object> summary = alertMapper.selectSummary(from, to, team);
        AlertStatisticsVO vo = new AlertStatisticsVO();
        vo.setTotal(intValue(summary, "total"));
        vo.setClosed(intValue(summary, "closed"));
        int total = vo.getTotal() == null ? 0 : vo.getTotal();
        int closed = vo.getClosed() == null ? 0 : vo.getClosed();
        vo.setClosureRate(total == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(closed * 100.0 / total).setScale(1, RoundingMode.HALF_UP));
        BigDecimal avg = decimalValue(summary, "avgResponseHours");
        vo.setAvgResponseHours(avg == null ? BigDecimal.ZERO : avg.setScale(1, RoundingMode.HALF_UP));
        List<LevelStatVO> levels = alertMapper.selectLevelStats(from, to, team);
        List<TypeStatVO> types = alertMapper.selectTypeStats(from, to, team);
        vo.setByLevel(levels);
        vo.setByType(types);
        return vo;
    }

    public List<AlertRuleVO> rules(Long diseaseId) {
        return alertMapper.selectRules(diseaseId);
    }

    @Transactional
    public AlertRuleVO updateRule(Long id, AlertRuleUpdateRequest req) {
        if (req.getLevel() != null && !LEVELS.contains(req.getLevel())) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "预警等级只能是 一般/较重/紧急");
        }
        if (req.getUpperLimit() != null && req.getLowerLimit() != null
                && req.getUpperLimit().compareTo(req.getLowerLimit()) <= 0) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "上限必须大于下限");
        }
        alertMapper.updateRule(id, req.getUpperLimit(), req.getLowerLimit(),
                req.getLevel(), req.getWindowDays());
        return alertMapper.selectRules(null).stream()
                .filter(rule -> rule.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new BizException(ResultCode.NOT_FOUND.code(), "预警规则不存在"));
    }

    private AlertRecord requireAlert(Long id) {
        AlertRecord alert = alertMapper.selectById(id);
        if (alert == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "预警记录不存在");
        }
        patientScope.require(alert.getPatientId());
        return alert;
    }

    private void createFollowupTask(AlertRecord alert, LocalDate planDate) {
        Map<String, Object> plan = alertMapper.selectActivePlan(alert.getPatientId());
        if (plan == null || plan.get("planId") == null) {
            return;
        }
        Long planId = ((Number) plan.get("planId")).longValue();
        Long doctorId = plan.get("doctorId") == null ? null : ((Number) plan.get("doctorId")).longValue();
        Long executor = alert.getHandlerId() != null ? alert.getHandlerId() : doctorId;
        if (executor == null) {
            return;
        }
        PatientVO patient = patientScope.require(alert.getPatientId());
        alertMapper.insertTask(planId, planDate, executor, patient.getRiskLevel());
    }

    private String resolveLevel(BigDecimal ratio, int recent, AlertRuleVO rule) {
        String level = rule == null || rule.getLevel() == null ? "一般" : rule.getLevel();
        int window = rule == null || rule.getWindowDays() == null ? 3 : rule.getWindowDays();
        if (ratio.compareTo(new BigDecimal("0.20")) >= 0) {
            return "紧急";
        }
        if (ratio.compareTo(new BigDecimal("0.10")) >= 0) {
            level = higher(level, "较重");
        }
        if (recent >= Math.max(window, 2)) {
            level = higher(level, "较重");
        }
        return level;
    }

    private String higher(String current, String candidate) {
        return LEVELS.indexOf(candidate) > LEVELS.indexOf(current) ? candidate : current;
    }

    private BigDecimal maxRatio(HealthMetric metric) {
        BigDecimal ratio = MetricRules.exceedRatio(metric.getMetricType(), metric.getMetricValue());
        if (metric.getMetricValue2() != null) {
            BigDecimal ratio2 = MetricRules.exceedRatio(metric.getMetricType(), metric.getMetricValue2());
            ratio = ratio.max(ratio2);
        }
        return ratio;
    }

    private String buildReason(HealthMetric metric, BigDecimal ratio, int recent) {
        StringBuilder sb = new StringBuilder();
        sb.append(metric.getMetricType()).append(' ').append(metric.getMetricValue());
        if (metric.getMetricValue2() != null) {
            sb.append('/').append(metric.getMetricValue2());
        }
        sb.append(' ').append(metric.getUnit());
        if (ratio.compareTo(BigDecimal.ZERO) > 0) {
            sb.append("，超出上限 ").append(ratio.multiply(BigDecimal.valueOf(100))
                    .setScale(0, RoundingMode.HALF_UP)).append('%');
        } else {
            sb.append("，低于下限");
        }
        sb.append("；近 7 天累计异常 ").append(recent).append(" 次");
        return sb.toString();
    }

    private int deadlineHours(String level) {
        return switch (level) {
            case "紧急" -> 12;
            case "较重" -> 24;
            default -> 48;
        };
    }

    private int intValue(Map<String, Object> map, String key) {
        Object value = map == null ? null : map.get(key);
        return value == null ? 0 : ((Number) value).intValue();
    }

    private BigDecimal decimalValue(Map<String, Object> map, String key) {
        Object value = map == null ? null : map.get(key);
        if (value == null) {
            return null;
        }
        return value instanceof BigDecimal bd ? bd : BigDecimal.valueOf(((Number) value).doubleValue());
    }

    private boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
