package com.tidebreaker.booking;

import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * same booking calendar shared by the front desk, the phone desk and the customer app.
 */
public final class BookingSystem {
    private final Map<String, Integer> remaining = new HashMap<>();
    private final List<BookingObserver> observers = new CopyOnWriteArrayList<>();
    private int nextId = 1;

    private BookingSystem() { }

    private static final class Holder {
        private static final BookingSystem INSTANCE = new BookingSystem();
    }

    public static BookingSystem getInstance() { return Holder.INSTANCE; }

    public void addObserver(BookingObserver observer) {
        observers.add(observer);
    }

    public void removeObserver(BookingObserver observer) {
        observers.remove(observer);
    }

    public synchronized void openSlot(String serviceType, String timeSlot, int capacity) {
        remaining.put(key(serviceType, timeSlot), capacity);
        publish(new BookingEvent(BookingEvent.BookingEventType.SLOT_OPENED,
                serviceType, timeSlot, null));
    }

    public synchronized Confirmation book(String customer, String serviceType, String timeSlot) {
        String key = key(serviceType, timeSlot);
        int left = remaining.getOrDefault(key, 0);
        if (left <= 0) {
            throw new BookingConflictException("No availability for " + key);
        }
        remaining.put(key, left - 1);
        Confirmation confirmation = new Confirmation("TB-" + nextId++, customer, serviceType, timeSlot);
        publish(new BookingEvent(BookingEvent.BookingEventType.BOOKED,
                serviceType, timeSlot, customer));
        return confirmation;
    }

    public synchronized void cancel(Confirmation confirmation) {
        remaining.merge(key(confirmation.service(), confirmation.slot()), 1, Integer::sum);
        publish(new BookingEvent(BookingEvent.BookingEventType.CANCELLED,
                confirmation.service(), confirmation.slot(), confirmation.customer()));
    }

    private void publish(BookingEvent event) {
        for (BookingObserver observer : observers) {
            observer.bookingChanged(event);
        }
    }

    private static String key(String serviceType, String timeSlot) {
        return serviceType + " @ " + timeSlot;
    }
}
