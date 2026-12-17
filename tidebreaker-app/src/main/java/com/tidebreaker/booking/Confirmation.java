package com.tidebreaker.booking;

import java.util.Map;


/**
 * Design pattern: Observer.
 * Purpose: Confirmation notifies registered observers when the shared booking calendar changes.
 * Usage: Publish a BookingEvent instead of calling observers as concrete dependencies.
 */
public record Confirmation(String id, String customer, String service, String slot) {

    public Map<String, String> messageValues() {
        return Map.of("name", customer, "service", service, "slot", slot);
    }

    @Override public String toString() {
        return "Confirmation[" + id + ": " + customer + ", " + service + " @ " + slot + "]";
    }
}
