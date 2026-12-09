package com.med.module.metric;

import com.med.common.BizException;
import com.med.module.metric.service.MetricRules;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * F2 指标阈值口径单元测试：录入校验、异常判定、达标与超出幅度。
 */
class MetricRulesTest {

    private static BigDecimal v(String value) {
        return new BigDecimal(value);
    }

    @Test
    void bloodPressureAbnormalWhenEitherValueExceeds() {
        assertTrue(MetricRules.isAbnormal("血压", v("150"), v("85")));
        assertTrue(MetricRules.isAbnormal("血压", v("135"), v("95")));
        assertFalse(MetricRules.isAbnormal("血压", v("130"), v("85")));
    }

    @Test
    void glucoseUsesSevenAsUpperLimit() {
        assertTrue(MetricRules.isAbnormal("空腹血糖", v("7.8"), null));
        assertFalse(MetricRules.isAbnormal("空腹血糖", v("6.1"), null));
        assertTrue(MetricRules.isControlled("空腹血糖", v("6.1"), null));
        assertFalse(MetricRules.isControlled("空腹血糖", v("7.8"), null));
    }

    @Test
    void validationRejectsInvalidBloodPressure() {
        assertThrows(BizException.class, () -> MetricRules.validate("血压", v("120"), v("130")));
        assertThrows(BizException.class, () -> MetricRules.validate("血压", v("150"), null));
        assertThrows(BizException.class, () -> MetricRules.validate("空腹血糖", v("50"), null));
        assertThrows(BizException.class, () -> MetricRules.validate("血脂", v("5"), null));
    }

    @Test
    void exceedRatioIsRelativeToUpperLimit() {
        assertEquals(0, MetricRules.exceedRatio("血压", v("140")).compareTo(BigDecimal.ZERO));
        assertEquals(0, MetricRules.exceedRatio("血压", v("168")).compareTo(v("0.2")));
    }
}
