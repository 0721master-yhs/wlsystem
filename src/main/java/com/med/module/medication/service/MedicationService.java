package com.med.module.medication.service;

import com.med.common.BizException;
import com.med.common.PageResult;
import com.med.common.ResultCode;
import com.med.module.medication.dto.MedicationCreateRequest;
import com.med.module.medication.dto.MedicationUpdateRequest;
import com.med.module.medication.entity.Medication;
import com.med.module.medication.mapper.MedicationMapper;
import com.med.module.medication.vo.MedicationVO;
import com.med.module.medication.vo.PatientOptionVO;
import com.med.security.PatientScopeGuard;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * 用药登记业务（F5-01）：登记、查询、登记信息维护。
 * 依从性计算（F5-04）、提醒设置（F5-02）等后续功能另行扩展。
 */
@Service
public class MedicationService {

    private static final Set<String> ADHERENCE_LEVELS = Set.of("规律", "间断", "不服药");

    private final MedicationMapper medicationMapper;
    private final PatientScopeGuard scopeGuard;

    public MedicationService(MedicationMapper medicationMapper, PatientScopeGuard scopeGuard) {
        this.medicationMapper = medicationMapper;
        this.scopeGuard = scopeGuard;
    }

    public MedicationVO create(MedicationCreateRequest req) {
        scopeGuard.assertAccessible(req.getPatientId());
        if (medicationMapper.countActivePatient(req.getPatientId()) == 0) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "患者不存在或不在管，无法登记用药");
        }
        validateDates(req.getStartDate(), req.getEndDate());
        if (StringUtils.hasText(req.getAdherenceLevel())
                && !ADHERENCE_LEVELS.contains(req.getAdherenceLevel())) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "依从性仅支持：规律/间断/不服药");
        }

        Medication med = new Medication();
        med.setPatientId(req.getPatientId());
        med.setDrugName(req.getDrugName());
        med.setDosage(req.getDosage());
        med.setFreq(req.getFreq());
        med.setStartDate(req.getStartDate());
        med.setEndDate(req.getEndDate());
        med.setAdherenceLevel(req.getAdherenceLevel());
        medicationMapper.insert(med);
        return medicationMapper.findById(med.getId());
    }

    public MedicationVO update(Long id, MedicationUpdateRequest req) {
        MedicationVO existing = medicationMapper.findById(id);
        if (existing == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "用药记录不存在");
        }
        scopeGuard.assertAccessible(existing.getPatientId());
        validateDates(existing.getStartDate(), req.getEndDate());
        if (StringUtils.hasText(req.getAdherenceLevel())
                && !ADHERENCE_LEVELS.contains(req.getAdherenceLevel())) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "依从性仅支持：规律/间断/不服药");
        }
        medicationMapper.update(id, req);
        return medicationMapper.findById(id);
    }

    public PageResult<MedicationVO> page(Long patientId, String keyword, String adherence,
                                         int page, int size) {
        if (StringUtils.hasText(adherence) && !ADHERENCE_LEVELS.contains(adherence)) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "依从性筛选值不合法");
        }
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 1);
        String team = scopeGuard.teamFilter();
        if (patientId != null) {
            scopeGuard.assertAccessible(patientId);
        }
        List<MedicationVO> list = medicationMapper.selectPage(
                patientId, keyword, adherence, team, (safePage - 1) * safeSize, safeSize);
        long total = medicationMapper.countPage(patientId, keyword, adherence, team);
        return PageResult.of(total, safePage, safeSize, list);
    }

    public List<PatientOptionVO> patientOptions(String keyword) {
        return medicationMapper.selectPatientOptions(keyword, scopeGuard.teamFilter());
    }

    private void validateDates(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "结束日期不能早于开始日期");
        }
    }
}
