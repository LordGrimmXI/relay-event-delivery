package com.relay.stats;

public record StatsResponse(
    long pending,
    long running,
    long delivered,
    long permanentlyFailed
) {}