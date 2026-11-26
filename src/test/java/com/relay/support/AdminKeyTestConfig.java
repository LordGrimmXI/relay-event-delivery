package com.relay.support;

import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcBuilderCustomizer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.relay.security.AdminKeyInterceptor;

@TestConfiguration(proxyBeanMethods = false)
public class AdminKeyTestConfig {

    public static final String TEST_KEY = "test-admin-key";

    // Adds the admin key header to every MockMvc request built in a test.
    @Bean
    public MockMvcBuilderCustomizer adminKeyHeaderCustomizer() {
        return builder -> builder.defaultRequest(
                get("/").header(AdminKeyInterceptor.HEADER, TEST_KEY));
    }
}