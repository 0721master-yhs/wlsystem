package com.med.module.adherence.service;

import com.med.common.BizException;
import com.med.common.PageResult;
import com.med.common.ResultCode;
import com.med.module.adherence.dto.AdherenceRecordRequest;
import com.med.module.adherence.entity.MedicationAdherenceRecord;
import com.med.module.adherence.mapper.MedicationAdherenceMapper;
import com.med.module.adherence.vo.AdherenceCalcVO;
import com.med.module.adherence.vo.AdherenceRecordVO;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * 服药依从性业务（F5-03）：随访时录入近一个月漏服、自行停药等情况，
 * 按「提醒确认率 + 漏服次数」规则计算依从性等级（规律/间断/不服药）并回写用药登记。
 *
 * 计算规则（文档未定死阈值，实现即口径，需回写《详细设计说明书》5.5 节）：
 *   1. 自行停药 → 不服药（最高优先级）；
 *   2. 近 30 天漏服 ≥ 3 次 → 间断（TC-F5-03 口径）；
 *   3. 有提醒确认数据时按近 30 天确认率：≥80% 且漏服 0 次 → 规律，50%~79% → 间断，<50% → 不服药；
 *   4. 无提醒确认数据时仅按漏服：0 次 → 规律，1~2 次 → 间断。
 */
@Service
public class MedicationAdherenceService {

    private static final Set<String> LEVELS = Set.of("规律", "间断", "不服药");

    private final MedicationAdherenceMapper adherenceMapper;

    public MedicationAdherenceService(MedicationAdherenceMapper adherenceMapper) {
        this.adherenceMapper = adherenceMapper;
    }

    /** 提交随访依从性记录：计算等级、落库并回写用药登记 */
    public AdherenceRecordVO create(AdherenceRecordRequest req) {
        if (adherenceMapper.countMedicationOfActivePatient(req.getMedicationId()) == 0) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "用药方案不存在或患者已不在管，无法记录依从性");
        }
        AdherenceCalcVO calc = calcPreview(req.getMedicationId(),
                req.getMissedCount(), req.getStopFlag());

        MedicationAdherenceRecord record = new MedicationAdherenceRecord();
        record.setMedicationId(req.getMedicationId());
        record.setRecordDate(req.getRecordDate() == null ? LocalDate.now() : req.getRecordDate());
        record.setMissedCount(req.getMissedCount());
        record.setStopFlag(req.getStopFlag());
        record.setMissedDetail(req.getMissedDetail());
        record.setLevelResult(calc.getSuggestedLevel());
        record.setRuleBasis(calc.getRuleBasis());
        adherenceMapper.insert(record);
        adherenceMapper.updateMedicationLevel(req.getMedicationId(), calc.getSuggestedLevel());
        return adherenceMapper.findById(record.getId());
    }

    /** 计算预览：取近 30 天提醒确认数据，与随访输入一起按规则算出等级与依据 */
    public AdherenceCalcVO calcPreview(Long medicationId, Integer missedCount, Boolean stopFlag) {
        AdherenceCalcVO vo = adherenceMapper.findMedicationInfo(medicationId);
        if (vo == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "用药方案不存在");
        }
        long total30d = adherenceMapper.countReminderTotal30d(vo.getPatientId());
        long confirmed30d = adherenceMapper.countReminderConfirmed30d(vo.getPatientId());
        vo.setReminderTotal30d(total30d);
        vo.setReminderConfirmed30d(confirmed30d);
        vo.setConfirmRate30d(total30d == 0 ? null : (int) Math.round(confirmed30d * 100.0 / total30d));
        vo.setMissedCount(missedCount);
        vo.setStopFlag(stopFlag);
        applyRule(vo, missedCount == null ? 0 : missedCount, Boolean.TRUE.equals(stopFlag));
        return vo;
    }

    public PageResult<AdherenceRecordVO> page(Long patientId, Long medicationId, String keyword, String level,
                                              LocalDate startDate, LocalDate endDate, int page, int size) {
        if (StringUtils.hasText(level) && !LEVELS.contains(level)) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "依从性等级筛选值不合法");
        }
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "结束日期不能早于开始日期");
        }
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 1);
        List<AdherenceRecordVO> list = adherenceMapper.selectPage(
                patientId, medicationId, keyword, level, startDate, endDate,
                (safePage - 1) * safeSize, safeSize);
        long total = adherenceMapper.countPage(patientId, medicationId, keyword, level, startDate, endDate);
        return PageResult.of(total, safePage, safeSize, list);
    }

    private void applyRule(AdherenceCalcVO vo, int missedCount, boolean stopFlag) {
        Integer rate = vo.getConfirmRate30d();
        String rateText = rate == null ? "暂无提醒确认数据" : "近 30 天提醒确认率 " + rate + "%";
        if (stopFlag) {
            vo.setSuggestedLevel("不服药");
            vo.setRuleBasis("随访发现自行停药");
            return;
        }
        if (missedCount >= 3) {
            vo.setSuggestedLevel("间断");
            vo.setRuleBasis("近 30 天漏服 " + missedCount + " 次（≥3 次）");
            return;
        }
        if (rate != null) {
            if (rate >= 80 && missedCount == 0) {
                vo.setSuggestedLevel("规律");
                vo.setRuleBasis(rateText + "（≥80%）且无漏服");
            } else if (rate >= 50) {
                vo.setSuggestedLevel("间断");
                vo.setRuleBasis(rateText + "（50%~79%）");
            } else {
                vo.setSuggestedLevel("不服药");
                vo.setRuleBasis(rateText + "（<50%）");
            }
            return;
        }
        if (missedCount == 0) {
            vo.setSuggestedLevel("规律");
            vo.setRuleBasis(rateText + "，近 30 天无漏服记录");
        } else {
            vo.setSuggestedLevel("间断");
            vo.setRuleBasis(rateText + "，近 30 天漏服 " + missedCount + " 次");
        }
    }
}
