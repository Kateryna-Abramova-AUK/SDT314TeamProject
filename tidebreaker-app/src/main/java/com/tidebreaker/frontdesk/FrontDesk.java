package com.tidebreaker.frontdesk;

import com.tidebreaker.booking.BookingSystem;
import com.tidebreaker.booking.Confirmation;
import com.tidebreaker.gear.GearKit;
import com.tidebreaker.gear.SkillLevel;
import com.tidebreaker.inventory.EquipmentInventory;
import com.tidebreaker.messaging.MessageLibrary;
import com.tidebreaker.notifications.BookingNotice;
import com.tidebreaker.notifications.Contact;
import com.tidebreaker.notifications.WeatherAlert;
import com.tidebreaker.rental.PricingTier;
import com.tidebreaker.rental.RentalOrder;
import com.tidebreaker.rental.RentalPackages;
import com.tidebreaker.weather.ConditionsService;
import com.tidebreaker.weather.SurfReport;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * One simple entry point for desk staff. Booking a lesson touches the calendar, gear,
 * rentals, inventory, forecast and customer messages; staff only call bookLesson().
 */
public final class FrontDesk {
    private final String beach;
    private final ConditionsService conditions;
    private final MessageLibrary messages;
    private final BookingSystem bookings = BookingSystem.getInstance();
    private final EquipmentInventory inventory = EquipmentInventory.getInstance();
    private final List<BookingSummary> active = new ArrayList<>();

    public FrontDesk(String beach, ConditionsService conditions, MessageLibrary messages) {
        this.beach = beach;
        this.conditions = conditions;
        this.messages = messages;
    }

    public void openSlot(String service, String slot, int capacity) {
        bookings.openSlot(service, slot, capacity);
    }

    /** Books the slot, rents a matching kit, assigns a board and notifies the customer. */
    public BookingSummary bookLesson(Contact customer, SkillLevel level, String service, String slot) {
        Confirmation confirmation = bookings.book(customer.name(), service, slot);

        // Previous approach: the rental order was built from the gear kit first, then a board was
        //   checked out separately.
        // Issue: the order's board text came from the kit, not from the board the customer received.
        // Fix: check out the board first and put that exact board (ID + model) on the order.
        String boardId = inventory.checkOutBoardFor(level);
        String boardLine = boardId == null ? null : inventory.describeBoard(boardId);
        RentalOrder rental = RentalPackages
                .fromKit(customer.name(), PricingTier.HOURLY, GearKit.forLevel(level), boardLine)
                .addInsurance()
                .build();

        SurfReport report = conditions.currentReport(beach);
        System.out.println(confirmation + " | board " + (boardId == null ? "none free" : boardId)
                + " | rental $" + String.format(Locale.US, "%.2f", rental.total())
                + " | " + (report.isSafeFor(level) ? "conditions OK" : "conditions marginal"));

        new BookingNotice(confirmation, messages, customer.preferredChannel()).sendTo(customer);

        BookingSummary summary = new BookingSummary(customer, level, confirmation, boardId);
        active.add(summary);
        return summary;
    }

    /** Cancels every booking that is no longer safe, frees its slot and board, and alerts the customer. */
    public List<BookingSummary> weatherCheck() {
        SurfReport report = conditions.currentReport(beach);
        System.out.println("Weather check: " + report);
        List<BookingSummary> cancelled = new ArrayList<>();
        for (BookingSummary booking : List.copyOf(active)) {
            if (!report.isSafeFor(booking.level())) {
                bookings.cancel(booking.confirmation());
                if (booking.boardId() != null) {
                    inventory.checkIn(booking.boardId(), true);
                }
                new WeatherAlert(booking.confirmation(), report, messages,
                        booking.customer().preferredChannel()).sendTo(booking.customer());
                active.remove(booking);
                cancelled.add(booking);
            }
        }
        if (cancelled.isEmpty()) {
            System.out.println("All sessions go ahead.");
        }
        return cancelled;
    }

    public void returnBoard(BookingSummary booking, boolean conditionOk) {
        if (booking.boardId() != null) {
            inventory.checkIn(booking.boardId(), conditionOk);
            System.out.println(booking.boardId() + " returned by " + booking.customer().name()
                    + ", status " + inventory.statusOf(booking.boardId()));
        }
        active.remove(booking);
    }

    public List<BookingSummary> activeBookings() { return List.copyOf(active); }
}
