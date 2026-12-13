package com.tidebreaker;

import com.tidebreaker.architecture.clientserver.BookingClient;
import com.tidebreaker.architecture.clientserver.InMemoryBookingServer;
import com.tidebreaker.architecture.event.DomainEvent;
import com.tidebreaker.architecture.event.EventBus;
import com.tidebreaker.architecture.mvc.BookingController;
import com.tidebreaker.booking.BookingActivityLog;
import com.tidebreaker.booking.BookingConflictException;
import com.tidebreaker.booking.BookingEvent;
import com.tidebreaker.booking.BookingFixtures;
import com.tidebreaker.booking.BookingObserver;
import com.tidebreaker.booking.BookingSystem;
import com.tidebreaker.booking.Confirmation;
import com.tidebreaker.frontdesk.BookingSummary;
import com.tidebreaker.frontdesk.FrontDesk;
import com.tidebreaker.gear.SkillLevel;
import com.tidebreaker.inventory.EquipmentInventory;
import com.tidebreaker.inventory.EquipmentStatus;
import com.tidebreaker.inventory.InventoryFixtures;
import com.tidebreaker.messaging.MessageLibrary;
import com.tidebreaker.notifications.Contact;
import com.tidebreaker.rental.BoardRental;
import com.tidebreaker.rental.PricingTier;
import com.tidebreaker.rental.RentalOrderBuilder;
import com.tidebreaker.rental.RentalPackages;
import com.tidebreaker.weather.CachedConditions;
import com.tidebreaker.weather.MarineForecastConditions;
import com.tidebreaker.weather.marineapi.MarineForecastClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BookingLifecycleTest {
    private static final String NORTH = "North Beach";
    private static final String SOUTH = "South Point";
    private static final String TIME = "Sat 09:00";
    private static final String CALM = "WVHT=3.0ft;WSPD=9kt";
    private static final String ROUGH = "WVHT=5.5ft;WSPD=16kt";
    private final EquipmentInventory inventory = InventoryFixtures.emptyInventory();
    private final BookingSystem bookings = BookingFixtures.emptyCalendar(inventory);
    private final MarineForecastClient marine = new MarineForecastClient();
    private final CachedConditions conditions =
            new CachedConditions(new MarineForecastConditions(marine), Duration.ofHours(1));
    private final MessageLibrary messages = MessageLibrary.withStandardTemplates();
    private final List<String> notices = new ArrayList<>();
    private final FrontDesk northDesk = new FrontDesk(NORTH, conditions, messages, bookings);

    @Test
    void failedRequestsLeaveTheSlotAndFleetIntactAndPublishNoSuccess() {
        String service = "Capacity and safety regression";
        Contact customer = contact("Alex");
        BookingActivityLog activity = new BookingActivityLog();
        List<Confirmation> displayed = new ArrayList<>();
        BookingObserver failingObserver = event -> {
            if (event.bookingId() != null) {
                throw new IllegalStateException("Booking dashboard unavailable");
            }
        };
        bookings.addObserver(failingObserver);
        bookings.addObserver(activity);
        try {
            BookingClient client = new BookingClient(new InMemoryBookingServer(northDesk));
            BookingController controller = new BookingController(client, displayed::add);
            client.openSlot(service, TIME, 1);
            registerBoard("beginner-board", SkillLevel.BEGINNER);
            assertThrows(BookingConflictException.class,
                    () -> controller.bookLesson(customer, SkillLevel.ADVANCED, service, TIME));
            assertTrue(inventory.isAvailable("beginner-board"));

            registerBoard("test-safety-board", SkillLevel.ADVANCED);
            marine.publishObservation("NB-042", "WVHT=12ft;WSPD=23kt");
            conditions.invalidate(NORTH);
            assertThrows(BookingConflictException.class,
                    () -> controller.bookLesson(customer, SkillLevel.ADVANCED, service, TIME));
            marine.publishObservation("NB-042", "WVHT=3.0ft");
            conditions.invalidate(NORTH);
            assertThrows(IllegalArgumentException.class,
                    () -> controller.bookLesson(customer, SkillLevel.ADVANCED, service, TIME));
            assertTrue(inventory.isAvailable("test-safety-board"));
            assertEquals(List.of(BookingEvent.BookingEventType.SLOT_OPENED),
                    activity.entries().stream().map(BookingEvent::type).toList());
            assertTrue(notices.isEmpty());
            assertTrue(displayed.isEmpty());

            marine.publishObservation("NB-042", CALM);
            conditions.refreshReport(NORTH);
            BookingSummary booked = controller.bookLesson(customer, SkillLevel.ADVANCED, service, TIME);
            assertEquals("test-safety-board", booked.boardId());
            assertEquals(inventory.describeBoard(booked.boardId()), booked.rentalOrder().board());
            assertEquals(EquipmentStatus.RENTED, inventory.statusOf(booked.boardId()));
            assertEquals(List.of(booked.confirmation()), displayed);
            assertEquals(1, notices.size());
            registerBoard("spare-advanced-board", SkillLevel.ADVANCED);
            client.openSlot(service, TIME, 3);
            assertThrows(BookingConflictException.class,
                    () -> controller.bookLesson(customer, SkillLevel.ADVANCED, service, TIME));
            assertTrue(inventory.isAvailable("spare-advanced-board"));
            assertEquals(List.of(BookingEvent.BookingEventType.SLOT_OPENED, BookingEvent.BookingEventType.BOOKED),
                    activity.entries().stream().map(BookingEvent::type).toList());
            assertEquals(1, notices.size());
            assertTrue(bookings.cancel(booked.confirmation()));
            assertTrue(inventory.isAvailable(booked.boardId()));
            assertFalse(bookings.cancel(booked.confirmation()));
            BookingSummary replacement = controller.bookLesson(customer, SkillLevel.ADVANCED, service, TIME);
            assertEquals(booked.boardId(), replacement.boardId());
            assertTrue(northDesk.returnBoard(replacement, true));
            assertEquals(List.of(
                            new BookingEvent(BookingEvent.BookingEventType.BOOKED, service, TIME, customer.name(),
                                    booked.confirmation().id()),
                            new BookingEvent(BookingEvent.BookingEventType.CANCELLED, service, TIME, customer.name(),
                                    booked.confirmation().id()),
                            new BookingEvent(BookingEvent.BookingEventType.BOOKED, service, TIME, customer.name(),
                                    replacement.confirmation().id()),
                            new BookingEvent(BookingEvent.BookingEventType.COMPLETED, service, TIME, customer.name(),
                                    replacement.confirmation().id())),
                    activity.entries().subList(1, activity.entries().size()));
            assertTrue(inventory.isAvailable(replacement.boardId()));
        } finally {
            bookings.removeObserver(activity);
            bookings.removeObserver(failingObserver);
        }
    }

    @Test
    void invalidAndRepeatedCancellationCannotAlterCapacityOrReleaseAnotherRental() {
        String service = "Cancellation regression";
        registerBoard("test-cancellation-board", SkillLevel.BEGINNER);
        registerBoard("spare-beginner-board", SkillLevel.BEGINNER);
        assertThrows(IllegalArgumentException.class, () -> northDesk.openSlot(service, TIME, 0));
        assertThrows(IllegalArgumentException.class, () -> northDesk.openSlot(service, TIME, -1));
        northDesk.openSlot(service, TIME, 1);
        assertThrows(BookingConflictException.class, () -> bookings.book("Bypass attempt", service, TIME));
        BookingSummary first = northDesk.bookLesson(contact("Alex"), SkillLevel.BEGINNER, service, TIME);
        Confirmation confirmation = first.confirmation();
        assertFalse(bookings.cancel(new Confirmation("unknown", "Alex", "Nonexistent service", TIME)));
        assertThrows(BookingConflictException.class, () -> bookings.book("Alex", "Nonexistent service", TIME));
        assertFalse(bookings.cancel(new Confirmation(confirmation.id(), "Someone else", service, TIME)));
        assertFalse(bookings.cancel(null));
        assertEquals(EquipmentStatus.RENTED, inventory.statusOf(first.boardId()));
        assertThrows(BookingConflictException.class,
                () -> northDesk.bookLesson(contact("Kai"), SkillLevel.BEGINNER, service, TIME));
        assertTrue(inventory.isAvailable("spare-beginner-board"));
        assertTrue(bookings.cancel(confirmation));
        assertTrue(inventory.isAvailable(first.boardId()));
        BookingSummary second = northDesk.bookLesson(contact("Sam"), SkillLevel.BEGINNER, service, TIME);
        assertEquals(first.boardId(), second.boardId());
        assertFalse(bookings.cancel(confirmation));
        assertFalse(northDesk.returnBoard(first, false));
        assertEquals(EquipmentStatus.RENTED, inventory.statusOf(second.boardId()));
        assertThrows(BookingConflictException.class,
                () -> northDesk.bookLesson(contact("Kai"), SkillLevel.BEGINNER, service, TIME));
        assertTrue(inventory.isAvailable("spare-beginner-board"));
        assertTrue(northDesk.returnBoard(second, false));
        assertEquals(EquipmentStatus.NEEDS_REPAIR, inventory.statusOf(second.boardId()));
        assertFalse(northDesk.returnBoard(second, true));
        assertFalse(bookings.cancel(second.confirmation()));
        assertFalse(northDesk.activeBookings().contains(second));
        assertThrows(BookingConflictException.class,
                () -> northDesk.bookLesson(contact("Kai"), SkillLevel.BEGINNER, service, TIME));
    }

    @Test
    void weatherEventRefreshesForecastAndCancelsOnlyUnsafeActiveBookingsAtTheAffectedBeach() {
        marine.publishObservation("SP-017", CALM);
        registerBoard("test-weather-beginner-1", SkillLevel.BEGINNER);
        registerBoard("test-weather-beginner-2", SkillLevel.BEGINNER);
        registerBoard("test-weather-beginner-3", SkillLevel.BEGINNER);
        registerBoard("test-weather-advanced", SkillLevel.ADVANCED);
        FrontDesk otherNorthDesk = new FrontDesk(NORTH, conditions, messages, bookings);
        FrontDesk southDesk = new FrontDesk(SOUTH, conditions, messages, bookings);
        EventBus weatherEvents = new EventBus();
        weatherEvents.subscribe(DomainEvent.WEATHER_CHANGED, event -> {
            if (NORTH.equals(event.detail())) {
                throw new IllegalStateException("Weather log failed");
            }
        });
        TidebreakerApp.subscribeWeatherReview(weatherEvents, NORTH, otherNorthDesk);
        BookingSummary beginner = book(northDesk, "North beginner", SkillLevel.BEGINNER);
        BookingSummary advanced = book(northDesk, "North advanced", SkillLevel.ADVANCED);
        BookingSummary completed = book(northDesk, "North completed", SkillLevel.BEGINNER);
        BookingSummary elsewhere = book(southDesk, "South beginner", SkillLevel.BEGINNER);
        assertTrue(northDesk.returnBoard(completed, true));
        notices.clear();

        marine.publishObservation("NB-042", ROUGH);
        weatherEvents.publish(DomainEvent.weatherChanged("lifeguard", SOUTH));
        assertTrue(conditions.currentReport(NORTH).isSafeFor(SkillLevel.BEGINNER));
        assertTrue(northDesk.activeBookings().contains(beginner));
        assertTrue(notices.isEmpty());
        DomainEvent change = DomainEvent.weatherChanged("lifeguard", NORTH);
        marine.publishObservation("NB-042", "WVHT=5.5ft");
        IllegalStateException failure = assertThrows(IllegalStateException.class, () -> weatherEvents.publish(change));
        assertEquals("Weather log failed", failure.getMessage());
        assertEquals(1, failure.getSuppressed().length);
        assertInstanceOf(IllegalArgumentException.class, failure.getSuppressed()[0]);
        assertTrue(northDesk.activeBookings().contains(beginner));
        assertEquals(EquipmentStatus.RENTED, inventory.statusOf(beginner.boardId()));
        assertTrue(notices.isEmpty());

        marine.publishObservation("NB-042", ROUGH);
        failure = assertThrows(IllegalStateException.class, () -> weatherEvents.publish(change));
        assertEquals(0, failure.getSuppressed().length);
        assertFalse(conditions.currentReport(NORTH).isSafeFor(SkillLevel.BEGINNER));
        assertEquals(List.of(advanced), northDesk.activeBookings());
        assertEquals(List.of(elsewhere), southDesk.activeBookings());
        assertTrue(inventory.isAvailable(beginner.boardId()));
        assertEquals(EquipmentStatus.RENTED, inventory.statusOf(advanced.boardId()));
        assertEquals(EquipmentStatus.RENTED, inventory.statusOf(elsewhere.boardId()));
        assertEquals(1, notices.size());
        assertTrue(notices.get(0).contains(beginner.confirmation().id()));
        assertThrows(IllegalStateException.class, () -> weatherEvents.publish(change));
        assertEquals(1, notices.size());
        assertThrows(BookingConflictException.class,
                () -> northDesk.bookLesson(contact("Alex"), SkillLevel.BEGINNER, "North beginner", TIME));

        BoardRental nextRental = RentalPackages.rentBoard(inventory, beginner.boardId(),
                new RentalOrderBuilder("Walk-in", PricingTier.HOURLY));
        assertFalse(northDesk.returnBoard(beginner, false));
        assertTrue(nextRental.returnBoard(true));
        marine.publishObservation("NB-042", CALM);
        assertTrue(otherNorthDesk.weatherCheck().isEmpty());
        BookingSummary replacement = northDesk.bookLesson(contact("Alex"), SkillLevel.BEGINNER, "North beginner", TIME);
        assertTrue(bookings.cancel(replacement.confirmation()));
        assertTrue(northDesk.returnBoard(advanced, true));
        assertTrue(southDesk.returnBoard(elsewhere, true));
    }

    private Contact contact(String name) {
        return new Contact(name, null, null, (contact, subject, body) -> notices.add(body));
    }

    private BookingSummary book(FrontDesk desk, String service, SkillLevel level) {
        desk.openSlot(service, TIME, 1);
        return desk.bookLesson(contact(service), level, service, TIME);
    }

    private void registerBoard(String id, SkillLevel level) {
        inventory.registerBoard(id, InventoryFixtures.boardModel(level));
    }
}
