package com.med.module.medication.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用药记录实体，对应表 medication。
 */
@Data
public class Medication {

    private Long id;
    private Long patientId;
    private String drugName;
    private String dosage;
    private String freq;
    private LocalDate startDate;
    private LocalDate endDate;
    /** 规律/间断/不服药 */
    private String adherenceLevel;
    private LocalDateTime createdAt;
}
