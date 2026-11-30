package com.med;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 慢病管理与随访平台 - 后端启动类。
 */
@SpringBootApplication
@MapperScan("com.med.module.**.mapper")
public class MedApplication {

    public static void main(String[] args) {
        SpringApplication.run(MedApplication.class, args);
    }
}
