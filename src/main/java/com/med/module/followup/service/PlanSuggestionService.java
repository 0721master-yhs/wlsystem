package com.med.module.followup.service;

import com.med.common.BizException;
import com.med.common.ResultCode;
import com.med.module.followup.mapper.FollowupMapper;
import com.med.module.followup.mapper.FollowupSuggestionMapper;
import com.med.module.followup.vo.PlanSuggestionVO;
import com.med.module.followup.vo.SpecVO;
import com.med.module.patient.mapper.PatientMapper;
import com.med.module.patient.vo.PatientVO;
import com.med.security.PatientScopeGuard;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 随访计划建议（F3-03）——规则版建议引擎。
 *
 * <p>口径（需回写《详细设计说明书》）：</p>
 * <ol>
 *   <li>基线：取「病种 + 分层」的规范间隔与方式；缺规范时默认 90 天 / 电话随访</li>
 *   <li>风险分层：极高危 ≤30 天、高危 ≤45 天</li>
 *   <li>近 30 天未闭环预警：存在则 ≤30 天、方式改门诊随访（较重及以上）</li>
 *   <li>近 30 天异常指标 ≥2 次：≤45 天</li>
 *   <li>依从性：最近记录「不服药」≤30 天、「间断」≤45 天</li>
 *   <li>上次随访依从性：非「规律」→ ≤45 天</li>
 *   <li>失访史：曾被标记失访 → ≤30 天，方式电话随访（先联系上）</li>
 *   <li>建议日期 = 基准日 + 建议间隔；基准日取最近随访日期与今天的较晚者</li>
 * </ol>
 *
 * <p>建议仅作参考，医生可采纳（走 F3-04 调整并留痕）或自行调整。</p>
 */
@Service
public class PlanSuggestionService {

    private static final int DEFAULT_FREQ = 90;
    private static final String DEFAULT_WAY = "电话随访";
    private static final int WINDOW_DAYS = 30;

    private final FollowupSuggestionMapper suggestionMapper;
    private final FollowupMapper followupMapper;
    private final PatientMapper patientMapper;
    private final PatientScopeGuard scopeGuard;

    public PlanSuggestionService(FollowupSuggestionMapper suggestionMapper,
                                 FollowupMapper followupMapper,
                                 PatientMapper patientMapper,
                                 PatientScopeGuard scopeGuard) {
        this.suggestionMapper = suggestionMapper;
        this.followupMapper = followupMapper;
        this.patientMapper = patientMapper;
        this.scopeGuard = scopeGuard;
    }

    /** 生成建议（不写库） */
    public PlanSuggestionVO suggest(Long patientId, Long diseaseId) {
        scopeGuard.assertAccessible(patientId);
        PatientVO patient = patientMapper.selectById(patientId);
        if (patient == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "患者不存在或已删除");
        }

