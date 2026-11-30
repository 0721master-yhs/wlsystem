package com.med.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger / OpenAPI 文档信息。
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI medOpenApi() {
        return new OpenAPI().info(new Info()
                .title("慢病管理与随访平台 API")
                .description("接口统一返回 { code, message, data }，登录后需在请求头携带 Bearer Token")
                .version("0.1.0"));
    }
}
