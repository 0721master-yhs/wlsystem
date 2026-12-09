package com.med.module.adherence.service;

import com.med.common.BizException;
import com.med.common.PageResult;
import com.med.common.ResultCode;
import com.med.module.adherence.dto.AdherenceRecordRequest;
import com.med.module.adherence.entity.MedicationAdherenceRecord;
import com.med.module.adherence.mapper.MedicationAdherenceMapper;
import com.med.module.adherence.vo.AdherenceAnalyzeVO;
import com.med.module.adherence.vo.AdherenceCalcVO;
import com.med.module.adherence.vo.AdherenceRecordVO;
import com.med.security.PatientScopeGuard;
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
    private final PatientScopeGuard scopeGuard;

    public MedicationAdherenceService(MedicationAdherenceMapper adherenceMapper,
                                      PatientScopeGuard scopeGuard) {
        this.adherenceMapper = adherenceMapper;
        this.scopeGuard = scopeGuard;
    }

    /** 提交随访依从性记录：计算等级、落库并回写用药登记 */
    public AdherenceRecordVO create(AdherenceRecordRequest req) {
        scopeGuard.assertAccessible(adherenceMapper.findPatientIdByMedication(req.getMedicationId()));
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
        scopeGuard.assertAccessible(adherenceMapper.findPatientIdByMedication(medicationId));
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
        if (patientId != null) {
            scopeGuard.assertAccessible(patientId);
        }
        String team = scopeGuard.teamFilter();
        List<AdherenceRecordVO> list = adherenceMapper.selectPage(
                patientId, medicationId, keyword, level, startDate, endDate, team,
                (safePage - 1) * safeSize, safeSize);
        long total = adherenceMapper.countPage(patientId, medicationId, keyword, level, startDate, endDate, team);
        return PageResult.of(total, safePage, safeSize, list);
    }

    /** 依从性分析（F5-04）：规则引擎归纳原因并给出沟通建议，智能建议仅供参考 */
    public AdherenceAnalyzeVO analyze(Long patientId) {
        scopeGuard.assertAccessible(patientId);
        AdherenceAnalyzeVO vo = adherenceMapper.findPatientBrief(patientId);
        if (vo == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "患者不存在");
        }
        long total30d = adherenceMapper.countReminderTotal30d(patientId);
        long confirmed30d = adherenceMapper.countReminderConfirmed30d(patientId);
        vo.setReminderTotal30d(total30d);
        vo.setReminderConfirmed30d(confirmed30d);
        vo.setConfirmRate30d(total30d == 0 ? null : (int) Math.round(confirmed30d * 100.0 / total30d));

        AdherenceRecordVO last = adherenceMapper.findLastRecord(patientId);
        if (last != null) {
            vo.setCurrentLevel(last.getLevelResult());
            vo.setLastRecordDate(last.getRecordDate());
            vo.setLastMissedCount(last.getMissedCount());
            vo.setLastStopFlag(last.getStopFlag());
        }
        var followup = adherenceMapper.findLastFollowup(patientId);
        if (followup != null) {
            vo.setLastFollowupDate(followup.getFollowupDate());
            vo.setLastFollowupCompliance(followup.getCompliance());
            vo.setLastFollowupMedicationDesc(followup.getMedicationDesc());
        }
        Double recent = adherenceMapper.avgSystolic30d(patientId);
        Double prev = adherenceMapper.avgSystolicPrev30d(patientId);
        if (recent != null && prev != null) {
            double delta = recent - prev;
            if (delta > 5) {
                vo.setMetricText(String.format("近 30 天血压均值较前 30 天上升 %.0f mmHg", delta));
            } else if (delta < -5) {
                vo.setMetricText(String.format("近 30 天血压均值较前 30 天下降 %.0f mmHg", -delta));
            } else {
                vo.setMetricText("近 30 天血压平稳");
            }
        } else if (recent != null) {
            vo.setMetricText(String.format("近 30 天血压均值 %.0f mmHg（无前序对比数据）", recent));
        }

        applyAnalyzeRule(vo, last);
        return vo;
    }

    /** 分析规则：原因归类 + 沟通建议（可解释口径，与等级计算规则一致） */
    private void applyAnalyzeRule(AdherenceAnalyzeVO vo, AdherenceRecordVO last) {
        Integer rate = vo.getConfirmRate30d();
        int missed = last == null || last.getMissedCount() == null ? 0 : last.getMissedCount();
        boolean stop = last != null && Boolean.TRUE.equals(last.getStopFlag());
        String level = vo.getCurrentLevel();

        if (vo.getConfirmRate30d() == null && last == null) {
            vo.setReasonCategory("数据不足");
            vo.setSuggestion("暂无提醒确认与依从性记录，请先设置用药提醒，并在随访中记录服药情况后再分析。");
            return;
        }
        if (stop) {
            vo.setReasonCategory("自行停药");
            vo.setSuggestion("随访发现自行停药，请先电话核实停药原因；涉及换药/停药请转家庭医生评估处理。");
        } else if (rate != null && rate < 50) {
            vo.setReasonCategory("提醒送达不畅");
            vo.setSuggestion("近 30 天提醒确认率不足 50%，请电话核实接收渠道是否可用，并考虑更换提醒方式或接收人。");
        } else if (missed >= 3 || (rate != null && rate < 80) || "间断".equals(level)) {
            vo.setReasonCategory("提醒时间与作息冲突");
            vo.setSuggestion("漏服与确认记录提示服药安排可能与作息冲突，建议将提醒时间调整至患者作息时间（如晚间提前），"
                    + "并由家属协助确认；7 日后复核。");
        } else {
            vo.setReasonCategory("服药方案执行良好");
            vo.setSuggestion("确认率与漏服情况良好，维持现有提醒与随访安排，按计划随访即可。");
        }
        if (vo.getMetricText() != null && vo.getMetricText().contains("上升")) {
            vo.setSuggestion(vo.getSuggestion() + "另外，" + vo.getMetricText()
                    + "，请结合随访关注血压变化。");
        }
        vo.setSuggestion(vo.getSuggestion() + "（智能生成 · 仅供参考，执行前请人工确认；涉及换药/停药请转家庭医生）");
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
