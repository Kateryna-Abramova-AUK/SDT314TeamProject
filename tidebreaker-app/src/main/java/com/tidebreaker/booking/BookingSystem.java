package com.tidebreaker.booking;

import java.util.HashMap;
import java.util.Map;

/**
 * same booking calendar shared by the front desk, the phone desk and the customer app.
 */
public final class BookingSystem {
    private final Map<String, Integer> remaining = new HashMap<>();
    private int nextId = 1;

    private BookingSystem() { }

    private static final class Holder {
        private static final BookingSystem INSTANCE = new BookingSystem();
    }

    public static BookingSystem getInstance() { return Holder.INSTANCE; }

    public synchronized void openSlot(String serviceType, String timeSlot, int capacity) {
        remaining.put(key(serviceType, timeSlot), capacity);
    }

    public synchronized Confirmation book(String customer, String serviceType, String timeSlot) {
        String key = key(serviceType, timeSlot);
        int left = remaining.getOrDefault(key, 0);
        if (left <= 0) {
            throw new BookingConflictException("No availability for " + key);
        }
        remaining.put(key, left - 1);
        return new Confirmation("TB-" + nextId++, customer, serviceType, timeSlot);
    }

    public synchronized void cancel(Confirmation confirmation) {
        remaining.merge(key(confirmation.service(), confirmation.slot()), 1, Integer::sum);
    }

    private static String key(String serviceType, String timeSlot) {
        return serviceType + " @ " + timeSlot;
    }
}
