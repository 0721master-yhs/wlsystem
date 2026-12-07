package com.med.module.patient.service;

import com.med.common.BizException;
import com.med.common.ResultCode;
import com.med.module.patient.dto.CreateFamilyRequest;
import com.med.module.patient.dto.UpdateFamilyRequest;
import com.med.module.patient.mapper.PatientMapper;
import com.med.module.patient.vo.PatientFamilyVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 家庭成员关联（F1-04）。
 *
 * <p>家属登记后需显式授权（authorized=1）才能接收随访提醒并代为反馈测量结果；
 * 未授权的家属仅作为联系信息存在。</p>
 */
@Service
public class FamilyService {

    /** 单个患者最多登记 10 位家属 */
    private static final int MAX_FAMILIES = 10;

    private final PatientMapper patientMapper;

    public FamilyService(PatientMapper patientMapper) {
        this.patientMapper = patientMapper;
    }

    public List<PatientFamilyVO> list(Long patientId) {
        requirePatient(patientId);
        return patientMapper.selectFamilies(patientId);
    }

    @Transactional
    public List<PatientFamilyVO> add(Long patientId, CreateFamilyRequest req) {
        requirePatient(patientId);
        if (patientMapper.countFamilies(patientId) >= MAX_FAMILIES) {
            throw new BizException(ResultCode.BIZ_ERROR.code(),
                    "每位患者最多登记 " + MAX_FAMILIES + " 位家属");
        }
        int caregiver = req.getIsCaregiver() == null ? 0 : req.getIsCaregiver();
        int authorized = req.getAuthorized() == null ? 0 : req.getAuthorized();
        if (caregiver == 1 && authorized == 0) {
            throw new BizException(ResultCode.PARAM_ERROR.code(),
                    "主要照护人应同时授予接收提醒的权限");
        }
        patientMapper.insertFamily(patientId, req.getName().trim(), req.getRelation(),
                blankToNull(req.getPhone()), caregiver, authorized, blankToNull(req.getRemark()));
        return patientMapper.selectFamilies(patientId);
    }

    @Transactional
    public List<PatientFamilyVO> update(Long patientId, Long familyId, UpdateFamilyRequest req) {
        requirePatient(patientId);
        PatientFamilyVO current = find(patientId, familyId);

        String phone = req.getPhone() == null ? current.getPhone() : blankToNull(req.getPhone());
        Integer caregiver = req.getIsCaregiver() == null ? current.getIsCaregiver() : req.getIsCaregiver();
        Integer authorized = req.getAuthorized() == null ? current.getAuthorized() : req.getAuthorized();
        String remark = req.getRemark() == null ? current.getRemark() : blankToNull(req.getRemark());

        if (caregiver == 1 && authorized == 0) {
            throw new BizException(ResultCode.PARAM_ERROR.code(),
                    "主要照护人应同时授予接收提醒的权限");
        }
        patientMapper.updateFamily(patientId, familyId, phone, caregiver, authorized, remark);
        return patientMapper.selectFamilies(patientId);
    }

    @Transactional
    public List<PatientFamilyVO> remove(Long patientId, Long familyId) {
        requirePatient(patientId);
        if (patientMapper.deleteFamily(patientId, familyId) == 0) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "家属记录不存在");
        }
        return patientMapper.selectFamilies(patientId);
    }

    private PatientFamilyVO find(Long patientId, Long familyId) {
        return patientMapper.selectFamilies(patientId).stream()
                .filter(f -> f.getId().equals(familyId))
                .findFirst()
                .orElseThrow(() -> new BizException(ResultCode.NOT_FOUND.code(), "家属记录不存在"));
    }

    private void requirePatient(Long patientId) {
        if (patientMapper.selectById(patientId) == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "档案不存在或已删除");
        }
    }

    private String blankToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
