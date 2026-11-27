package com.relay.stats;

import java.util.Map;

import org.springframework.stereotype.Service;

@Service
public class StatsService {

    private final StatsRepository stats;

    public StatsService(StatsRepository stats) {
        this.stats = stats;
    }

    public StatsResponse get() {
        Map<String, Long> counts = stats.countDeliveriesByStatus();

        return new StatsResponse(
                counts.getOrDefault("PENDING", 0L),
                counts.getOrDefault("RUNNING", 0L),
                counts.getOrDefault("DELIVERED", 0L),
                counts.getOrDefault("PERMANENTLY_FAILED", 0L)
        );
    }
}