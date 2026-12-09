package com.med.module.metric.service;

import com.med.common.BizException;
import com.med.common.PageResult;
import com.med.common.ResultCode;
import com.med.module.alert.entity.AlertRecord;
import com.med.module.alert.service.AlertService;
import com.med.module.metric.dto.AbnormalMarkRequest;
import com.med.module.metric.dto.MetricCreateRequest;
import com.med.module.metric.entity.HealthMetric;
import com.med.module.metric.mapper.MetricMapper;
import com.med.module.metric.support.PatientScope;
import com.med.module.metric.vo.FocusItemVO;
import com.med.module.metric.vo.MetricCompareVO;
import com.med.module.metric.vo.MetricItemVO;
import com.med.module.metric.vo.MetricTrendStatVO;
import com.med.module.metric.vo.MetricTrendVO;
import com.med.module.metric.vo.RecordResultVO;
import com.med.module.metric.vo.ThresholdVO;
import com.med.module.metric.vo.TrendOverlayVO;
import com.med.module.metric.vo.TrendOverlaysVO;
import com.med.module.metric.vo.TrendPointVO;
import com.med.module.patient.vo.PatientVO;
import com.med.security.LoginUser;
import com.med.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 指标记录（F2）：录入校验、异常判定、趋势统计、季度对比与人工复核。
 */
@Service
public class MetricService {

    private final MetricMapper metricMapper;
    private final AlertService alertService;
    private final PatientScope patientScope;

    public MetricService(MetricMapper metricMapper, AlertService alertService, PatientScope patientScope) {
        this.metricMapper = metricMapper;
        this.alertService = alertService;
        this.patientScope = patientScope;
    }

    @Transactional
    public RecordResultVO record(MetricCreateRequest req) {
        PatientVO patient = patientScope.require(req.getPatientId());
        if (!"在管".equals(patient.getStatus())) {
            throw new BizException(ResultCode.BIZ_ERROR.code(), "该患者当前不是「在管」状态，不能录入指标");
        }
        String metricType = req.getMetricType();
        MetricRules.validate(metricType, req.getValue(), req.getValue2());

        Long diseaseId = req.getDiseaseId() != null ? req.getDiseaseId()
                : metricMapper.selectFirstDiseaseId(req.getPatientId());
        if (diseaseId == null) {
            throw new BizException(ResultCode.BIZ_ERROR.code(), "该患者尚未登记病种，请先在健康档案登记");
        }
        String unit = req.getUnit() == null || req.getUnit().isBlank()
                ? MetricRules.unitOf(metricType) : req.getUnit();
        if (!MetricRules.unitOf(metricType).equals(unit)) {
            throw new BizException(ResultCode.PARAM_ERROR.code(),
                    "计量单位与指标不匹配，应为 " + MetricRules.unitOf(metricType));
        }

        HealthMetric metric = new HealthMetric();
        metric.setPatientId(req.getPatientId());
        metric.setDiseaseId(diseaseId);
        metric.setMetricType(metricType);
        metric.setMetricValue(req.getValue());
        metric.setMetricValue2(req.getValue2());
        metric.setUnit(unit);
        metric.setMeasureDate(req.getMeasureDate());
        metric.setMeasureWay(req.getMeasureWay() == null || req.getMeasureWay().isBlank()
                ? "随访测量" : req.getMeasureWay());
        boolean abnormal = MetricRules.isAbnormal(metricType, req.getValue(), req.getValue2());
        metric.setAbnormalFlag(abnormal ? 1 : 0);
        metric.setRecorderId(UserContext.require().id());
        metricMapper.insert(metric);

        RecordResultVO result = new RecordResultVO();
        result.setId(metric.getId());
        result.setAbnormalFlag(metric.getAbnormalFlag());
        if (abnormal) {
            AlertRecord alert = alertService.evaluate(metric, patient);
            result.setAlertId(alert.getId());
            result.setLevel(alert.getLevel());
            result.setMessage("已记录；指标异常，已生成" + alert.getLevel() + "预警，请及时处置");
        } else {
            result.setMessage("已记录；指标在目标范围内");
        }
        return result;
    }

