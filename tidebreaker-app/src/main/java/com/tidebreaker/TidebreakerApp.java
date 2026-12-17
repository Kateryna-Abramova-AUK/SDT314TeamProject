package com.tidebreaker;

import com.tidebreaker.booking.BookingActivityLog;
import com.tidebreaker.booking.BookingConflictException;
import com.tidebreaker.booking.BookingSystem;
import com.tidebreaker.architecture.clientserver.BookingClient;
import com.tidebreaker.architecture.clientserver.InMemoryBookingServer;
import com.tidebreaker.architecture.event.DomainEvent;
import com.tidebreaker.architecture.event.EventBus;
import com.tidebreaker.architecture.mvc.BookingController;
import com.tidebreaker.architecture.mvc.ConsoleBookingView;
import com.tidebreaker.catalog.CourseBundle;
import com.tidebreaker.catalog.CourseItem;
import com.tidebreaker.catalog.Lesson;
import com.tidebreaker.catalog.PrivateCoaching;
import com.tidebreaker.catalog.VideoAnalysis;
import com.tidebreaker.checkin.AttendeeRegistration;
import com.tidebreaker.checkin.CampRegistration;
import com.tidebreaker.checkin.CompetitionRegistration;
import com.tidebreaker.checkin.LessonRegistration;
import com.tidebreaker.events.CommunityKitFactory;
import com.tidebreaker.events.CompetitionEvent;
import com.tidebreaker.events.CompetitionKitFactory;
import com.tidebreaker.events.EventDesk;
import com.tidebreaker.frontdesk.BookingSummary;
import com.tidebreaker.frontdesk.FrontDesk;
import com.tidebreaker.gear.SkillLevel;
import com.tidebreaker.inventory.BoardModel;
import com.tidebreaker.inventory.BoardModelCatalog;
import com.tidebreaker.inventory.EquipmentInventory;
import com.tidebreaker.lessons.LessonPlan;
import com.tidebreaker.lessons.LessonPlanRegistry;
import com.tidebreaker.messaging.MessageLibrary;
import com.tidebreaker.notifications.AppPushChannel;
import com.tidebreaker.notifications.Contact;
import com.tidebreaker.notifications.DeliveryChannel;
import com.tidebreaker.notifications.EmailChannel;
import com.tidebreaker.notifications.SmsChannel;
import com.tidebreaker.rental.BoardRental;
import com.tidebreaker.rental.OffPeakRentalPricing;
import com.tidebreaker.rental.RentalOrderBuilder;
import com.tidebreaker.rental.RentalPackages;
import com.tidebreaker.rental.PricingTier;
import com.tidebreaker.staff.AssistantOnboarding;
import com.tidebreaker.staff.InstructorOnboarding;
import com.tidebreaker.staff.LifeguardOnboarding;
import com.tidebreaker.staff.StaffMember;
import com.tidebreaker.weather.CachedConditions;
import com.tidebreaker.weather.MarineForecastConditions;
import com.tidebreaker.weather.marineapi.MarineForecastClient;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/** One day at the Tidebreaker surf school, run end to end. */

/**
 * Design pattern: Application Composition.
 * Purpose: TidebreakerApp runs the console end-to-end demonstration and composes the project patterns.
 * Usage: Use main as a teaching/demo entry point rather than as domain or presentation infrastructure.
 */
public final class TidebreakerApp {
    private static final String BEACH = "North Beach";
    private static final String BEGINNER_LESSON = "Beginner lesson";
    private static final String ADVANCED_COACHING = "Advanced coaching";
    private static final String SAT_MORNING = "Sat 09:00";

