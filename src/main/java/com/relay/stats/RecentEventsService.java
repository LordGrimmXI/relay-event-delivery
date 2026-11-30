package com.relay.stats;

import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class RecentEventsService {

    static final int DEFAULT_LIMIT = 20;
    static final int MAX_LIMIT = 100;

    private final RecentEventsRepository recentEvents;

    public RecentEventsService(RecentEventsRepository recentEvents) {
        this.recentEvents = recentEvents;
    }

    // Missing or non-numeric -> 20. Below 1 -> 1. Above 100 -> 100.
    public List<RecentEventSummary> list(String rawLimit) {
        return recentEvents.findRecent(clamp(rawLimit));
    }

    int clamp(String rawLimit) {
        if (rawLimit == null) {
            return DEFAULT_LIMIT;
        }

        long parsed;
        try {
            parsed = Long.parseLong(rawLimit.trim());
        } catch (NumberFormatException ex) {
            return DEFAULT_LIMIT;
        }

        return (int) Math.max(1, Math.min(MAX_LIMIT, parsed));
    }
}