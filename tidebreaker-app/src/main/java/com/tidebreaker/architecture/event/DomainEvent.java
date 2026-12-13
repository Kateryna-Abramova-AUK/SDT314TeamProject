package com.tidebreaker.architecture.event;

import java.time.Instant;

public record DomainEvent(String type, String source, String detail, Instant occurredAt) {
    public static final String WEATHER_CHANGED = "WEATHER_CHANGED";

    public static DomainEvent weatherChanged(String source, String beach) {
        if (beach == null || beach.isBlank()) {
            throw new IllegalArgumentException("Beach is required for a weather change");
        }
        return of(WEATHER_CHANGED, source, beach);
    }

    public static DomainEvent of(String type, String source, String detail) {
        return new DomainEvent(type, source, detail, Instant.now());
    }
}
