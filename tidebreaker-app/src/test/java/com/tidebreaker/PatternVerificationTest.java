package com.tidebreaker;

import com.tidebreaker.booking.BookingEvent;
import com.tidebreaker.booking.BookingFixtures;
import com.tidebreaker.booking.BookingObserver;
import com.tidebreaker.booking.BookingSystem;
import com.tidebreaker.booking.Confirmation;
import com.tidebreaker.catalog.CourseBundle;
import com.tidebreaker.catalog.CourseItem;
import com.tidebreaker.catalog.Lesson;
import com.tidebreaker.catalog.PrivateCoaching;
import com.tidebreaker.catalog.VideoAnalysis;
import com.tidebreaker.checkin.AttendeeRegistration;
import com.tidebreaker.checkin.LessonRegistration;
import com.tidebreaker.events.CommunityKitFactory;
import com.tidebreaker.events.CompetitionEvent;
import com.tidebreaker.events.CompetitionKitFactory;
import com.tidebreaker.events.EventDesk;
import com.tidebreaker.events.EventKitFactory;
import com.tidebreaker.events.ScoringSystem;
import com.tidebreaker.gear.GearKit;
import com.tidebreaker.gear.SkillLevel;
import com.tidebreaker.inventory.BoardModel;
import com.tidebreaker.inventory.BoardModelCatalog;
import com.tidebreaker.inventory.EquipmentInventory;
import com.tidebreaker.inventory.InventoryFixtures;
import com.tidebreaker.lessons.LessonPlan;
import com.tidebreaker.lessons.LessonPlanRegistry;
import com.tidebreaker.messaging.MessageLibrary;
import com.tidebreaker.messaging.MessageTemplate;
import com.tidebreaker.notifications.BookingNotice;
import com.tidebreaker.notifications.Contact;
import com.tidebreaker.notifications.DeliveryChannel;
import com.tidebreaker.notifications.Notification;
import com.tidebreaker.notifications.WeatherAlert;
import com.tidebreaker.rental.OffPeakRentalPricing;
import com.tidebreaker.rental.PricingTier;
import com.tidebreaker.rental.RentalOrderBuilder;
import com.tidebreaker.staff.AssistantOnboarding;
import com.tidebreaker.staff.InstructorOnboarding;
import com.tidebreaker.staff.LifeguardOnboarding;
import com.tidebreaker.staff.StaffMember;
import com.tidebreaker.staff.StaffOnboarding;
import com.tidebreaker.weather.CachedConditions;
import com.tidebreaker.weather.ConditionsService;
import com.tidebreaker.weather.MarineForecastConditions;
import com.tidebreaker.weather.SurfReport;
import com.tidebreaker.weather.marineapi.MarineForecastClient;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * One test per GoF pattern implementation. Each test checks the property that separates the
 * pattern from its simpler look-alike (e.g. Prototype vs. sharing one mutable object,
 * Flyweight vs. plain caching, Composite vs. a flat list).
 */
class PatternVerificationTest {

    // ---------------------------------------------------------------- Creational

    @Test
    void singletonsAreSharedByEveryCaller() {
        assertSame(BookingSystem.getInstance(), BookingSystem.getInstance());
        assertSame(EquipmentInventory.getInstance(), EquipmentInventory.getInstance());
    }

    @Test
    void staffFactoryMethodLetsEachSubclassChooseTheProduct() {
        StaffOnboarding[] creators = {
                new InstructorOnboarding("ISA Level 2"), new LifeguardOnboarding("Ocean Rescue"),
                new AssistantOnboarding()};
        String[] expectedRoles = {"Instructor", "Lifeguard", "Assistant Instructor"};
        String[] expectedPrefixes = {"INS-", "LFG-", "AST-"};
        for (int i = 0; i < creators.length; i++) {
            StaffMember member = quietly(creators[i], "PV Staff " + i);
            assertTrue(member.describe().contains(expectedRoles[i]), member.describe());
            assertTrue(member.describe().startsWith(expectedPrefixes[i]), member.describe());
        }
    }

    @Test
    void checkInFactoryMethodRunsTheSharedWorkflowForTheSubclassProduct() {
        AttendeeRegistration lessons = new LessonRegistration();
        String out = captureOut(() -> lessons.register("PV Anna", "Leo").checkIn());
        assertTrue(out.contains("Registered PV Anna (registration #1)"), out);
        assertTrue(out.contains("lesson attendance marked (instructor Leo)"), out);
    }

