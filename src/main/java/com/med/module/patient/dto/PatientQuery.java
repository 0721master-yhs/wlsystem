package com.med.module.patient.dto;

import lombok.Data;

/**
 * 患者档案分页查询条件。
 */
@Data
public class PatientQuery {

    /** 页码，从 1 开始 */
    private Integer page = 1;

    /** 每页条数，最大 100 */
    private Integer size = 10;

    /** 关键字：姓名或档案号模糊匹配 */
    private String keyword;

    /** 风险分层：低危 / 中危 / 高危 / 极高危 */
    private String riskLevel;

    /** 状态：在管 / 转出 / 死亡 */
    private String status;

    /** 签约医生 ID */
    private Long doctorId;

    /** 团队范围（非管理员查询时由后端强制填入，F1-05 数据范围） */
    private String teamName;

    public int pageSafe() {
        if (page == null || page < 1) {
            return 1;
        }
        // 防止 page 过大导致 offset 溢出
        return Math.min(page, 1_000_000);
    }

    public int sizeSafe() {
        if (size == null || size < 1) {
            return 10;
        }
        return Math.min(size, 100);
    }

    public int offset() {
        return (pageSafe() - 1) * sizeSafe();
    }
}
