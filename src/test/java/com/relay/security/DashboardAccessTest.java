package com.relay.security;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.relay.stats.StatsController;
import com.relay.stats.StatsService;

@WebMvcTest(value = StatsController.class, properties = "relay.admin-key=real-test-key")
class DashboardAccessTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    StatsService statsService;

    @SuppressWarnings("null")
    @Test
    void dashboardPage_loadsWithoutAKey() throws Exception {
        mockMvc.perform(get("/dashboard/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Relay dashboard")));
    }

    @Test
    void api_stillRejectsRequestsWithoutAKey() throws Exception {
        mockMvc.perform(get("/stats"))
                .andExpect(status().isUnauthorized());
    }
}