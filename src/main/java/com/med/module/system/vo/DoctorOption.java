package com.med.module.system.vo;

import lombok.Data;

/**
 * 医生下拉选项（建档时选择签约医生）。
 */
@Data
public class DoctorOption {

    private Long id;
    private String name;
    private String title;
    private String teamName;
}
