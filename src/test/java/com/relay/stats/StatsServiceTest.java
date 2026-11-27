package com.relay.stats;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.Test;

class StatsServiceTest {

    @Test
    void missingStatusesBecomeZero() {
        StatsRepository repository = mock(StatsRepository.class);
        when(repository.countDeliveriesByStatus()).thenReturn(Map.of());

        StatsResponse response = new StatsService(repository).get();

        assertThat(response).isEqualTo(new StatsResponse(0, 0, 0, 0));
    }

    @Test
    void countsAreMappedToTheRightFields() {
        StatsRepository repository = mock(StatsRepository.class);
        when(repository.countDeliveriesByStatus()).thenReturn(Map.of(
                "PENDING", 1L,
                "RUNNING", 2L,
                "DELIVERED", 3L,
                "PERMANENTLY_FAILED", 4L));

        StatsResponse response = new StatsService(repository).get();

        assertThat(response).isEqualTo(new StatsResponse(1, 2, 3, 4));
    }
}