package com.med.module.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 用户管理查询条件。
 */
@Data
@Schema(description = "用户管理查询条件")
public class UserQuery {

    @Schema(description = "页码，从 1 开始")
    private Integer page = 1;

    @Schema(description = "每页条数，默认 20，最大 100")
    private Integer size = 20;

    @Schema(description = "账号或姓名，模糊匹配")
    private String keyword;

    @Schema(description = "角色：ADMIN / DOCTOR / NURSE / PH")
    private String roleCode;

    @Schema(description = "状态：1 启用 0 停用")
    private Integer status;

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

    /**
     * MyBatis 解析 {@code #{q.offset}} 时走的是标准 getter（没有 getter 会抛
     * ReflectionException: There is no getter for property named 'offset'），
     * 所以这里必须显式提供。
     */
    public int getOffset() {
        return offset();
    }
}
