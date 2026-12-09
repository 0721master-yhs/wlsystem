package com.med.module.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增 / 修改病种的请求体。
 *
 * <p>修改时不接受新编码（编码是被档案、规范引用的对外标识），由服务层忽略。
 */
@Data
public class DiseaseSaveRequest {

    @NotBlank(message = "病种编码不能为空")
    @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_]{1,19}$",
            message = "病种编码要字母开头，只能用字母、数字、下划线（2~20 位），如 HYP、T2DM")
    private String diseaseCode;

    @NotBlank(message = "病种名称不能为空")
    @Size(max = 32, message = "病种名称最多 32 个字")
    private String diseaseName;

    @NotBlank(message = "管理类型不能为空")
    @Size(max = 20, message = "管理类型最多 20 个字")
    private String manageType;

    @Size(max = 20, message = "推荐随访次数最多 20 个字")
    private String followupFreq;

    @Size(max = 500, message = "分层依据最多 500 个字")
    private String levelRule;
}
