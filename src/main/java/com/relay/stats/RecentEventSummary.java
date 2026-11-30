package com.relay.stats;

import java.time.Instant;

public record RecentEventSummary(
    long eventId,
    String eventType,
    Instant createdAt,
    long pending,
    long running,
    long delivered,
    long permanentlyFailed
) {}