    public static void main(String[] args) {
        section("Staff onboarding");
        InstructorOnboarding instructors = new InstructorOnboarding("ISA Level 2");
        StaffMember leo = instructors.onboard("Leo");
        StaffMember kai = instructors.onboard("Kai");
        StaffMember ira = new LifeguardOnboarding("Ocean Rescue").onboard("Ira");
        StaffMember tim = new AssistantOnboarding().onboard("Tim");
        new InstructorOnboarding("ISA Level 1").onboard("Noa");
        List<StaffMember> team = List.of(leo, kai, ira, tim);

        section("Lesson plans");
        LessonPlanRegistry lessonPlans = new LessonPlanRegistry();
        lessonPlans.register("beginner",
                new LessonPlan("Beginner Lesson", "BEGINNER", 1)
                        .addDrill("Beach pop-up practice")
                        .addDrill("Whitewater paddling")
                        .addSafetyCheck("Rip current briefing")
                        .addSafetyCheck("Leash and board inspection"));
        LessonPlan todaysLesson = lessonPlans.create("beginner")
                .title("Beginner Lesson - " + SAT_MORNING)
                .instructor(leo.name());
        System.out.println(todaysLesson);

        section("Course catalog");
        CourseBundle beginnerCamp = new CourseBundle("Beginner Camp", 10)
                .add(new Lesson("Beach safety and pop-up", 2, 45))
                .add(new Lesson("Whitewater riding", 2, 45))
                .add(new Lesson("First green waves", 2, 45));
        CourseBundle surfAndYoga = new CourseBundle("Surf and Yoga Weekend", 15)
                .add(beginnerCamp)
                .add(new Lesson("Sunrise yoga", 1, 20))
                .add(new Lesson("Sunset yoga", 1, 20));
        System.out.print(surfAndYoga.outline(""));

        CourseItem mayasCourse = new VideoAnalysis(new PrivateCoaching(beginnerCamp, 2));
        System.out.println();
        System.out.println("Maya's order: " + mayasCourse.name());
        System.out.print(mayasCourse.outline(""));
        System.out.printf(Locale.US, "Total: $%.2f for %d hours%n", mayasCourse.price(), mayasCourse.hours());

        section("Rental inventory");
        EquipmentInventory inventory = EquipmentInventory.getInstance();
        registerBoards(inventory, "SC", 40,
                BoardModelCatalog.model("Soft-top Cruiser", 9.0, 80, "foam", SkillLevel.BEGINNER));
        registerBoards(inventory, "FB", 20,
                BoardModelCatalog.model("Foam Funboard", 8.0, 65, "foam", SkillLevel.BEGINNER));
        registerBoards(inventory, "PT", 20,
                BoardModelCatalog.model("Performance Thruster", 6.0, 28, "PU/fibreglass", SkillLevel.ADVANCED));
        System.out.println(inventory.boardCount() + " boards across " + BoardModelCatalog.modelCount() + " models");
        System.out.println("Board details: " + inventory.describeBoard("PT-07"));
        try {
            BoardModelCatalog.model("Soft-top Cruiser", 10.0, 80, "foam", SkillLevel.BEGINNER);
        } catch (IllegalArgumentException e) {
            System.out.println("Board model update rejected: " + e.getMessage());
        }

        section("Front desk bookings");
        BookingActivityLog bookingActivity = new BookingActivityLog();
        BookingSystem.getInstance().addObserver(bookingActivity);
        EventBus eventBus = new EventBus();
        eventBus.subscribe(DomainEvent.WEATHER_CHANGED, event ->
                System.out.println("Weather update for " + event.detail() + " from " + event.source()));
        MarineForecastClient forecastClient = new MarineForecastClient();
        CachedConditions conditions =
                new CachedConditions(new MarineForecastConditions(forecastClient), Duration.ofMinutes(30));
        FrontDesk frontDesk = new FrontDesk(BEACH, conditions, MessageLibrary.withStandardTemplates());
        subscribeWeatherReview(eventBus, BEACH, frontDesk);
        BookingClient client = new BookingClient(new InMemoryBookingServer(frontDesk));
        BookingController bookingController = new BookingController(client, new ConsoleBookingView());

        DeliveryChannel sms = new SmsChannel();
        DeliveryChannel email = new EmailChannel();
        DeliveryChannel push = new AppPushChannel();
        Contact anna  = new Contact("Anna",  "anna@example.com",  "+1 555 0101", sms);
        Contact maya  = new Contact("Maya",  "maya@example.com",  "+1 555 0102", email);
        Contact jonas = new Contact("Jonas", "jonas@example.com", "+1 555 0103", push);
        Contact ben   = new Contact("Ben",   "ben@example.com",   "+1 555 0104", push);

        client.openSlot(BEGINNER_LESSON, SAT_MORNING, 2);
        client.openSlot(ADVANCED_COACHING, SAT_MORNING, 4);

        showLessonRental(bookingController.bookLesson(anna, SkillLevel.BEGINNER, BEGINNER_LESSON, SAT_MORNING));
        System.out.println();
        showLessonRental(bookingController.bookLesson(maya, SkillLevel.BEGINNER, BEGINNER_LESSON, SAT_MORNING));
        System.out.println();
        BookingSummary jonasBooking =
                bookingController.bookLesson(jonas, SkillLevel.ADVANCED, ADVANCED_COACHING, SAT_MORNING);
        showLessonRental(jonasBooking);
        System.out.println();
        try {
            bookingController.bookLesson(ben, SkillLevel.BEGINNER, BEGINNER_LESSON, SAT_MORNING);
        } catch (BookingConflictException e) {
            System.out.println("Ben: " + e.getMessage());
        }
        try {
            new RentalOrderBuilder("Leo", PricingTier.HOURLY).addInsurance().build();
        } catch (IllegalStateException e) {
            System.out.println("Rejected walk-in rental: " + e.getMessage());
        }
        BoardRental offPeakRental = RentalPackages.rentBoard("SC-03", new RentalOrderBuilder("Leo", PricingTier.HOURLY)
                .withPricingStrategy(new OffPeakRentalPricing(PricingTier.HOURLY))
                .addInsurance());
        System.out.printf(Locale.US, "Off-peak rental for %s: $%.2f (10%% discount)%n",
                offPeakRental.order().customer(), offPeakRental.order().total());
        offPeakRental.returnBoard(true);

        section("Morning weather check");
        showWeatherReview(frontDesk.reviewWeather());

        section("Check-in");
        AttendeeRegistration lessonCheckIn = new LessonRegistration();
        AttendeeRegistration competitionCheckIn = new CompetitionRegistration();
        AttendeeRegistration campCheckIn = new CampRegistration();
        lessonCheckIn.register(anna.name(), todaysLesson.instructor()).checkIn();
        lessonCheckIn.register(maya.name(), todaysLesson.instructor()).checkIn();
        competitionCheckIn.register(jonas.name(), "Heat 3 at 10:40").checkIn();
        campCheckIn.register("Sofia", "Kids Camp, week 2").checkIn();

        section("Shifts start");
        team.forEach(StaffMember::startShift);

        section("Events");
        CompetitionEvent summerOpen = CompetitionEvent
                .builder("Summer Open", LocalDate.of(2027, 7, 17), BEACH)
                .permit("P-2027-114")
                .heats(8)
                .addJudge("Dana").addJudge("Omar").addJudge("Eli")
                .addSponsor("Seaside Hotel").addSponsor("Wave Wax Co.")
                .volunteers(20)
                .prizePool(3000)
                .build();
        System.out.println(summerOpen);
        try {
            CompetitionEvent.builder("Night Session", LocalDate.of(2027, 8, 1), BEACH)
                    .addJudge("Dana")
                    .build();
        } catch (IllegalStateException e) {
            System.out.println("Night Session could not be scheduled: " + e.getMessage());
        }
        System.out.println();
        EventDesk.run(summerOpen.name(), new CompetitionKitFactory(),
                new String[] {"Jonas", "Maya", "Leo"}, new double[] {8.5, 9.1, 7.2});
        EventDesk.run("Beach Clean-Up", new CommunityKitFactory(),
                new String[] {"Ben", "Anna"}, new double[] {2.5, 3.0});

        section("Midday weather check");
        forecastClient.publishObservation("NB-042", "WVHT=5.5ft;WSPD=16kt");
        System.out.println("Lifeguard " + ira.name() + " radios in: swell is building.");
        eventBus.publish(DomainEvent.weatherChanged("lifeguard " + ira.name(), BEACH));

        section("Returns");
        if (frontDesk.returnBoard(jonasBooking, false)) {
            System.out.println(jonasBooking.boardId() + " returned by " + jonasBooking.customer().name()
                    + " and marked for repair");
        }
        if (inventory.isAvailable("SC-01")) {
            System.out.println("SC-01 is available for rent");
        }

        section("Booking activity log");
        BookingSystem.getInstance().removeObserver(bookingActivity);
        bookingActivity.entries().forEach(event -> System.out.println(
                event.type().name().toLowerCase(Locale.ROOT).replace('_', ' ') + " - " + event.service()
                + " @ " + event.slot()
                + (event.bookingId() == null ? "" : " for " + event.customer() + " [" + event.bookingId() + "]")));
    }

