package com.med.module.followup.service;

import com.med.common.BizException;
import com.med.common.PageResult;
import com.med.common.ResultCode;
import com.med.module.followup.dto.UpdateSpecRequest;
import com.med.module.followup.mapper.FollowupMapper;
import com.med.module.followup.vo.GenerateResultVO;
import com.med.module.followup.vo.PlanVO;
import com.med.module.followup.vo.SpecVO;
import com.med.security.LoginUser;
import com.med.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Year;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 随访规范配置（F3-01）与计划自动生成（F3-02）。
 */
@Service
public class FollowupService {

    private static final String LEVEL_ADMIN = "ADMIN";
    private static final int DEFAULT_YEAR_DAYS = 365;

    private final FollowupMapper followupMapper;

    public FollowupService(FollowupMapper followupMapper) {
        this.followupMapper = followupMapper;
    }

    // ---------------- F3-01 ----------------

    public List<SpecVO> specs(Long diseaseId, String riskLevel) {
        List<SpecVO> list = followupMapper.selectSpecs(diseaseId, riskLevel);
        list.forEach(s -> s.setFreqText(freqText(s.getFreqDays())));
        return list;
    }

    @Transactional
    public SpecVO updateSpec(Long id, UpdateSpecRequest req) {
        SpecVO current = followupMapper.selectSpecById(id);
        if (current == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "随访规范不存在");
        }
        Integer freqDays = req.getFreqDays() == null ? current.getFreqDays() : req.getFreqDays();
        String way = req.getWay() == null ? current.getWay() : req.getWay();
        String items = req.getItems() == null ? current.getItems() : trimToNull(req.getItems());
        Integer enabled = req.getEnabled() == null ? current.getEnabled() : req.getEnabled();

        followupMapper.updateSpec(id, freqDays, way, items, enabled);
        SpecVO updated = followupMapper.selectSpecById(id);
        updated.setFreqText(freqText(updated.getFreqDays()));
        return updated;
    }

    private String freqText(Integer days) {
        if (days == null) {
            return "—";
        }
        if (days % 30 == 0) {
            return "每 " + (days / 30) + " 月 1 次";
        }
        if (days % 7 == 0) {
            return "每 " + (days / 7) + " 周 1 次";
        }
        return "每 " + days + " 天 1 次";
    }

    // ---------------- F3-02 ----------------

    public PageResult<PlanVO> plans(String keyword, String planYear, String status,
                                    Integer page, Integer size) {
        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? 10 : Math.min(size, 100);
        LoginUser user = UserContext.require();
        String team = LEVEL_ADMIN.equalsIgnoreCase(user.role()) ? null : user.team();

        long total = followupMapper.countPlans(keyword, planYear, status, team);
        List<PlanVO> list = total == 0
                ? List.of()
                : followupMapper.selectPlans(keyword, planYear, status, team, (p - 1) * s, s);
        LocalDate today = LocalDate.now();
        list.forEach(v -> v.setOverdue(v.getNextDate() != null
                && v.getNextDate().isBefore(today)
                && "执行中".equals(v.getStatus())));
        return PageResult.of(total, p, s, list);
    }

    /**
     * 按患者分层 + 病种规范生成年度计划。
     *
     * <p>规则：</p>
     * <ul>
     *   <li>只处理「在管」且有病种登记的患者；非管理员只处理本团队</li>
     *   <li>取该病种 + 该分层下启用的规范，缺失则跳过并计数</li>
     *   <li>下次随访 = 最近一次随访日期 + 间隔；无随访记录则今天 + 间隔</li>
     *   <li>同一患者 + 病种 + 年度 唯一，重复生成只更新日期（幂等）</li>
     * </ul>
     */
    @Transactional
    public GenerateResultVO generate(Integer year, Long patientId) {
        LoginUser user = UserContext.require();
        String team = LEVEL_ADMIN.equalsIgnoreCase(user.role()) ? null : user.team();

        String planYear = String.valueOf(year == null ? Year.now().getValue() : year);
        LocalDate today = LocalDate.now();

        List<FollowupMapper.PatientDiseaseRow> rows = followupMapper.selectPatientDiseases(team, patientId);
        GenerateResultVO result = new GenerateResultVO();
        result.setPlanYear(planYear);
        result.setScanned(rows.size());

        for (FollowupMapper.PatientDiseaseRow row : rows) {
            SpecVO spec = followupMapper.selectEnabledSpec(row.getDiseaseId(), row.getRiskLevel());
            if (spec == null) {
                result.setSkipped(result.getSkipped() + 1);
                continue;
            }
            LocalDate last = followupMapper.selectLastFollowupDate(row.getPatientId());
            LocalDate base = last == null ? today : last;
            LocalDate next = base.plusDays(spec.getFreqDays());
            // 计划年度不应早于当年年初：若推算日期跨年过远，按当年起点重算
            if (next.isBefore(today.minusDays(DEFAULT_YEAR_DAYS))) {
                next = today.plusDays(spec.getFreqDays());
            }

            boolean exists = followupMapper.countPlan(row.getPatientId(), row.getDiseaseId(), planYear) > 0;
            followupMapper.upsertPlan(row.getPatientId(), row.getDiseaseId(), planYear,
                    spec.getFreqDays(), spec.getWay(), next, row.getDoctorId());
            if (exists) {
                result.setUpdated(result.getUpdated() + 1);
            } else {
                result.setCreated(result.getCreated() + 1);
            }
        }

        result.setMessage(String.format("扫描 %d 组患者-病种，新建 %d 条、更新 %d 条、跳过 %d 条",
                result.getScanned(), result.getCreated(), result.getUpdated(), result.getSkipped()));
        return result;
    }

    private String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    /** 距今天数，供前端提示用 */
    static long daysUntil(LocalDate date) {
        return date == null ? 0 : ChronoUnit.DAYS.between(LocalDate.now(), date);
    }
}
