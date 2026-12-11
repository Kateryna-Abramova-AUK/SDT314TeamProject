package com.tidebreaker.architecture.event;

import java.time.Instant;

public record DomainEvent(String type, String source, String detail, Instant occurredAt) {
    public static DomainEvent of(String type, String source, String detail) {
        return new DomainEvent(type, source, detail, Instant.now());
    }
}
