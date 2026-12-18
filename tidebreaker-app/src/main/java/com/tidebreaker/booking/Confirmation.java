package com.tidebreaker.booking;

import java.util.Map;

public record Confirmation(String id, String customer, String service, String slot) {

    public Map<String, String> messageValues() {
        return Map.of("name", customer, "service", service, "slot", slot);
    }

    @Override
    public String toString() {
        return "Confirmation[" + id + ": " + customer + ", " + service + " @ " + slot + "]";
    }
}
