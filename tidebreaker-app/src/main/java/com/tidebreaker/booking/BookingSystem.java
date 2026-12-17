package com.tidebreaker.booking;

import com.tidebreaker.gear.SkillLevel;
import com.tidebreaker.inventory.EquipmentInventory;
import com.tidebreaker.notifications.Contact;
import com.tidebreaker.rental.BoardRental;
import com.tidebreaker.rental.RentalOrder;
import com.tidebreaker.rental.RentalPackages;
import com.tidebreaker.weather.ConditionsService;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Shared calendar and booking lifecycle for the front desk, phone desk and customer app.
 */

/**
 * Design pattern: Observer.
 * Purpose: BookingSystem notifies registered observers when the shared booking calendar changes.
 * Usage: Publish a BookingEvent instead of calling observers as concrete dependencies.
 */
public final class BookingSystem {
    private static final System.Logger LOG = System.getLogger(BookingSystem.class.getName());
    private record Slot(String service, String time) { }
    private enum Status { ACTIVE, CANCELLED, COMPLETED }

    private static final class Availability {
        final boolean lesson;
        int remaining;

        Availability(int capacity, boolean lesson) {
            this.remaining = capacity;
            this.lesson = lesson;
        }
    }

    public record Lesson(Confirmation confirmation, String beach, Contact customer, SkillLevel level,
                         String boardId, RentalOrder rentalOrder) { }

    private static final class Booking {
        final Confirmation confirmation;
        final Lesson lesson;
        final BoardRental rental;
        Status status = Status.ACTIVE;

        Booking(Confirmation confirmation, Lesson lesson, BoardRental rental) {
            this.confirmation = confirmation;
            this.lesson = lesson;
            this.rental = rental;
        }
    }

    private final Map<Slot, Availability> slots = new HashMap<>();
    private final Map<String, Booking> records = new LinkedHashMap<>();
    private final List<BookingObserver> observers = new CopyOnWriteArrayList<>();
    private final EquipmentInventory inventory;
    private int nextId = 1;

    BookingSystem(EquipmentInventory inventory) {
        this.inventory = Objects.requireNonNull(inventory);
    }

    private static final class Holder {
        private static final BookingSystem INSTANCE = new BookingSystem(EquipmentInventory.getInstance());
    }

    public static BookingSystem getInstance() { return Holder.INSTANCE; }

    /** Places still free in a slot; 0 for an unknown slot. */
    public synchronized int remainingPlaces(String service, String time) {
        Availability availability = slots.get(slot(service, time));
        return availability == null ? 0 : availability.remaining;
    }

    public void addObserver(BookingObserver observer) {
        observers.add(Objects.requireNonNull(observer));
    }

    public void removeObserver(BookingObserver observer) {
        observers.remove(observer);
    }

    public synchronized void openSlot(String serviceType, String timeSlot, int capacity) {
        openSlot(serviceType, timeSlot, capacity, false);
    }

    public synchronized void openLessonSlot(String serviceType, String timeSlot, int capacity) {
        openSlot(serviceType, timeSlot, capacity, true);
    }

    private void openSlot(String serviceType, String timeSlot, int capacity, boolean lesson) {
        Slot slot = slot(serviceType, timeSlot);
        if (capacity <= 0) {
            throw new IllegalArgumentException("Slot capacity must be positive");
        }
        Availability existing = slots.putIfAbsent(slot, new Availability(capacity, lesson));
        if (existing == null) {
            publish(new BookingEvent(BookingEvent.BookingEventType.SLOT_OPENED, serviceType, timeSlot, null));
        } else if (existing.lesson != lesson) {
            throw new IllegalArgumentException("Slot already exists for a different booking type");
        }
    }

    /** Reserves calendar-only services that have no equipment or weather requirements. */
    public synchronized Confirmation book(String customer, String serviceType, String timeSlot) {
        requireText(customer, "Customer");
        Availability availability = availableSlot(serviceType, timeSlot, false);
        Confirmation confirmation = new Confirmation("TB-" + nextId++, customer, serviceType, timeSlot);
        recordBooking(availability, new Booking(confirmation, null, null));
        return confirmation;
    }

