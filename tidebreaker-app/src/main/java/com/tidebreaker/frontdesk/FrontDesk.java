package com.tidebreaker.frontdesk;

import com.tidebreaker.booking.BookingSystem;
import com.tidebreaker.gear.SkillLevel;
import com.tidebreaker.messaging.MessageLibrary;
import com.tidebreaker.notifications.BookingNotice;
import com.tidebreaker.notifications.Contact;
import com.tidebreaker.notifications.WeatherAlert;
import com.tidebreaker.weather.ConditionsService;
import com.tidebreaker.weather.SurfReport;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * One simple entry point for desk staff. Booking a lesson touches the calendar, gear,
 * rentals, inventory, forecast and customer messages; staff only call bookLesson().
 */

/**
 * Design pattern: Facade.
 * Purpose: FrontDesk provides a simple interface over booking, inventory, weather, rental, and notification workflows.
 * Usage: Use FrontDesk operations for normal booking flows instead of coordinating every subsystem directly.
 */
public final class FrontDesk {
    public record WeatherReview(SurfReport report, List<BookingSummary> cancelled) {
        public WeatherReview {
            cancelled = List.copyOf(cancelled);
        }
    }

    private static final System.Logger LOG = System.getLogger(FrontDesk.class.getName());
    private final String beach;
    private final ConditionsService conditions;
    private final MessageLibrary messages;
    private final BookingSystem bookings;

    public FrontDesk(String beach, ConditionsService conditions, MessageLibrary messages) {
        this(beach, conditions, messages, BookingSystem.getInstance());
    }

    public FrontDesk(String beach, ConditionsService conditions, MessageLibrary messages, BookingSystem bookings) {
        if (beach == null || beach.isBlank()) {
            throw new IllegalArgumentException("Beach is required");
        }
        this.beach = beach;
        this.conditions = Objects.requireNonNull(conditions);
        this.messages = Objects.requireNonNull(messages);
        this.bookings = Objects.requireNonNull(bookings);
    }

    public void openSlot(String service, String slot, int capacity) {
        bookings.openLessonSlot(service, slot, capacity);
    }

    /** Books the slot, rents a matching kit, assigns a board and notifies the customer. */
    public BookingSummary bookLesson(Contact customer, SkillLevel level, String service, String slot) {
        return notifyCustomer(bookings.bookLesson(customer, level, service, slot, beach, conditions));
    }

    /** Reserves a scheduled lesson before its surf conditions are reviewed. */
    public BookingSummary reserveLesson(Contact customer, SkillLevel level, String service, String slot) {
        return notifyCustomer(bookings.reserveLesson(customer, level, service, slot, beach));
    }

    private BookingSummary notifyCustomer(BookingSystem.Lesson lesson) {
        BookingSummary booking = summary(lesson);
        Contact customer = lesson.customer();
        try {
            new BookingNotice(booking.confirmation(), messages, customer.preferredChannel()).sendTo(customer);
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "Could not send confirmation " + booking.confirmation().id(), e);
        }
        return booking;
    }

    /** Cancels every booking that is no longer safe, frees its slot and board, and alerts the customer. */
    public List<BookingSummary> weatherCheck() {
        return reviewWeather().cancelled();
    }

    public WeatherReview reviewWeather() {
        SurfReport report = conditions.refreshReport(beach);
        List<BookingSummary> cancelled = new ArrayList<>();
        for (BookingSummary booking : activeBookings()) {
            if (!report.isSafeFor(booking.level()) && bookings.cancel(booking.confirmation())) {
                try {
                    new WeatherAlert(booking.confirmation(), report, messages,
                            booking.customer().preferredChannel()).sendTo(booking.customer());
                } catch (RuntimeException e) {
                    LOG.log(System.Logger.Level.WARNING, "Could not send weather alert for "
                            + booking.confirmation().id(), e);
                }
                cancelled.add(booking);
            }
        }
        return new WeatherReview(report, cancelled);
    }

    public boolean returnBoard(BookingSummary booking, boolean conditionOk) {
        return booking != null && bookings.complete(booking.confirmation(), conditionOk);
    }

    public List<BookingSummary> activeBookings() {
        return bookings.activeLessons(beach).stream().map(FrontDesk::summary).toList();
    }

    private static BookingSummary summary(BookingSystem.Lesson lesson) {
        return new BookingSummary(lesson.customer(), lesson.level(), lesson.confirmation(),
                lesson.boardId(), lesson.rentalOrder());
    }
}
