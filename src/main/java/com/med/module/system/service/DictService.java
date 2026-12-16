package com.med.module.system.service;

import com.med.common.BizException;
import com.med.common.ResultCode;
import com.med.common.SqlLike;
import com.med.module.system.dto.DictItemRequest;
import com.med.module.system.entity.SysDict;
import com.med.module.system.mapper.SysDictMapper;
import com.med.module.system.vo.DictItemVO;
import com.med.module.system.vo.DictTypeVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据字典（F1-06）。
 *
 * <p>与 {@code /api/meta}（医生、病种）的分工：医生与病种是业务表、带业务属性（职称、团队、随访频次），
 * 由各模块自己的接口提供；本服务只管“枚举值”——风险分层、随访方式、预警类型/等级、依从性这些
 * 业务表里以字符串存的原值。</p>
 *
 * <p>两条硬规则：</p>
 * <ol>
 *   <li>{@code dictType + dictCode} 一旦被业务数据引用就不可修改（改了历史数据就找不到标签），
 *       只能新增新值或停用旧值；</li>
 *   <li>停用只改 {@code status}，不物理删除。</li>
 * </ol>
 */
@Service
public class DictService {

    private static final int STATUS_ENABLED = 1;

    private static final int STATUS_DISABLED = 0;

    private final SysDictMapper dictMapper;

    public DictService(SysDictMapper dictMapper) {
        this.dictMapper = dictMapper;
    }

    /**
     * 全部启用字典，按类型分组（前端一次拉取、缓存到下次刷新）。
     */
    public Map<String, List<DictItemVO>> allEnabled() {
        Map<String, List<DictItemVO>> grouped = new LinkedHashMap<>();
        for (DictItemVO item : dictMapper.selectEnabledItems()) {
            grouped.computeIfAbsent(item.getDictType(), key -> new ArrayList<>()).add(item);
        }
        return grouped;
    }

    /** 单个类型的启用项（下拉框） */
    public List<DictItemVO> byType(String type) {
        String normalized = normalizeType(type);
        requireType(normalized);
        return dictMapper.selectItems(normalized, null, STATUS_ENABLED);
    }

    /** 类型列表（含条目数），管理页标签用 */
    public List<DictTypeVO> types() {
        return dictMapper.selectTypes();
    }

    /** 管理视图：含停用项，支持关键字与状态筛选 */
    public List<DictItemVO> adminItems(String type, String keyword, Integer status) {
        String escaped = keyword == null ? null : SqlLike.escape(keyword.trim());
        return dictMapper.selectItems(blankToNull(normalizeType(type)), blankToNull(escaped), status);
    }

    @Transactional
    public DictItemVO create(DictItemRequest req) {
        String type = normalizeType(req.getDictType());
        requireType(type);
        String code = req.getDictCode().trim();
        if (dictMapper.countCode(type, code, null) > 0) {
            throw new BizException("「" + type + "」下已存在取值「" + code + "」，要改名称请直接编辑该条目");
        }

        SysDict dict = new SysDict();
        dict.setDictType(type);
        dict.setDictCode(code);
        dict.setDictLabel(req.getDictLabel().trim());
        dict.setSortNo(req.getSortNo() == null ? nextSortNo(type) : req.getSortNo());
        dict.setStatus(req.getStatus() == null ? STATUS_ENABLED : req.getStatus());
        dict.setRemark(blankToNull(req.getRemark()));
        dictMapper.insert(dict);
        return dictMapper.selectById(dict.getId());
    }

    @Transactional
    public DictItemVO update(Long id, DictItemRequest req) {
        DictItemVO exist = dictMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "字典项不存在或已被删除");
        }
        if (!exist.getDictType().equals(normalizeType(req.getDictType()))
                || !exist.getDictCode().equals(req.getDictCode().trim())) {
            throw new BizException(ResultCode.PARAM_ERROR.code(),
                    "字典类型与取值不可修改（业务表按取值存数据）；如需要新取值，请新增一条");
        }

        SysDict dict = new SysDict();
        dict.setId(id);
        dict.setDictLabel(req.getDictLabel().trim());
        dict.setSortNo(req.getSortNo() == null ? exist.getSortNo() : req.getSortNo());
        dict.setStatus(req.getStatus() == null ? exist.getStatus() : req.getStatus());
        dict.setRemark(blankToNull(req.getRemark()));
        dictMapper.update(dict);
        return dictMapper.selectById(id);
    }

    /** 启用 / 停用（停用项不再出现在下拉框，历史数据仍可显示原值） */
    @Transactional
    public DictItemVO changeStatus(Long id, Integer status) {
        if (status == null || (status != STATUS_ENABLED && status != STATUS_DISABLED)) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "状态只能是 0（停用）或 1（启用）");
        }
        DictItemVO exist = dictMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.NOT_FOUND.code(), "字典项不存在或已被删除");
        }
        if (!status.equals(exist.getStatus())) {
            dictMapper.updateStatus(id, status);
        }
        return dictMapper.selectById(id);
    }

    private void requireType(String type) {
        if (dictMapper.countType(type) == 0) {
            throw new BizException(ResultCode.PARAM_ERROR.code(), "字典类型不存在：" + type);
        }
    }

    /** 新条目默认排在同类末尾，省得每次都要手填排序号 */
    private int nextSortNo(String type) {
        int max = 0;
        for (DictItemVO item : dictMapper.selectItems(type, null, null)) {
            if (item.getSortNo() != null && item.getSortNo() > max) {
                max = item.getSortNo();
            }
        }
        return max + 10;
    }

    private String normalizeType(String type) {
        return type == null ? "" : type.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
