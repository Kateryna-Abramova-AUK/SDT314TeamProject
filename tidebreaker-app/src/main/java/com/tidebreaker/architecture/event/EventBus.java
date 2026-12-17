package com.tidebreaker.architecture.event;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;


/**
 * Design pattern: Event-Driven Architecture.
 * Purpose: EventBus publishes domain facts so independent subscribers can react without direct coupling.
 * Usage: Subscribe listeners to DomainEvent values and publish immutable event payloads.
 */
public final class EventBus {
    private final Map<String, List<EventListener>> listeners = new ConcurrentHashMap<>();

    public void subscribe(String eventType, EventListener listener) {
        listeners.computeIfAbsent(eventType, key -> new CopyOnWriteArrayList<>()).add(listener);
    }

    /** Delivers on the publishing thread and reports failures after all listeners have run. */
    public void publish(DomainEvent event) {
        RuntimeException failure = null;
        for (EventListener listener : listeners.getOrDefault(event.type(), List.of())) {
            try {
                listener.onEvent(event);
            } catch (RuntimeException e) {
                if (failure == null) {
                    failure = e;
                } else if (failure != e) {
                    failure.addSuppressed(e);
                }
            }
        }
        if (failure != null) {
            throw failure;
        }
    }
}
