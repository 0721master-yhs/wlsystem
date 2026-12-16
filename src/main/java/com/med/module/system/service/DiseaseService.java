package com.med.module.system.service;

import com.med.common.BizException;
import com.med.common.ResultCode;
import com.med.common.SqlLike;
import com.med.module.system.dto.DiseaseSaveRequest;
import com.med.module.system.entity.Disease;
import com.med.module.system.mapper.DiseaseMapper;
import com.med.module.system.vo.DiseaseVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * 病种目录维护（F1-06 数据字典：病种）。
 *
 * <p>两条硬规则：
 * <ul>
 *   <li>编码不可修改 —— 档案（patient_disease）、随访规范（followup_spec）都按 id 关联，
 *       编码是对外标识，改了会让历史数据对不上；</li>
 *   <li>停用不删除 —— 已建档患者仍要显示病种名称，删了历史数据就丢标签。</li>
 * </ul>
 */
@Service
public class DiseaseService {

    private static final String STATUS_ON = "启用";
    private static final String STATUS_OFF = "停用";

    private final DiseaseMapper diseaseMapper;

    public DiseaseService(DiseaseMapper diseaseMapper) {
        this.diseaseMapper = diseaseMapper;
    }

    /** 病种列表，可按编码/名称关键字与状态过滤。 */
    public List<DiseaseVO> list(String keyword, String status) {
        String kw = keyword == null ? null : SqlLike.escape(keyword.trim());
        String st = status == null ? null : status.trim();
        return diseaseMapper.selectList(kw, st);
    }

    /** 新增病种：编码统一转大写，重复直接拒绝。 */
    @Transactional(rollbackFor = Exception.class)
    public DiseaseVO create(DiseaseSaveRequest req) {
        String code = req.getDiseaseCode().trim().toUpperCase(Locale.ROOT);
        if (diseaseMapper.countByCode(code) > 0) {
            throw new BizException(ResultCode.BIZ_ERROR.code(), "病种编码「" + code + "」已存在");
        }
        Disease disease = new Disease();
        disease.setDiseaseCode(code);
        fillEditable(disease, req);
        diseaseMapper.insert(disease);
        return diseaseMapper.selectById(disease.getId());
    }

    /** 修改病种：只改名称、管理类型、推荐频次、分层依据；编码与状态不在这里动。 */
    @Transactional(rollbackFor = Exception.class)
    public DiseaseVO update(Long id, DiseaseSaveRequest req) {
        DiseaseVO exist = diseaseMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "病种不存在（id=" + id + "）");
        }
        if (req.getDiseaseCode() != null && !req.getDiseaseCode().isBlank()
                && !exist.getDiseaseCode().equalsIgnoreCase(req.getDiseaseCode().trim())) {
            throw new BizException(ResultCode.PARAM_ERROR.code(),
                    "病种编码不可修改（档案与随访规范按 id 关联，编码是对外标识）；如确需改码，请新增一条并从旧病种迁移档案");
        }
        Disease disease = new Disease();
        disease.setId(id);
        fillEditable(disease, req);
        diseaseMapper.update(disease);
        return diseaseMapper.selectById(id);
    }

    /** 启用 / 停用：停用只是不再出现在新建档案的下拉里，已建档不受影响。 */
    @Transactional(rollbackFor = Exception.class)
    public DiseaseVO changeStatus(Long id, String status) {
        String st = status == null ? "" : status.trim();
        if (!STATUS_ON.equals(st) && !STATUS_OFF.equals(st)) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "状态只能是 启用 或 停用");
        }
        DiseaseVO exist = diseaseMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "病种不存在（id=" + id + "）");
        }
        diseaseMapper.updateStatus(id, st);
        return diseaseMapper.selectById(id);
    }

    private void fillEditable(Disease disease, DiseaseSaveRequest req) {
        disease.setDiseaseName(req.getDiseaseName().trim());
        disease.setManageType(req.getManageType().trim());
        disease.setFollowupFreq(trimToNull(req.getFollowupFreq()));
        disease.setLevelRule(trimToNull(req.getLevelRule()));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