        Long targetDisease = diseaseId != null ? diseaseId : pickDisease(patientId);
        if (targetDisease == null) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "该患者尚未登记慢病病种，无法生成随访建议");
        }

        String risk = patient.getRiskLevel() == null ? "低危" : patient.getRiskLevel();
        SpecVO spec = followupMapper.selectEnabledSpec(targetDisease, risk);
        int baseFreq = spec == null || spec.getFreqDays() == null ? DEFAULT_FREQ : spec.getFreqDays();
        String way = spec == null || spec.getWay() == null ? DEFAULT_WAY : spec.getWay();

        List<PlanSuggestionVO.Factor> factors = new ArrayList<>();
        factors.add(new PlanSuggestionVO.Factor("规范基线", "基线",
                spec == null
                        ? "该病种 + 分层暂无启用规范，按默认 " + DEFAULT_FREQ + " 天 / " + DEFAULT_WAY
                        : "按《随访规范》" + spec.getDiseaseName() + " · " + risk + "：每 " + baseFreq + " 天 / " + way,
                baseFreq));

        int freq = baseFreq;

        // 1) 风险分层
        int riskCap = switch (risk) {
            case "极高危" -> 30;
            case "高危" -> 45;
            default -> Integer.MAX_VALUE;
        };
        if (riskCap < freq) {
            freq = riskCap;
            factors.add(new PlanSuggestionVO.Factor("风险分层", "收紧",
                    "患者分层为「" + risk + "」，间隔上限收紧到 " + riskCap + " 天", freq));
        } else {
            factors.add(new PlanSuggestionVO.Factor("风险分层", "不变",
                    "分层为「" + risk + "」，不影响当前间隔", freq));
        }

        // 2) 预警
        int openAlerts = suggestionMapper.countOpenAlert(patientId, WINDOW_DAYS);
        Integer maxLevel = suggestionMapper.maxAlertLevel(patientId, WINDOW_DAYS);
        if (openAlerts > 0) {
            int cap = (maxLevel != null && maxLevel >= 2) ? 30 : 45;
            if (cap < freq) {
                freq = cap;
            }
            if (maxLevel != null && maxLevel >= 2) {
                way = "门诊随访";
            }
            factors.add(new PlanSuggestionVO.Factor("预警情况", "收紧",
                    "近 " + WINDOW_DAYS + " 天有 " + openAlerts + " 条未闭环预警"
                            + levelText(maxLevel) + "，间隔收紧到 " + freq + " 天"
                            + (("门诊随访".equals(way)) ? "，方式建议门诊随访" : ""),
                    freq));
        } else {
            factors.add(new PlanSuggestionVO.Factor("预警情况", "不变", "近 30 天无未闭环预警", freq));
        }

        // 3) 异常指标
        int abnormal = suggestionMapper.countAbnormalMetric(patientId, WINDOW_DAYS);
        if (abnormal >= 2 && freq > 45) {
            freq = 45;
            factors.add(new PlanSuggestionVO.Factor("指标异常", "收紧",
                    "近 " + WINDOW_DAYS + " 天异常指标 " + abnormal + " 次，间隔收紧到 45 天", freq));
        } else {
            factors.add(new PlanSuggestionVO.Factor("指标异常", "不变",
                    abnormal == 0 ? "近 30 天无异常指标" : "近 30 天异常 " + abnormal + " 次，未达收紧阈值（≥2 次）", freq));
        }

        // 4) 依从性
        String adherence = suggestionMapper.latestAdherenceLevel(patientId);
        if ("不服药".equals(adherence) && freq > 30) {
            freq = 30;
            factors.add(new PlanSuggestionVO.Factor("服药依从性", "收紧", "最近依从性为「不服药」，间隔收紧到 30 天", freq));
        } else if ("间断".equals(adherence) && freq > 45) {
            freq = 45;
            factors.add(new PlanSuggestionVO.Factor("服药依从性", "收紧", "最近依从性为「间断」，间隔收紧到 45 天", freq));
        } else {
            factors.add(new PlanSuggestionVO.Factor("服药依从性", "不变",
                    adherence == null ? "暂无依从性记录" : "最近依从性为「" + adherence + "」，不影响当前间隔", freq));
        }

        // 5) 上次随访
        Map<String, Object> last = suggestionMapper.lastFollowup(patientId);
        LocalDate baseDate = LocalDate.now();
        if (last != null) {
            Object d = last.get("followupDate");
            LocalDate fd = null;
            if (d instanceof java.sql.Date sqlDate) {
                fd = sqlDate.toLocalDate();
            } else if (d instanceof LocalDate ld) {
                fd = ld;
            }
            if (fd != null && fd.isAfter(baseDate)) {
                baseDate = fd;
            }
            Object comp = last.get("compliance");
            String compliance = comp == null ? null : String.valueOf(comp);
            if (compliance != null && !"规律".equals(compliance) && freq > 45) {
                freq = 45;
                factors.add(new PlanSuggestionVO.Factor("上次随访", "收紧",
                        "上次随访依从性为「" + compliance + "」，间隔收紧到 45 天", freq));
            } else {
                factors.add(new PlanSuggestionVO.Factor("上次随访", "不变",
                        "上次随访（" + baseDate + "）依从性为「" + (compliance == null ? "—" : compliance) + "」", freq));
            }
        } else {
            factors.add(new PlanSuggestionVO.Factor("上次随访", "不变", "暂无随访记录，按今日起算", freq));
        }

        // 6) 失访史
        if (suggestionMapper.countLostHistory(patientId) > 0) {
            if (freq > 30) {
                freq = 30;
            }
            way = "电话随访";
            factors.add(new PlanSuggestionVO.Factor("失访史", "收紧",
                    "该患者曾被标记失访，间隔收紧到 30 天并优先电话联系", freq));
        }

        // 7) 汇总优先级
        String priority;
        if (freq <= 30) {
            priority = "高";
        } else if (freq <= 45) {
            priority = "中";
        } else {
            priority = "低";
        }

        PlanSuggestionVO vo = new PlanSuggestionVO();
        vo.setPatientId(patientId);
        vo.setPatientName(patient.getName());
        vo.setPatientNo(patient.getPatientNo());
        vo.setRiskLevel(risk);
        vo.setDiseaseId(targetDisease);
        vo.setDiseaseName(spec == null ? null : spec.getDiseaseName());
        vo.setBaseFreqDays(baseFreq);
        vo.setSuggestedFreqDays(freq);
        vo.setSuggestedWay(way);
        vo.setSuggestedDate(baseDate.plusDays(freq));
        vo.setPriority(priority);
        vo.setFactors(factors);
        vo.setSummary("建议 " + vo.getSuggestedDate() + " 前以「" + way + "」随访一次（间隔 " + freq + " 天，优先级 " + priority + "）");
        return vo;
    }

    /** 未指定病种时，取该患者第一条已登记病种 */
    private Long pickDisease(Long patientId) {
        return suggestionMapper.firstDiseaseId(patientId);
    }

    private String levelText(Integer maxLevel) {
        if (maxLevel == null) {
            return "";
        }
        return switch (maxLevel) {
            case 3 -> "（含紧急）";
            case 2 -> "（含较重）";
            default -> "（一般）";
        };
    }
}