    public PageResult<MetricItemVO> page(Long patientId, String metricType, LocalDate from,
                                         LocalDate to, Integer page, Integer size) {
        if (patientId != null) {
            patientScope.require(patientId);
        }
        int current = page == null || page < 1 ? 1 : page;
        int limit = size == null || size < 1 ? 10 : Math.min(size, 100);
        // 指定患者时已通过 PatientScope 校验（含跨团队授权），不再按团队过滤
        String team = patientId != null ? null : patientScope.teamFilter();
        long total = metricMapper.countPage(patientId, metricType, from, to, team);
        List<MetricItemVO> list = metricMapper.selectPage(patientId, metricType, from, to, team,
                limit, (current - 1) * limit);
        return PageResult.of(total, current, limit, list);
    }

    public MetricTrendVO trend(Long patientId, String metricType, Integer months) {
        patientScope.require(patientId);
        String type = metricType == null || metricType.isBlank() ? "血压" : metricType;
        int range = months == null || months < 1 ? 6 : Math.min(months, 36);
        LocalDate from = LocalDate.now().minusMonths(range);
        List<HealthMetric> metrics = metricMapper.selectTrend(patientId, type, from);

        MetricStats stats = MetricStats.of(metrics);
        MetricTrendVO vo = new MetricTrendVO();
        vo.setMetricType(type);
        vo.setUnit(MetricRules.unitOf(type));
        vo.setPoints(metrics.stream().map(this::toPoint).toList());
        MetricTrendStatVO stat = new MetricTrendStatVO();
        stat.setCount(stats.getCount());
        stat.setAvg(stats.getAvg());
        stat.setAvg2(stats.getAvg2());
        stat.setMax(stats.getMax());
        stat.setMin(stats.getMin());
        stat.setControlRate(stats.getControlRate());
        stat.setAvgIntervalDays(stats.getAvgIntervalDays());
        stat.setLatest(stats.getLatest());
        vo.setStat(stat);
        vo.setThreshold(toThreshold(type));

        TrendOverlaysVO overlays = new TrendOverlaysVO();
        List<TrendOverlayVO> medications = metricMapper.selectMedicationOverlays(patientId, from);
        List<TrendOverlayVO> followups = metricMapper.selectFollowupOverlays(patientId, from);
        overlays.setMedications(medications);
        overlays.setFollowups(followups);
        vo.setOverlays(overlays);
        return vo;
    }

