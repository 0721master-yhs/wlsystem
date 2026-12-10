package com.med.config;

import com.med.security.AuditInterceptor;
import com.med.security.JwtInterceptor;
import com.med.security.PermissionInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 跨域与登录拦截配置。
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final JwtInterceptor jwtInterceptor;
    private final PermissionInterceptor permissionInterceptor;
    private final AuditInterceptor auditInterceptor;
    private final String[] allowedOrigins;

    public WebConfig(JwtInterceptor jwtInterceptor,
                     PermissionInterceptor permissionInterceptor,
                     AuditInterceptor auditInterceptor,
                     @Value("${app.cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173}") String origins) {
        this.jwtInterceptor = jwtInterceptor;
        this.permissionInterceptor = permissionInterceptor;
        this.auditInterceptor = auditInterceptor;
        this.allowedOrigins = origins.split(",");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 顺序重要：先校验登录态填充 UserContext，再校验 @RequirePerm 权限点
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/health",
                        "/api/auth/login",
                        "/v3/api-docs/**",
                        "/swagger-ui/**",
                        "/swagger-ui.html"
                );
        registry.addInterceptor(permissionInterceptor)
                .addPathPatterns("/api/**");
        // 审计放最后：afterCompletion 逆序执行，此时 UserContext 还没被 JWT 拦截器清掉
        registry.addInterceptor(auditInterceptor)
                .addPathPatterns("/api/**");
    }
}
