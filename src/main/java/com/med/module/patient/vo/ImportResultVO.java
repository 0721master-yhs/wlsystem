package com.med.module.patient.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 患者批量导入结果（F1-06 导入导出）。
 *
 * <p>校验不通过时不写库：failed &gt; 0 表示整批都未导入，用户改完文件重传即可。
 */
@Data
public class ImportResultVO {

    /** 文件里的数据行数（不含表头、跳过行） */
    private int total;

    /** 实际写入条数 */
    private int imported;

    /** 校验失败行数 */
    private int failed;

    /** 错误明细，最多保留 50 条（前面几条就够用户改了） */
    private List<Row> errors = new ArrayList<>();

    /** 是否整批落库成功 */
    private boolean committed;

    /** 给前端的一句提示 */
    private String message;

    @Data
    public static class Row {
        /** 文件行号（含表头，从 1 开始，与 Excel 里看到的一致） */
        private int rowNo;
        private String name;
        private String message;

        public Row(int rowNo, String name, String message) {
            this.rowNo = rowNo;
            this.name = name;
            this.message = message;
        }
    }
}
