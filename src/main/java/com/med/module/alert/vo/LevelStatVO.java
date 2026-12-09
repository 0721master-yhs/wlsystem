package com.med.module.alert.vo;

import lombok.Data;

/**
 * 按等级统计。
 */
@Data
public class LevelStatVO {

    private String level;
    private Integer total;
    private Integer closed;
}
