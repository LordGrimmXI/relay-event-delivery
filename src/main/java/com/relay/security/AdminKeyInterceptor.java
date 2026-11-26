package com.relay.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.lang.NonNull;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class AdminKeyInterceptor implements HandlerInterceptor {

    public static final String HEADER = "X-Admin-Key";

    private final byte[] expected;

    public AdminKeyInterceptor(String adminKey) {
        this.expected = adminKey == null
                ? new byte[0]
                : adminKey.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public boolean preHandle(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler) {
        String given = request.getHeader(HEADER);

        // No configured key means nobody gets in (fail closed).
        if (expected.length == 0 || given == null) {
            throw new UnauthorizedException();
        }

        boolean matches = MessageDigest.isEqual(expected, given.getBytes(StandardCharsets.UTF_8));
        if (!matches) {
            throw new UnauthorizedException();
        }

        return true;
    }
}