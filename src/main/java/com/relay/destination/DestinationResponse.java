package com.relay.destination;

import java.time.Instant;

public record DestinationResponse(
        Long id,
        String name,
        String url,
        boolean isActive,
        Instant createdAt
) {

    public static DestinationResponse from(Destination destination) {
        return new DestinationResponse(
            destination.id(),
            destination.name(),
            DestinationUrlMasker.mask(destination.url()),
            destination.isActive(),
            destination.createdAt()
        );
    }
}