package com.relay.stats;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;

class RecentEventsServiceTest {

    private final RecentEventsService service =
            new RecentEventsService(mock(RecentEventsRepository.class));

    @Test
    void missingLimitUsesTheDefault() {
        assertThat(service.clamp(null)).isEqualTo(20);
    }

    @Test
    void nonNumericLimitUsesTheDefault() {
        assertThat(service.clamp("abc")).isEqualTo(20);
    }

    @Test
    void tooBigLimitIsCappedAt100() {
        assertThat(service.clamp("5000")).isEqualTo(100);
        assertThat(service.clamp("99999999999999999999")).isEqualTo(20); // does not fit a long: default
    }

    @Test
    void zeroAndNegativeLimitsBecomeOne() {
        assertThat(service.clamp("0")).isEqualTo(1);
        assertThat(service.clamp("-7")).isEqualTo(1);
    }
}