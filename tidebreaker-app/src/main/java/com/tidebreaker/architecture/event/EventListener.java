package com.tidebreaker.architecture.event;

@FunctionalInterface

/**
 * Design pattern: Event-Driven Architecture.
 * Purpose: EventListener publishes domain facts so independent subscribers can react without direct coupling.
 * Usage: Subscribe listeners to DomainEvent values and publish immutable event payloads.
 */
public interface EventListener {
    void onEvent(DomainEvent event);
}
