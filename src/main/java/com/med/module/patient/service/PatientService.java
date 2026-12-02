package com.med.module.patient.service;

import com.med.common.PageResult;
import com.med.module.patient.dto.PatientQuery;
import com.med.module.patient.mapper.PatientMapper;
import com.med.module.patient.vo.PatientVO;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

/**
 * 患者档案服务。
 */
@Service
public class PatientService {

    private final PatientMapper patientMapper;

    public PatientService(PatientMapper patientMapper) {
        this.patientMapper = patientMapper;
    }

    /**
     * 分页查询档案列表。总数与列表使用同一套筛选条件，保证分页数字准确。
     */
    public PageResult<PatientVO> page(PatientQuery query) {
        int page = query.pageSafe();
        int size = query.sizeSafe();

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
}