    @Test
    void gearAbstractFactoryProducesMatchingFamilies() {
        GearKit beginner = GearKit.forLevel(SkillLevel.BEGINNER);
        GearKit advanced = GearKit.forLevel(SkillLevel.ADVANCED);
        assertTrue(beginner.wetsuit().describe().contains("4/3"));
        assertTrue(beginner.leash().describe().contains("coiled"));
        assertTrue(advanced.wetsuit().describe().contains("3/2"));
        assertTrue(advanced.leash().describe().contains("straight"));
    }

    @Test
    void eventAbstractFactoryProductsWorkTogetherOnlyWithinTheirFamily() {
        EventKitFactory competition = new CompetitionKitFactory();
        ScoringSystem heatScoring = competition.createScoringSystem();
        heatScoring.record("Jonas", 6.0);
        heatScoring.record("Jonas", 8.5);                     // best ride counts
        String board = captureOut(() -> competition.createResultsBoard().publish());
        assertTrue(board.contains("Jonas - 8.5 pts"), board);
        assertThrows(IllegalArgumentException.class, () -> heatScoring.record("Jonas", 11));

        EventKitFactory community = new CommunityKitFactory();
        ScoringSystem hours = community.createScoringSystem();
        hours.record("Ben", 2.5);
        hours.record("Ben", 1.0);                             // volunteer hours add up
        String thanks = captureOut(() -> community.createResultsBoard().publish());
        assertTrue(thanks.contains("Ben - 3.5 volunteer hours"), thanks);
        assertFalse(thanks.contains("Jonas"), "families must not share results");
    }

    @Test
    void competitionsHaveSeparateLeaderboardsWhenTheFactoryIsReused() {
        EventKitFactory competitions = new CompetitionKitFactory();
        String first = captureOut(() -> EventDesk.run("Summer Open", competitions,
                new String[] {"Anna", "Jonas"}, new double[] {9, 8}));
        String second = captureOut(() -> EventDesk.run("Autumn Open", competitions,
                new String[] {"Jonas", "Maya"}, new double[] {6, 7}));

        assertTrue(first.contains("Anna - 9.0 pts"), first);
        assertTrue(first.contains("Jonas - 8.0 pts"), first);
        assertFalse(second.contains("Anna"), second);
        assertTrue(second.contains("Jonas - 6.0 pts"), second);
        assertTrue(second.contains("Maya - 7.0 pts"), second);
    }

    @Test
    void rentalBuilderValidatesTheFinishedOrder() {
        assertThrows(IllegalStateException.class,
                () -> new RentalOrderBuilder("PV", PricingTier.HOURLY).addInsurance().build());
        assertThrows(IllegalStateException.class,
                () -> new RentalOrderBuilder("PV", PricingTier.HOURLY).addWetsuit("M").addRoofRack().build());
        assertEquals(15 + 5 + 12, new RentalOrderBuilder("PV", PricingTier.HOURLY)
                .addWetsuit("M").addLeash("9 ft").addInsurance().build().total());
    }

    @Test
    void competitionBuilderEnforcesRequiredPartsAndProducesImmutableEvents() {
        assertThrows(IllegalStateException.class, () -> CompetitionEvent
                .builder("PV Night", java.time.LocalDate.of(2027, 8, 1), "North Beach")
                .addJudge("Dana").addJudge("Omar").addJudge("Eli").build());          // no permit
        CompetitionEvent.Builder builder = CompetitionEvent
                .builder("PV Open", java.time.LocalDate.of(2027, 7, 17), "North Beach")
                .permit("P-1").addJudge("Dana").addJudge("Omar").addJudge("Eli");
        CompetitionEvent event = builder.build();
        builder.addJudge("Late judge");                                               // builder reused
        assertFalse(event.toString().contains("Late judge"), "built event must not change");
    }