    public MetricCompareVO compare(Long diseaseId, String quarter) {
        if (diseaseId == null) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "请选择病种后再对比");
        }
        Map<String, Object> disease = metricMapper.selectDisease(diseaseId);
        if (disease == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "病种不存在");
        }
        String diseaseName = String.valueOf(disease.get("diseaseName"));
        String metricType = diseaseName.contains("糖尿") ? "空腹血糖" : "血压";
        MetricRules.Threshold threshold = MetricRules.threshold(metricType);
        LocalDate[] range = quarterRange(quarter);
        String team = patientScope.teamFilter();

        List<Map<String, Object>> teamRows = metricMapper.selectControlByPatient(
                diseaseId, metricType, range[0], range[1],
                threshold.upper(), threshold.upper2(), team);
        List<Map<String, Object>> districtRows = metricMapper.selectControlByPatient(
                diseaseId, metricType, range[0], range[1],
                threshold.upper(), threshold.upper2(), null);

        int teamTotal = sum(teamRows, "total");
        int teamControlled = sum(teamRows, "controlled");
        int districtTotal = sum(districtRows, "total");
        int districtControlled = sum(districtRows, "controlled");

        MetricCompareVO vo = new MetricCompareVO();
        vo.setQuarter(quarterLabel(quarter));
        vo.setDiseaseName(diseaseName);
        vo.setTotal(teamTotal);
        vo.setControlled(teamControlled);
        vo.setTeamRate(rate(teamControlled, teamTotal));
        vo.setDistrictRate(rate(districtControlled, districtTotal));

        List<FocusItemVO> focus = new ArrayList<>();
        for (Map<String, Object> row : teamRows) {
            int total = number(row, "total");
            int controlled = number(row, "controlled");
            BigDecimal controlRate = rate(controlled, total);
            if (controlRate.compareTo(BigDecimal.valueOf(60)) >= 0) {
                continue;
            }
            FocusItemVO item = new FocusItemVO();
            item.setPatientId(longValue(row, "patientId"));
            item.setPatientName(String.valueOf(row.get("patientName")));
            item.setRiskLevel(String.valueOf(row.get("riskLevel")));
            item.setControlRate(controlRate);
            item.setCount(total);
            focus.add(item);
        }
        focus.sort(Comparator.comparing(FocusItemVO::getControlRate));
        vo.setFocusList(focus.stream().limit(10).toList());
        return vo;
    }

    @Transactional
    public RecordResultVO markAbnormal(Long id, AbnormalMarkRequest req) {
        HealthMetric metric = metricMapper.selectById(id);
        if (metric == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "指标记录不存在");
        }
        PatientVO patient = patientScope.require(metric.getPatientId());
        int flag = req.getAbnormalFlag() != null && req.getAbnormalFlag() == 1 ? 1 : 0;
        Long alertId = metric.getAlertId();
        RecordResultVO result = new RecordResultVO();
        result.setId(id);
        result.setAbnormalFlag(flag);
        if (flag == 1) {
            AlertRecord alert = alertService.evaluate(metric, patient);
            result.setAlertId(alert.getId());
            result.setLevel(alert.getLevel());
            result.setMessage("已标记异常，并生成预警");
        } else {
            alertService.cancelByMetric(metric.getId());
            metricMapper.updateAbnormal(id, 0, null);
            result.setMessage("已取消异常标记");
        }
        return result;
    }

    private TrendPointVO toPoint(HealthMetric metric) {
        TrendPointVO point = new TrendPointVO();
        point.setId(metric.getId());
        point.setDate(metric.getMeasureDate());
        point.setValue(metric.getMetricValue());
        point.setValue2(metric.getMetricValue2());
        point.setAbnormalFlag(metric.getAbnormalFlag());
        point.setMeasureWay(metric.getMeasureWay());
        return point;
    }

    private ThresholdVO toThreshold(String metricType) {
        MetricRules.Threshold threshold = MetricRules.threshold(metricType);
        ThresholdVO vo = new ThresholdVO();
        vo.setUpper(threshold.upper());
        vo.setUpper2(threshold.upper2());
        vo.setLower(threshold.lower());
        vo.setLower2(threshold.lower2());
        return vo;
    }

    private LocalDate[] quarterRange(String quarter) {
        int year = LocalDate.now().getYear();
        int q = (LocalDate.now().getMonthValue() - 1) / 3 + 1;
        if (quarter != null && quarter.matches("\\d{4}Q[1-4]")) {
            year = Integer.parseInt(quarter.substring(0, 4));
            q = Integer.parseInt(quarter.substring(5));
        }
        int startMonth = (q - 1) * 3 + 1;
        LocalDate start = LocalDate.of(year, startMonth, 1);
        return new LocalDate[]{start, start.plusMonths(3).minusDays(1)};
    }

    private String quarterLabel(String quarter) {
        if (quarter != null && quarter.matches("\\d{4}Q[1-4]")) {
            return quarter;
        }
        LocalDate now = LocalDate.now();
        return now.getYear() + "Q" + ((now.getMonthValue() - 1) / 3 + 1);
    }

    private int sum(List<Map<String, Object>> rows, String key) {
        return rows.stream().mapToInt(row -> number(row, key)).sum();
    }

    private int number(Map<String, Object> row, String key) {
        Object value = row.get(key);
        return value == null ? 0 : ((Number) value).intValue();
    }

    private Long longValue(Map<String, Object> row, String key) {
        Object value = row.get(key);
        return value == null ? null : ((Number) value).longValue();
    }

    private BigDecimal rate(int controlled, int total) {
        if (total == 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(controlled * 100.0 / total).setScale(1, RoundingMode.HALF_UP);
    }
}
