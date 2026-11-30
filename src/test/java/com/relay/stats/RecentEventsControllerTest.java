package com.relay.stats;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.relay.support.AdminKeyTestConfig;

@WebMvcTest(value = RecentEventsController.class, properties = "relay.admin-key=" + AdminKeyTestConfig.TEST_KEY)
@Import(AdminKeyTestConfig.class)
class RecentEventsControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    RecentEventsService recentEventsService;

    @Test
    void get_returnsTheListWithoutAPayload() throws Exception {
        when(recentEventsService.list("3")).thenReturn(List.of(
                new RecentEventSummary(9L, "order.created", Instant.now(), 1, 0, 2, 3)));

        mockMvc.perform(get("/events").param("limit", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].eventId").value(9))
                .andExpect(jsonPath("$[0].eventType").value("order.created"))
                .andExpect(jsonPath("$[0].pending").value(1))
                .andExpect(jsonPath("$[0].delivered").value(2))
                .andExpect(jsonPath("$[0].permanentlyFailed").value(3))
                .andExpect(jsonPath("$[0].payload").doesNotExist());
    }
}