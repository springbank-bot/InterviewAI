package com.jtlee.interview_ai.config;

import com.jtlee.interview_ai.interceptor.AdminInterceptor;
import com.jtlee.interview_ai.interceptor.AuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;
    private final AdminInterceptor adminInterceptor;

    public WebConfig(
            AuthInterceptor authInterceptor,
            AdminInterceptor adminInterceptor
    ) {
        this.authInterceptor = authInterceptor;
        this.adminInterceptor = adminInterceptor;
    }

    @Override
    public void addInterceptors(
            InterceptorRegistry registry
    ) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns(
                        "/api/user/**",
                        "/api/questions/**",
                        "/api/resumes/**",
                        "/api/interviews/**",
                        "/api/admin/**"
                );

        registry.addInterceptor(adminInterceptor)
                .addPathPatterns("/api/questions/**", "/api/admin/**");
    }
}
