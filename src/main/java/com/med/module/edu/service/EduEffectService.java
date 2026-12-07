package com.med.module.edu.service;

import com.med.common.BizException;
import com.med.common.ResultCode;
import com.med.module.edu.mapper.EduMaterialMapper;
import com.med.module.edu.mapper.EduPushMapper;
import com.med.module.edu.vo.EduEffectVO;
import com.med.module.edu.vo.MaterialVO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

/**
 * 宣教效果评估服务（F7-05）。
 *
 * 口径（TC-F7-05）：
 *   以该资料「最早一次推送时间」所在月为锚点 M：
 *     推送前区间 = [M-3, M-1]，推送后区间 = [M, M+2]，前后各 3 个自然月；
 *   达标率 = 区间内适用病种在管患者的指标达标率；
 *   输出前后达标率与差值（百分点），区间由前端写入图注。
 *
 * 数据源：唐鑫的指标接口（F2）未就绪，达标率当前取 EduEffectMockData 静态演示值（source=MOCK）；
 * 区间计算与差值逻辑为真实实现，接口就绪后仅替换达标率取数（见 EduEffectMockData 类注释）。
 */
@Service
public class EduEffectService {

    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final EduPushMapper pushMapper;
    private final EduMaterialMapper materialMapper;

    public EduEffectService(EduPushMapper pushMapper, EduMaterialMapper materialMapper) {
        this.pushMapper = pushMapper;
        this.materialMapper = materialMapper;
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
        vo.setBefore(buildPeriod(m.minusMonths(3), m.minusMonths(1)));
        vo.setAfter(buildPeriod(m, m.plusMonths(2)));

        // 达标率：指标接口未就绪，取静态 mock（按 materialId 稳定）
        EduEffectMockData.MockRates rates = EduEffectMockData.rates(materialId);
        vo.getBefore().setRate(EduEffectMockData.MockRates.rate(rates.beforeRate()));
        vo.getBefore().setSample(rates.sample());
        vo.getAfter().setRate(EduEffectMockData.MockRates.rate(rates.afterRate()));
        vo.getAfter().setSample(rates.sample());

        // 差值 = 推送后 - 推送前（百分点，一位小数）
        vo.setDiff(vo.getAfter().getRate().subtract(vo.getBefore().getRate()));
        vo.setSource(EduEffectMockData.SOURCE_MOCK);
        return vo;
    }

    private EduEffectVO.Period buildPeriod(YearMonth start, YearMonth end) {
        EduEffectVO.Period period = new EduEffectVO.Period();
        period.setStart(start.format(MONTH_FMT));
        period.setEnd(end.format(MONTH_FMT));
        return period;
    }
}