    static void subscribeWeatherReview(EventBus eventBus, String beach, FrontDesk frontDesk) {
        eventBus.subscribe(DomainEvent.WEATHER_CHANGED, event -> {
            if (beach.equals(event.detail())) {
                FrontDesk.WeatherReview review = frontDesk.reviewWeather();
                showWeatherReview(review);
                System.out.println("Cancelled " + review.cancelled().size() + " booking(s); "
                        + frontDesk.activeBookings().size() + " session(s) still on.");
            }
        });
    }

    private static void showWeatherReview(FrontDesk.WeatherReview review) {
        System.out.println("Weather check: " + review.report());
        if (review.cancelled().isEmpty()) {
            System.out.println("No active bookings require cancellation.");
        }
    }

    private static void showLessonRental(BookingSummary booking) {
        System.out.printf(Locale.US, "Board %s | rental $%.2f | conditions OK%n",
                booking.boardId(), booking.rentalOrder().total());
    }

    private static void registerBoards(EquipmentInventory inventory, String prefix, int count, BoardModel model) {
        for (int i = 1; i <= count; i++) {
            inventory.registerBoard(String.format("%s-%02d", prefix, i), model);
        }
    }

    private static void section(String title) {
        System.out.println();
        System.out.println("##### " + title + " #####");
    }

    private TidebreakerApp() { }
}
