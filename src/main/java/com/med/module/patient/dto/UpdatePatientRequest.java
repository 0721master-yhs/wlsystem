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
 * 编辑患者档案请求（F1-01）。
 *
 * <p>与新建的区别：档案号不可改；风险分层不在这里改（走 F1-03 的「调整分层」以保留确认记录）。</p>
 */
@Data
public class UpdatePatientRequest {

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

    /** 是否签约：1 是，0 否；不填时保持原值 */
    private Integer signFlag;

    /**
     * 病种 ID 列表：不传（null）表示不改病种；传空数组表示清空所有病种。
     */
    private List<Long> diseaseIds;
}
