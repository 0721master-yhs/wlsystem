package com.med.module.patient.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 新建患者档案请求（F1-01 建档）。
 */
@Data
public class CreatePatientRequest {

    @NotBlank(message = "姓名不能为空")
    @Size(max = 32, message = "姓名不能超过 32 个字符")
    private String name;

    @NotBlank(message = "性别不能为空")
    @Pattern(regexp = "男|女", message = "性别只能是男或女")
    private String gender;

    @Past(message = "出生日期必须早于今天")
    private LocalDate birthday;

    @NotBlank(message = "居住地址不能为空")
    @Size(max = 128, message = "地址不能超过 128 个字符")
    private String address;

    @NotNull(message = "签约医生不能为空")
    private Long doctorId;

    /** 初始分层，可不填，默认低危 */
    @Pattern(regexp = "低危|中危|高危|极高危", message = "风险分层取值不合法")
    private String riskLevel;

    /** 是否签约：1 是，0 否；不填默认 1 */
    private Integer signFlag;

    /** 登记的病种 ID 列表（对应 disease.id），可空 */
    private List<Long> diseaseIds;
}
