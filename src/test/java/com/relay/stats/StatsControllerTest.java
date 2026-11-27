package com.relay.stats;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.relay.support.AdminKeyTestConfig;

@WebMvcTest(value = StatsController.class, properties = "relay.admin-key=" + AdminKeyTestConfig.TEST_KEY)
@Import(AdminKeyTestConfig.class)
class StatsControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    StatsService statsService;

    @Test
    void get_returnsTheFourCounts() throws Exception {
        when(statsService.get()).thenReturn(new StatsResponse(1, 2, 3, 4));

        mockMvc.perform(get("/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pending").value(1))
                .andExpect(jsonPath("$.running").value(2))
                .andExpect(jsonPath("$.delivered").value(3))
                .andExpect(jsonPath("$.permanentlyFailed").value(4));
    }
}