    @Test
    void lessonPlanPrototypeCopiesDoNotShareMutableState() {
        LessonPlan master = new LessonPlan("PV Master", "BEGINNER", 1).addDrill("Pop-up");
        LessonPlanRegistry registry = new LessonPlanRegistry();
        registry.register("pv", master);
        master.addDrill("Edited after registering");                 // must not leak into the registry

        LessonPlan july = registry.create("pv").addDrill("July only").addSafetyCheck("July check");
        LessonPlan august = registry.create("pv");

        assertNotSame(july, august);
        assertFalse(august.toString().contains("July only"));
        assertFalse(august.toString().contains("July check"));
        assertFalse(august.toString().contains("Edited after registering"));
        assertTrue(july.toString().contains("Pop-up"), "copy keeps the template's content");
    }

    @Test
    void messageTemplatePrototypeClonesDoNotShareLines() {
        MessageLibrary library = MessageLibrary.withStandardTemplates();
        MessageTemplate personalised = library.create(MessageLibrary.BOOKING_CONFIRMED)
                .addLine("Only for Anna");
        MessageTemplate fresh = library.create(MessageLibrary.BOOKING_CONFIRMED);
        Map<String, String> values = Map.of("name", "Ben", "service", "Lesson", "slot", "Sat");

        assertNotSame(personalised, fresh);
        assertFalse(fresh.renderBody(values).contains("Only for Anna"));
        assertTrue(personalised.renderBody(values).contains("Only for Anna"));
    }

    // ---------------------------------------------------------------- Structural

    @Test
    void adapterTranslatesTheProviderFeedIntoTheSchoolsInterface() {
        MarineForecastClient provider = new MarineForecastClient();
        ConditionsService conditions = new MarineForecastConditions(provider);
        SurfReport report = quietly(() -> conditions.currentReport("North Beach"));   // station NB-042
        assertEquals(3.0 * 0.3048, report.waveHeightMeters(), 1e-9);                   // feet -> metres
        assertEquals(9 * 1.852, report.windKmh(), 1e-9);                               // knots -> km/h
        assertThrows(IllegalArgumentException.class, () -> conditions.currentReport("Nowhere"));
    }

    @Test
    void bridgeCombinesAnyNotificationWithAnyChannel() {
        List<String> delivered = new ArrayList<>();
        DeliveryChannel recorder = (to, subject, body) -> delivered.add(to.name() + "|" + subject);
        Contact anna = new Contact("Anna", "a@example.com", "+1", recorder);
        Confirmation booking = new Confirmation("TB-PV", "Anna", "Beginner lesson", "Sat 09:00");
        MessageLibrary messages = MessageLibrary.withStandardTemplates();

        List<Notification> notices = List.of(
                new BookingNotice(booking, messages, recorder),
                new WeatherAlert(booking, new SurfReport("North Beach", 2, 30), messages, recorder));
        notices.forEach(n -> n.sendTo(anna));

        assertEquals(List.of("Anna|You're booked for Beginner lesson",
                "Anna|URGENT - Change of plans for Beginner lesson"), delivered);
    }

    @Test
    void compositeTreatsLessonsAndNestedBundlesUniformly() {
        CourseBundle camp = new CourseBundle("Camp", 10)
                .add(new Lesson("A", 2, 50)).add(new Lesson("B", 2, 50));
        CourseItem weekend = new CourseBundle("Weekend", 50).add(camp).add(new Lesson("Yoga", 1, 20));

        assertEquals(5, weekend.hours());
        assertEquals((90 + 20) * 0.5, weekend.price(), 1e-9);    // nested discount applied first
        assertTrue(weekend.outline("").contains("        - A (2 h)"), "leaf is two levels deep");
    }

    @Test
    void decoratorsStackAtRuntimeAroundAnyCourseItem() {
        CourseItem lesson = new Lesson("Lesson", 2, 45);
        CourseItem both = new VideoAnalysis(new PrivateCoaching(lesson, 2));
        assertEquals(45 + 120 + 40, both.price(), 1e-9);
        assertEquals(2 + 2, both.hours());
        assertEquals("Lesson + 2 x 1-on-1 coaching + video analysis", both.name());
        assertEquals(45, lesson.price(), 1e-9, "the wrapped object is unchanged");
    }

