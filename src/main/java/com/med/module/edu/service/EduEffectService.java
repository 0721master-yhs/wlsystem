package com.med.module.edu.service;

import com.med.common.BizException;
import com.med.common.ResultCode;
import com.med.module.edu.mapper.EduEffectMapper;
import com.med.module.edu.mapper.EduMaterialMapper;
import com.med.module.edu.mapper.EduPushMapper;
import com.med.module.edu.vo.EduEffectVO;
import com.med.module.edu.vo.MaterialVO;
import com.med.module.metric.entity.HealthMetric;
import com.med.module.metric.service.MetricStats;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

/**
 * 宣教效果评估服务（F7-05）。
 *
 * 口径（TC-F7-05）：
 *   以该资料「最早一次推送时间」所在月为锚点 M：
 *     推送前区间 = [M-3, M-1]，推送后区间 = [M, M+2]，前后各 3 个自然月；
 *   达标率 = 区间内，资料适用病种的在管患者的指标测量记录中，
 *   达标记录的占比（按 F2 统一口径 MetricRules.isControlled 判定，血压双值同判），
 *   由 MetricStats.of() 计算（MetricStats 为 F2 趋势页 / 季度对比 / AI 解读共用的同一套口径）；
 *   样本数 = 区间内测量记录条数；区间内无测量记录时达标率为 null（前端显示 —）；
 *   输出前后达标率与差值（百分点），区间由前端写入图注。
 *
 * 数据源：health_metric 真实指标数据（唐鑫 F2 MetricController 已上线），source = REAL。
 */
@Service
public class EduEffectService {

    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    /** VO.source 取值：真实指标数据 */
    public static final String SOURCE_REAL = "REAL";

    private final EduPushMapper pushMapper;
    private final EduMaterialMapper materialMapper;
    private final EduEffectMapper effectMapper;

    public EduEffectService(EduPushMapper pushMapper, EduMaterialMapper materialMapper,
                            EduEffectMapper effectMapper) {
        this.pushMapper = pushMapper;
        this.materialMapper = materialMapper;
        this.effectMapper = effectMapper;
    }

    /** 评估单篇资料的宣教效果 */
    public EduEffectVO evaluate(Long materialId) {
        MaterialVO material = materialMapper.selectById(materialId);
        if (material == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "资料不存在或已删除");
        }

        LocalDateTime anchor = pushMapper.selectFirstPushedAt(materialId);
        if (anchor == null) {
            throw new BizException("该资料暂无推送记录，推送后才能评估效果");
        }

        EduEffectVO vo = new EduEffectVO();
        vo.setMaterialId(material.getId());
        vo.setTitle(material.getTitle());
        vo.setDiseaseName(material.getDiseaseName());
        vo.setPushedAt(anchor.format(DAY_FMT));

        // 区间：锚点月 M，前 [M-3, M-1]，后 [M, M+2]
        YearMonth m = YearMonth.from(anchor);
        vo.setBefore(buildPeriod(material.getDiseaseId(), m.minusMonths(3), m.minusMonths(1)));
        vo.setAfter(buildPeriod(material.getDiseaseId(), m, m.plusMonths(2)));

        // 差值 = 推送后 - 推送前（百分点，一位小数）；任一区间无测量记录时差值为 null
        if (vo.getBefore().getRate() != null && vo.getAfter().getRate() != null) {
            vo.setDiff(vo.getAfter().getRate().subtract(vo.getBefore().getRate()));
        }
        vo.setSource(SOURCE_REAL);
        return vo;
    }

    /** 按病种 + 测量区间取真实指标记录，复用 F2 的 MetricStats 计算达标率 */
    private EduEffectVO.Period buildPeriod(Long diseaseId, YearMonth start, YearMonth end) {
        EduEffectVO.Period period = new EduEffectVO.Period();
        period.setStart(start.format(MONTH_FMT));
        period.setEnd(end.format(MONTH_FMT));

        LocalDate from = start.atDay(1);
        LocalDate to = end.atEndOfMonth();
        MetricStats stats = MetricStats.of(effectMapper.selectDiseaseMetrics(diseaseId, from, to));
        if (stats.getCount() > 0) {
            period.setRate(stats.getControlRate());
            period.setSample(stats.getCount());
        }
        return period;
    }
}
