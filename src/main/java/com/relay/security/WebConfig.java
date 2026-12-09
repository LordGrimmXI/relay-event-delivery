package com.relay.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String adminKey;

    public WebConfig(@Value("${relay.admin-key:}") String adminKey) {
        this.adminKey = adminKey;

        if (adminKey == null || adminKey.isBlank()) {
            log.warn("relay.admin-key is not set: every API request will be rejected with 401");
        }
    }

    @SuppressWarnings("null")
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // The dashboard page is static and holds no data; the API calls it makes are still guarded.
        registry.addInterceptor(new AdminKeyInterceptor(adminKey))
                .excludePathPatterns("/dashboard/**");
    }
}