package com.relay.security;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.relay.event.EventStatusController;
import com.relay.event.EventStatusResponse;
import com.relay.event.EventStatusService;

@WebMvcTest(value = EventStatusController.class, properties = "relay.admin-key=real-test-key")
class AdminKeyWebTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    EventStatusService eventStatusService;

    @Test
    void noKey_returns401() throws Exception {
        mockMvc.perform(get("/events/27"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Missing or invalid admin key"));
    }

    @Test
    void wrongKey_returns401() throws Exception {
        mockMvc.perform(get("/events/27").header("X-Admin-Key", "wrong"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rightKey_passesThrough() throws Exception {
        when(eventStatusService.get(27L)).thenReturn(
                new EventStatusResponse(27L, "order.created", Instant.now(), List.of()));

        mockMvc.perform(get("/events/27").header("X-Admin-Key", "real-test-key"))
                .andExpect(status().isOk());
    }
}