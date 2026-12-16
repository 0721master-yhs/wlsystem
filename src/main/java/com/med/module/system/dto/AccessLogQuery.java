package com.med.module.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 档案调阅日志查询条件（F1-06）：按患者 / 调阅人 / 时间查。
 *
 * <p>调阅记录本来由 F1-05 的 AccessService 写入 {@code patient_access_log}，
 * 但之前只有「某个患者的调阅列表」一个接口，无法按人、按时间段倒查——这里补上。</p>
 */
@Data
@Schema(description = "档案调阅日志查询条件")
public class AccessLogQuery {

    @Schema(description = "页码，从 1 开始")
    private Integer page = 1;

    @Schema(description = "每页条数，默认 20，最大 100")
    private Integer size = 20;

    @Schema(description = "患者ID")
    private Long patientId;

    @Schema(description = "调阅人姓名，模糊匹配")
    private String userName;

    @Schema(description = "调阅类型：团队内 / 跨团队授权 / 管理员")
    private String accessType;

    @Schema(description = "开始日期 yyyy-MM-dd（含当天）")
    private String from;

    @Schema(description = "结束日期 yyyy-MM-dd（含当天）")
    private String to;

    public int pageSafe() {
        if (page == null || page < 1) {
            return 1;
        }
        // 防止 page 过大导致 offset 溢出成负数（LIMIT 语法错误 → 500）
        return Math.min(page, 1_000_000);
    }

    public int sizeSafe() {
        int s = size == null ? 20 : size;
        return Math.min(Math.max(s, 1), 100);
    }

    public int offset() {
        return (pageSafe() - 1) * sizeSafe();
    }
}
