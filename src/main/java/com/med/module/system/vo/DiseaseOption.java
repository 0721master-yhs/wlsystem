package com.med.module.system.vo;

import lombok.Data;

/**
 * 病种下拉选项（建档时登记病种）。
 */
@Data
public class DiseaseOption {

    private Long id;
    private String diseaseCode;
    private String diseaseName;
}
