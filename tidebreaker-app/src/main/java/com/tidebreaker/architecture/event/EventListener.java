package com.tidebreaker.architecture.event;

@FunctionalInterface
public interface EventListener {
    void onEvent(DomainEvent event);
}