    public synchronized Lesson bookLesson(Contact customer, SkillLevel level, String serviceType, String timeSlot,
                                         String beach, ConditionsService conditions) {
        return bookLessonWithPolicy(customer, level, serviceType, timeSlot, beach, Objects.requireNonNull(conditions));
    }

    /** Reserves a future session whose conditions will be reviewed separately. */
    public synchronized Lesson reserveLesson(Contact customer, SkillLevel level, String serviceType, String timeSlot,
                                             String beach) {
        return bookLessonWithPolicy(customer, level, serviceType, timeSlot, beach, null);
    }

    private Lesson bookLessonWithPolicy(Contact customer, SkillLevel level, String serviceType, String timeSlot,
                                        String beach, ConditionsService requiredConditions) {
        requireText(customer.name(), "Customer");
        requireText(beach, "Beach");
        Objects.requireNonNull(customer.preferredChannel(), "Customer delivery channel is required");
        Objects.requireNonNull(level, "Skill level is required");
        Availability availability = availableSlot(serviceType, timeSlot, true);
        if (requiredConditions != null && !requiredConditions.currentReport(beach).isSafeFor(level)) {
            throw new BookingConflictException("Unsafe conditions for " + level + " at " + beach);
        }
        BoardRental rental = RentalPackages.rentLessonKit(inventory, customer.name(), level);
        if (rental == null) {
            throw new BookingConflictException("No available board for " + level);
        }
        Confirmation confirmation = new Confirmation("TB-" + nextId++, customer.name(), serviceType, timeSlot);
        Lesson lesson = new Lesson(confirmation, beach, customer, level, rental.boardId(), rental.order());
        recordBooking(availability, new Booking(confirmation, lesson, rental));
        return lesson;
    }

    public synchronized boolean cancel(Confirmation confirmation) {
        return close(confirmation, Status.CANCELLED, true);
    }

    /** Completes service and returns its equipment. The served slot remains used. */
    public synchronized boolean complete(Confirmation confirmation, boolean conditionOk) {
        return close(confirmation, Status.COMPLETED, conditionOk);
    }

    public synchronized List<Lesson> activeLessons(String beach) {
        return records.values().stream()
                .filter(booking -> booking.status == Status.ACTIVE && booking.lesson != null)
                .map(booking -> booking.lesson)
                .filter(lesson -> lesson.beach().equals(beach))
                .toList();
    }

    private boolean close(Confirmation confirmation, Status status, boolean conditionOk) {
        Booking booking = confirmation == null ? null : records.get(confirmation.id());
        if (booking == null || booking.status != Status.ACTIVE || !booking.confirmation.equals(confirmation)) {
            return false;
        }
        booking.status = status;
        if (booking.rental != null) {
            booking.rental.returnBoard(conditionOk);
        }
        if (status == Status.CANCELLED) {
            Slot slot = new Slot(confirmation.service(), confirmation.slot());
            slots.get(slot).remaining++;
            publish(BookingEvent.BookingEventType.CANCELLED, confirmation);
        } else {
            publish(BookingEvent.BookingEventType.COMPLETED, confirmation);
        }
        return true;
    }

    private Availability availableSlot(String service, String time, boolean lesson) {
        Availability availability = slots.get(slot(service, time));
        if (availability == null || availability.remaining == 0 || availability.lesson != lesson) {
            throw new BookingConflictException("No availability for " + service + " @ " + time);
        }
        return availability;
    }

    private void recordBooking(Availability availability, Booking booking) {
        availability.remaining--;
        records.put(booking.confirmation.id(), booking);
        publish(BookingEvent.BookingEventType.BOOKED, booking.confirmation);
    }

    private void publish(BookingEvent.BookingEventType type, Confirmation confirmation) {
        publish(new BookingEvent(type, confirmation.service(), confirmation.slot(), confirmation.customer(),
                confirmation.id()));
    }

    private void publish(BookingEvent event) {
        for (BookingObserver observer : observers) {
            try {
                observer.bookingChanged(event);
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.WARNING, "Booking observer failed for " + event.type()
                        + " at " + event.slot(), e);
            }
        }
    }

    private static Slot slot(String service, String time) {
        requireText(service, "Service");
        requireText(time, "Time slot");
        return new Slot(service, time);
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
    }
}
