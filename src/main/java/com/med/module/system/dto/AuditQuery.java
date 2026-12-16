package com.med.module.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 操作日志查询条件（F1-06）：按人 / 时间 / 模块 / 操作类型查。
 */
@Data
@Schema(description = "操作日志查询条件")
public class AuditQuery {

    @Schema(description = "页码，从 1 开始")
    private Integer page = 1;

    @Schema(description = "每页条数，默认 20，最大 100")
    private Integer size = 20;

    @Schema(description = "操作人账号，模糊匹配")
    private String username;

    @Schema(description = "操作人姓名，模糊匹配")
    private String realName;

    @Schema(description = "模块：档案 / 字典 / 审计 / 认证")
    private String module;

    @Schema(description = "操作：新增档案 / 修改 / 停用 / 导出 / 登录")
    private String action;

    @Schema(description = "结果：1 成功 0 失败")
    private Integer success;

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