    @Test
    void flyweightSharesIntrinsicStateAndKeepsExtrinsicStateOutside() {
        BoardModel model = BoardModelCatalog.model("PV Model", 7.0, 50, "foam", SkillLevel.BEGINNER);
        assertSame(model, BoardModelCatalog.model("PV Model", 7.0, 50, "foam", SkillLevel.BEGINNER));
        assertThrows(IllegalArgumentException.class,
                () -> BoardModelCatalog.model("PV Model", 7.5, 50, "foam", SkillLevel.BEGINNER));

        EquipmentInventory inventory = InventoryFixtures.emptyInventory();
        inventory.registerBoard("PV-01", model);
        inventory.registerBoard("PV-02", model);
        assertTrue(inventory.describeBoard("PV-01").startsWith("PV-01 PV Model"));
        assertTrue(inventory.describeBoard("PV-02").startsWith("PV-02 PV Model"));

        // Per-board state lives in the inventory, not in the shared model.
        assertNotNull(inventory.checkOut("PV-01"));
        assertFalse(inventory.isAvailable("PV-01"));
        assertTrue(inventory.isAvailable("PV-02"));
    }

    @Test
    void proxyControlsAccessToTheSlowServiceBehindTheSameInterface() {
        AtomicInteger remoteCalls = new AtomicInteger();
        ConditionsService slow = beach -> {
            remoteCalls.incrementAndGet();
            return new SurfReport(beach, 1, 10);
        };
        ConditionsService proxy = new CachedConditions(slow, Duration.ofMinutes(30));

        SurfReport first = proxy.currentReport("North Beach");
        SurfReport second = proxy.currentReport("North Beach");
        assertSame(first, second);
        assertEquals(1, remoteCalls.get());
        proxy.currentReport("South Point");
        assertEquals(2, remoteCalls.get(), "each beach is fetched once");
        ((CachedConditions) proxy).invalidate("North Beach");
        proxy.currentReport("North Beach");
        assertEquals(3, remoteCalls.get());
    }

    // ---------------------------------------------------------------- Behavioral

    @Test
    void observersAreNotifiedWithoutTheSubjectKnowingThem() {
        List<BookingEvent> seen = new ArrayList<>();
        BookingObserver observer = seen::add;
        BookingObserver failing = event -> { throw new IllegalStateException("broken subscriber"); };
        BookingSystem bookings = BookingFixtures.emptyCalendar(InventoryFixtures.emptyInventory());
        bookings.addObserver(failing);
        bookings.addObserver(observer);
        try {
            bookings.openSlot("PV observer", "Sun 08:00", 1);
            Confirmation booked = bookings.book("PV Ana", "PV observer", "Sun 08:00");
            assertTrue(bookings.cancel(booked));
        } finally {
            bookings.removeObserver(observer);
            bookings.removeObserver(failing);
        }
        bookings.openSlot("PV observer", "Sun 10:00", 1);           // after unsubscribing

        assertEquals(List.of(BookingEvent.BookingEventType.SLOT_OPENED, BookingEvent.BookingEventType.BOOKED,
                        BookingEvent.BookingEventType.CANCELLED),
                seen.stream().map(BookingEvent::type).toList());
    }

    @Test
    void pricingStrategyIsSwappedWithoutChangingTheBuilder() {
        assertEquals(15 * 4, new RentalOrderBuilder("PV", PricingTier.DAILY)
                .addWetsuit("M").build().total());                          // standard daily strategy
        assertEquals(54, new RentalOrderBuilder("PV", PricingTier.DAILY)
                .withPricingStrategy(new OffPeakRentalPricing(PricingTier.DAILY))
                .addWetsuit("M").build().total(), 1e-9);
        assertThrows(IllegalArgumentException.class,
                () -> new RentalOrderBuilder("PV", PricingTier.DAILY).withPricingStrategy(null));
    }

    // ---------------------------------------------------------------- helpers

    private static StaffMember quietly(StaffOnboarding creator, String name) {
        return quietly(() -> creator.onboard(name));
    }

    private static <T> T quietly(java.util.function.Supplier<T> action) {
        PrintStream original = System.out;
        System.setOut(new PrintStream(new ByteArrayOutputStream()));
        try {
            return action.get();
        } finally {
            System.setOut(original);
        }
    }

    private static String captureOut(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true));
        try {
            action.run();
        } finally {
            System.setOut(original);
        }
        return buffer.toString().replace("\r\n", "\n");
    }
}
