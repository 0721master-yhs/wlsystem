package com.med.module.patient.service;

import com.med.common.BizException;
import com.med.common.PageResult;
import com.med.common.ResultCode;
import com.med.common.SqlLike;
import com.med.module.patient.dto.AddPatientDiseaseRequest;
import com.med.module.patient.dto.CreatePatientRequest;
import com.med.module.patient.dto.PatientQuery;
import com.med.module.patient.dto.UpdatePatientRequest;
import com.med.module.patient.entity.Patient;
import com.med.module.patient.mapper.PatientMapper;
import com.med.module.patient.vo.DoctorBriefVO;
import com.med.module.patient.vo.PatientDiseaseVO;
import com.med.module.patient.vo.PatientVO;
import com.med.security.DataScope;
import com.med.security.DataScopes;
import com.med.security.LoginUser;
import com.med.security.UserContext;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 患者档案服务。
 */
@Service
public class PatientService {

    private static final String DEFAULT_RISK_LEVEL = "低危";
    private static final String DEFAULT_STATUS = "在管";

    private final PatientMapper patientMapper;
    private final AccessService accessService;

    public PatientService(PatientMapper patientMapper, AccessService accessService) {
        this.patientMapper = patientMapper;
        this.accessService = accessService;
    }

    /**
     * 分页查询档案列表。总数与列表使用同一套筛选条件，保证分页数字准确。
     *
     * <p>数据范围（F1-06）在这里统一落地，避免各 Controller 各写一套：
     * 管理员/公卫可见全部，医生与护士强制限定本团队，未知角色或无团队时返回空结果（不退化为全量）。
     */
    public PageResult<PatientVO> page(PatientQuery query) {
        int page = query.pageSafe();
        int size = query.sizeSafe();

        if (!applyScope(query)) {
            return PageResult.of(0, page, size, List.of());
        }

        long total = patientMapper.countPage(query);
        List<PatientVO> list = total == 0
                ? List.of()
                : patientMapper.selectPage(query, query.offset(), size);

        LocalDate today = LocalDate.now();
        list.forEach(vo -> {
            if (vo.getBirthday() != null) {
                vo.setAge(Period.between(vo.getBirthday(), today).getYears());
            }
        });
        return PageResult.of(total, page, size, list);
    }

    /**
     * 把当前登录人的数据范围落到查询条件上（列表与导出共用一套口径）。
     *
     * @return false 表示当前人一条都看不到——没有团队的医生/护士、或角色没映射，
     *         此时调用方必须返回空结果，绝不能因为"没有过滤条件"而放开成全量
     */
    public boolean applyScope(PatientQuery query) {
        if (query.getKeyword() != null) {
            // 列表与导出共用：用户输入的 % _ 当普通字符匹配（SQL 里是 ESCAPE '!'）
            query.setKeyword(SqlLike.escape(query.getKeyword().trim()));
        }
        LoginUser user = UserContext.require();
        DataScope scope = DataScopes.of(user);
        if (scope == DataScope.ALL) {
            return true;
        }
        if (scope == DataScope.TEAM && DataScopes.teamScopeAvailable(user)) {
            query.setTeamName(user.team());
            return true;
        }
        return false;
    }

    /**
     * 查看档案详情：先做调阅范围校验（F1-05），通过后写一条调阅记录。
     */
    public PatientVO detail(Long id) {
        accessService.checkAndLog(id);
        return view(id);
    }

