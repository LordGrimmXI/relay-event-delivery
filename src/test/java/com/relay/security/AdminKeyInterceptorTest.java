package com.relay.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AdminKeyInterceptorTest {

    private boolean call(AdminKeyInterceptor interceptor, String headerValue) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (headerValue != null) {
            request.addHeader(AdminKeyInterceptor.HEADER, headerValue);
        }
        return interceptor.preHandle(request, new MockHttpServletResponse(), new Object());
    }

    @Test
    void correctKeyIsAccepted() {
        assertThat(call(new AdminKeyInterceptor("s3cret"), "s3cret")).isTrue();
    }

    @Test
    void wrongKeyIsRejected() {
        assertThatThrownBy(() -> call(new AdminKeyInterceptor("s3cret"), "nope"))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void missingHeaderIsRejected() {
        assertThatThrownBy(() -> call(new AdminKeyInterceptor("s3cret"), null))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void prefixOfTheKeyIsRejected() {
        assertThatThrownBy(() -> call(new AdminKeyInterceptor("s3cret"), "s3c"))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void unconfiguredKeyRejectsEvenAnEmptyHeader() {
        assertThatThrownBy(() -> call(new AdminKeyInterceptor(""), ""))
                .isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> call(new AdminKeyInterceptor(null), "anything"))
                .isInstanceOf(UnauthorizedException.class);
    }
}