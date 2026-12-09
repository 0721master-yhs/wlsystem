package com.med.module.metric.service;

import com.med.common.BizException;
import com.med.common.ResultCode;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 指标阈值与取值规则（F2-01 / F2-03 / F2-04）。
 *
 * <p>统一维护各指标的上下限、单位、异常与达标口径，避免录入校验、
 * 趋势统计、季度对比与预警判定各用一套数字。</p>
 */
public final class MetricRules {

    private MetricRules() {
    }

    /** 阈值：主值上下限 + 备用值（血压舒张压）上下限。 */
    public record Threshold(BigDecimal upper, BigDecimal lower, BigDecimal upper2, BigDecimal lower2) {

        public boolean hasValue2() {
            return upper2 != null;
        }
    }

    private static final Threshold BP = new Threshold(
            new BigDecimal("140"), new BigDecimal("90"), new BigDecimal("90"), new BigDecimal("60"));
    private static final Threshold FPG = new Threshold(
            new BigDecimal("7.0"), new BigDecimal("3.9"), null, null);
    private static final Threshold PPG = new Threshold(
            new BigDecimal("10.0"), new BigDecimal("3.9"), null, null);
    private static final Threshold HBA1C = new Threshold(
            new BigDecimal("7.0"), new BigDecimal("4.0"), null, null);
    private static final Threshold BMI = new Threshold(
            new BigDecimal("24.0"), new BigDecimal("18.5"), null, null);
    private static final Threshold HR = new Threshold(
            new BigDecimal("100"), new BigDecimal("60"), null, null);
    private static final Threshold NONE = new Threshold(null, null, null, null);

    public static List<String> metricTypes() {
        return List.of("血压", "空腹血糖", "餐后血糖", "糖化血红蛋白", "体重", "体重指数", "心率");
    }

    public static String unitOf(String metricType) {
        return switch (metricType) {
            case "血压" -> "mmHg";
            case "空腹血糖", "餐后血糖" -> "mmol/L";
            case "糖化血红蛋白" -> "%";
            case "体重" -> "kg";
            case "体重指数" -> "kg/m²";
            case "心率" -> "次/分";
            default -> "";
        };
    }

    public static Threshold threshold(String metricType) {
        return switch (metricType) {
            case "血压" -> BP;
            case "空腹血糖" -> FPG;
            case "餐后血糖" -> PPG;
            case "糖化血红蛋白" -> HBA1C;
            case "体重指数" -> BMI;
            case "心率" -> HR;
            default -> NONE;
        };
    }

    /**
     * 校验单位与取值范围；不合法时抛出 40000 参数错误，不写入业务表。
     */
    public static void validate(String metricType, BigDecimal value, BigDecimal value2) {
        if (!metricTypes().contains(metricType)) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "不支持的指标类型：" + metricType);
        }
        if (value == null) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "指标值不能为空");
        }
        switch (metricType) {
            case "血压" -> {
                requireRange("收缩压", value, 60, 300);
                if (value2 == null) {
                    throw new BizException(ResultCode.PARAM_ERROR.code(),
                            "血压须同时录入收缩压与舒张压，格式如 145/92");
                }
                requireRange("舒张压", value2, 30, 200);
                if (value2.compareTo(value) >= 0) {
                    throw new BizException(ResultCode.PARAM_ERROR.code(), "舒张压应小于收缩压，请核对血压值");
                }
            }
            case "空腹血糖", "餐后血糖" -> requireRange(metricType, value, 1, 40);
            case "糖化血红蛋白" -> requireRange(metricType, value, 3, 20);
            case "体重" -> requireRange(metricType, value, 20, 250);
            case "体重指数" -> requireRange(metricType, value, 10, 60);
            case "心率" -> requireRange(metricType, value, 30, 220);
            default -> {
            }
        }
    }

    private static void requireRange(String label, BigDecimal value, double min, double max) {
        if (value.compareTo(BigDecimal.valueOf(min)) < 0
                || value.compareTo(BigDecimal.valueOf(max)) > 0) {
            throw new BizException(ResultCode.PARAM_ERROR.code(),
                    label + "应在 " + trim(min) + "~" + trim(max) + " 之间，请核对单位与数值");
        }
    }

    private static String trim(double value) {
        return value == Math.floor(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    /** 是否异常：超过上限或低于下限；血压需两个值同时判断。 */
    public static boolean isAbnormal(String metricType, BigDecimal value, BigDecimal value2) {
        Threshold threshold = threshold(metricType);
        if (value == null || threshold.upper() == null) {
            return false;
        }
        if (value.compareTo(threshold.upper()) > 0
                || (threshold.lower() != null && value.compareTo(threshold.lower()) < 0)) {
            return true;
        }
        if (threshold.hasValue2() && value2 != null) {
            return value2.compareTo(threshold.upper2()) > 0
                    || (threshold.lower2() != null && value2.compareTo(threshold.lower2()) < 0);
        }
        return false;
    }

    /** 是否达标：用于达标率统计。 */
    public static boolean isControlled(String metricType, BigDecimal value, BigDecimal value2) {
        Threshold threshold = threshold(metricType);
        if (value == null || threshold.upper() == null) {
            return true;
        }
        boolean ok = value.compareTo(threshold.upper()) <= 0;
        if (threshold.hasValue2() && value2 != null) {
            ok = ok && value2.compareTo(threshold.upper2()) <= 0;
        }
        return ok;
    }

    /** 超出幅度（相对上限，0.15 表示超出 15%），用于预警分级。 */
    public static BigDecimal exceedRatio(String metricType, BigDecimal value) {
        Threshold threshold = threshold(metricType);
        if (value == null || threshold.upper() == null
                || threshold.upper().compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return value.subtract(threshold.upper())
                .divide(threshold.upper(), 4, RoundingMode.HALF_UP)
                .max(BigDecimal.ZERO);
    }

    /** 控制目标文案，用于趋势解读。 */
    public static String controlTarget(String metricType) {
        return switch (metricType) {
            case "血压" -> "血压控制目标 <140/90 mmHg";
            case "空腹血糖" -> "空腹血糖控制目标 4.4~7.0 mmol/L";
            case "餐后血糖" -> "餐后血糖控制目标 <10.0 mmol/L";
            case "糖化血红蛋白" -> "糖化血红蛋白控制目标 <7.0%";
            case "体重指数" -> "体重指数控制目标 18.5~24.0";
            case "心率" -> "静息心率 60~100 次/分";
            default -> "";
        };
    }
}