    /** 不做调阅校验、不记日志的读取（建档回显等内部场景使用） */
    public PatientVO view(Long id) {
        PatientVO vo = patientMapper.selectById(id);
        if (vo == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "档案不存在或已删除");
        }
        if (vo.getBirthday() != null) {
            vo.setAge(Period.between(vo.getBirthday(), LocalDate.now()).getYears());
        }
        return vo;
    }

    /**
     * 新建档案（F1-01）：生成档案号、写入患者与病种关联。
     */
    @Transactional
    public PatientVO create(CreatePatientRequest req) {
        if (req.getBirthday() != null && req.getBirthday().isAfter(LocalDate.now())) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "出生日期不能晚于今天");
        }

        // 只有填了生日时才做”同名同生日”判重，避免两个同名但无生日的患者互相阻塞
        if (req.getBirthday() != null
                && patientMapper.countSamePerson(req.getName(), req.getBirthday()) > 0) {
            throw new BizException("已存在同名同生日的档案，请先在列表中确认是否重复建档");
        }

        // 签约医生校验与导入保持一致：必须存在、在岗；团队范围用户只能给本团队的医生建档
        DoctorBriefVO doctor = requireUsableDoctor(req.getDoctorId());
        requireDoctorInTeam(doctor, true);

        List<Long> diseaseIds = distinctDiseaseIds(req.getDiseaseIds());
        if (!diseaseIds.isEmpty()) {
            int exists = patientMapper.countDiseases(diseaseIds);
            if (exists != diseaseIds.size()) {
                throw new BizException(ResultCode.PARAM_ERROR.code(), "存在无效的病种 ID，请重新选择");
            }
        }

        Patient patient = new Patient();
        patient.setPatientNo(nextPatientNo());
        patient.setName(req.getName().trim());
        patient.setGender(req.getGender());
        patient.setBirthday(req.getBirthday());
        patient.setAddress(req.getAddress().trim());
        patient.setDoctorId(req.getDoctorId());
        patient.setRiskLevel(req.getRiskLevel() == null ? DEFAULT_RISK_LEVEL : req.getRiskLevel());
        patient.setSignFlag(req.getSignFlag() == null ? 1 : req.getSignFlag());
        patient.setStatus(DEFAULT_STATUS);

        try {
            patientMapper.insert(patient);
        } catch (DuplicateKeyException ex) {
            // 并发建卡时可能生成相同档案号，patient_no 上有唯一索引兜底
            throw new BizException(ResultCode.BIZ_ERROR.code(), "档案号生成冲突，请重试");
        }

        if (!diseaseIds.isEmpty()) {
            patientMapper.insertDiseases(patient.getId(), diseaseIds);
        }
        return view(patient.getId());
    }

    /**
     * 编辑档案（F1-01）：修改基本信息与病种。
     *
     * <p>风险分层不在这里改：分层变动须走 F1-03「调整分层」并填写原因，避免绕过确认与留痕。</p>
     */
    @Transactional
    public PatientVO update(Long id, UpdatePatientRequest req) {
        accessService.requireAccess(id);
        PatientVO old = patientMapper.selectById(id);
        if (old == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "档案不存在或已删除");
        }
        if (req.getBirthday() != null && req.getBirthday().isAfter(LocalDate.now())) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "出生日期不能晚于今天");
        }
        // 签约医生校验与建档一致：必须存在、在岗；团队范围用户只在改签医生时限定本团队
        // （跨团队授权编辑时保留原签约医生不动，不应被拦下）
        DoctorBriefVO doctor = requireUsableDoctor(req.getDoctorId());
        if (!req.getDoctorId().equals(old.getDoctorId())) {
            requireDoctorInTeam(doctor, false);
        }
        String name = req.getName().trim();
        if (req.getBirthday() != null
                && patientMapper.countSamePersonExcluding(name, req.getBirthday(), id) > 0) {
            throw new BizException("已存在同名同生日的档案，请核对后再修改");
        }

        List<Long> newIds = distinctDiseaseIds(req.getDiseaseIds());
        if (req.getDiseaseIds() != null && !newIds.isEmpty()
                && patientMapper.countDiseases(newIds) != newIds.size()) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "存在无效的病种 ID，请重新选择");
        }

        Patient patient = new Patient();
        patient.setId(id);
        patient.setName(name);
        patient.setGender(req.getGender());
        patient.setBirthday(req.getBirthday());
        patient.setAddress(req.getAddress().trim());
        patient.setDoctorId(req.getDoctorId());
        patient.setSignFlag(req.getSignFlag() == null ? old.getSignFlag() : req.getSignFlag());
        if (patientMapper.update(patient) == 0) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "档案不存在或已删除");
        }

        // 病种：传了列表才同步（保留未变动病种的登记信息，只增删差异项）
        if (req.getDiseaseIds() != null) {
            Set<Long> nowIds = new HashSet<>();
            for (PatientDiseaseVO d : patientMapper.selectDiseasesByPatient(id)) {
                nowIds.add(d.getDiseaseId());
            }
            for (Long oldId : nowIds) {
                if (!newIds.contains(oldId)) {
                    patientMapper.deletePatientDisease(id, oldId);
                }
            }
            for (Long addId : newIds) {
                if (!nowIds.contains(addId)) {
                    patientMapper.insertPatientDisease(id, addId, LocalDate.now(), null);
                }
            }
        }
        return view(id);
    }

    /** 签约医生校验（建档、编辑共用）：医生必须存在且在岗 */
    private DoctorBriefVO requireUsableDoctor(Long doctorId) {
        DoctorBriefVO doctor = patientMapper.selectDoctorById(doctorId);
        if (doctor == null) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "签约医生不存在");
        }
        if (!"在岗".equals(doctor.getStatus())) {
            throw new BizException(ResultCode.PARAM_ERROR.code(),
                    "签约医生「" + doctor.getName() + "」不在岗");
        }
        return doctor;
    }

    /** 团队范围用户只能选择本团队的医生（建档必验；编辑仅在改签医生时验） */
    private void requireDoctorInTeam(DoctorBriefVO doctor, boolean creating) {
        LoginUser user = UserContext.require();
        if (DataScopes.of(user) != DataScope.TEAM) {
            return;
        }
        boolean sameTeam = DataScopes.teamScopeAvailable(user)
                && user.team().equals(doctor.getTeamName());
        if (!sameTeam) {
            throw new BizException(ResultCode.PARAM_ERROR.code(),
                    "签约医生「" + doctor.getName() + "」属于「" + doctor.getTeamName()
                            + "」，你只能" + (creating
                            ? "给本团队（" + user.team() + "）建档"
                            : "改签本团队（" + user.team() + "）的医生"));
        }
    }

    /** 查询患者已登记病种（F1-02） */
    public List<PatientDiseaseVO> diseases(Long patientId) {
        accessService.requireAccess(patientId);
        return patientMapper.selectDiseasesByPatient(patientId);
    }

    /** 登记一个病种，重复登记给出明确提示 */
    @Transactional
    public List<PatientDiseaseVO> addDisease(Long patientId, AddPatientDiseaseRequest req) {
        accessService.requireAccess(patientId);
        if (patientMapper.countDiseases(List.of(req.getDiseaseId())) == 0) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "病种不存在或已停用");
        }
        try {
            patientMapper.insertPatientDisease(patientId, req.getDiseaseId(),
                    req.getConfirmedAt(), req.getComplication());
        } catch (DuplicateKeyException ex) {
            throw new BizException("该患者已登记此病种，请勿重复登记");
        }
        return patientMapper.selectDiseasesByPatient(patientId);
    }

    /** 取消病种登记 */
    @Transactional
    public List<PatientDiseaseVO> removeDisease(Long patientId, Long diseaseId) {
        accessService.requireAccess(patientId);
        if (patientMapper.deletePatientDisease(patientId, diseaseId) == 0) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "该患者未登记此病种");
        }
        return patientMapper.selectDiseasesByPatient(patientId);
    }

    /** 档案号规则：PT-年份-4 位序号，如 PT-2026-0001 */
    private String nextPatientNo() {
        String prefix = "PT-" + LocalDate.now().getYear() + "-";
        String max = patientMapper.selectMaxNo(prefix);
        int seq = 1;
        if (max != null && max.length() > prefix.length()) {
            try {
                seq = Integer.parseInt(max.substring(prefix.length())) + 1;
            } catch (NumberFormatException ignored) {
                seq = 1;
            }
        }
        return prefix + String.format("%04d", seq);
    }

    private List<Long> distinctDiseaseIds(List<Long> raw) {
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<Long> set = new LinkedHashSet<>();
        for (Long id : raw) {
            if (id != null) {
                set.add(id);
            }
        }
        return List.copyOf(set);
    }
}
