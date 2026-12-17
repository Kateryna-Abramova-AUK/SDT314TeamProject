package com.tidebreaker.api;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.tidebreaker.architecture.event.DomainEvent;
import com.tidebreaker.architecture.event.EventBus;
import com.tidebreaker.booking.BookingEvent;
import com.tidebreaker.booking.BookingSystem;
import com.tidebreaker.catalog.CourseItem;
import com.tidebreaker.catalog.PrivateCoaching;
import com.tidebreaker.catalog.VideoAnalysis;
import com.tidebreaker.events.CommunityKitFactory;
import com.tidebreaker.events.CompetitionKitFactory;
import com.tidebreaker.events.EventKitFactory;
import com.tidebreaker.events.RegistrationForm;
import com.tidebreaker.events.ScoringSystem;
import com.tidebreaker.frontdesk.BookingSummary;
import com.tidebreaker.frontdesk.FrontDesk;
import com.tidebreaker.gear.GearKit;
import com.tidebreaker.gear.SkillLevel;
import com.tidebreaker.inventory.EquipmentInventory;
import com.tidebreaker.messaging.MessageLibrary;
import com.tidebreaker.notifications.Contact;
import com.tidebreaker.notifications.DeliveryChannel;
import com.tidebreaker.persistence.LocalStore;
import com.tidebreaker.persistence.LocalStore.Operation;
import com.tidebreaker.persistence.LocalStore.State;
import com.tidebreaker.rental.BoardRental;
import com.tidebreaker.rental.OffPeakRentalPricing;
import com.tidebreaker.rental.PricingTier;
import com.tidebreaker.rental.RentalOrder;
import com.tidebreaker.rental.RentalOrderBuilder;
import com.tidebreaker.rental.RentalPackages;
import com.tidebreaker.weather.CachedConditions;
import com.tidebreaker.weather.MarineForecastConditions;
import com.tidebreaker.weather.SurfReport;
import com.tidebreaker.weather.marineapi.MarineForecastClient;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

/**
 * The local surf school behind the HTTP API. It owns no business rules of its own: bookings go through
 * {@link FrontDesk} and the shared {@link BookingSystem}, rentals through {@link RentalPackages} and the
 * shared {@link EquipmentInventory}, prices through the rental builder and the course composite/decorators,
 * and weather through the marine adapter, its caching proxy and the event bus.
 *
 * <p>Persistence is a journal. Every successful state change is saved as the request that caused it.
 * On startup the journal is replayed through the same workflows, which restores booking IDs, remaining
 * places, checked-out boards and weather cancellations under the same validation rules.
 */

/**
 * Design pattern: Layered Architecture.
 * Purpose: SurfSchoolService defines application-service and infrastructure-facing boundaries for the web API.
 * Usage: Use SurfSchoolService for workflows and keep transport-independent JSON/catalog behavior separate.
 */
public final class SurfSchoolService implements AutoCloseable {
    public static final String CONDITIONS_SOURCE =
            "Local demonstration conditions from the simulated marine provider, not live weather data.";

    /** The journal is rewritten on every change and replayed on startup, so a public demo keeps it bounded. */
    public static final int MAX_SAVED_CHANGES = 2000;

    private static final System.Logger LOG = System.getLogger(SurfSchoolService.class.getName());
    private static final AtomicBoolean OPENED = new AtomicBoolean();
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    private static final Pattern PHONE = Pattern.compile("[+0-9 ()-]{6,30}");

    private static final String BOOK_LESSON = "BOOK_LESSON";
    private static final String CANCEL_BOOKING = "CANCEL_BOOKING";
    private static final String RENT_BOARD = "RENT_BOARD";
    private static final String RETURN_RENTAL = "RETURN_RENTAL";
    private static final String PURCHASE_PACKAGE = "PURCHASE_PACKAGE";
    private static final String REGISTER_EVENT = "REGISTER_EVENT";
    private static final String UPDATE_CONDITIONS = "UPDATE_CONDITIONS";

    // ------------------------------------------------------------------ views returned to the API

    public record SlotView(String id, String dateTime, String beachId, String beach, String instructor,
                           int capacity, int remaining, boolean conditionsOk) { }
    public record LessonView(String id, String name, SkillLevel level, String description, List<SlotView> slots) { }
    public record ModelView(String id, String name, SkillLevel level, double lengthFt, int volumeLitres,
                            String material, String illustration, int boards, int available) { }
    public record RateView(PricingTier id, String label) { }
    public record RentalOptionsView(boolean insurance, boolean offPeak, int offPeakDiscountPercent) { }
    public record EquipmentView(List<ModelView> models, List<RateView> rates, RentalOptionsView options) { }
    public record QuoteView(double total, List<String> lines) { }
    public record PackageView(String id, String name, String description, String illustration,
                              double discountPercent, double price, int hours, List<String> includes,
                              List<String> outline) { }
    public record PackagesView(List<PackageView> packages, List<SeedCatalog.Extra> extras) { }
    public record PackageQuoteView(String name, double price, int hours, List<String> outline) { }
    public record PackagePurchaseView(String id, String packageId, String packageName, String customer,
                                      PackageQuoteView quote, String purchasedAt) { }
    public record EventView(String id, String name, SeedCatalog.EventKind kind, String beach, String date,
                            String description, String permit, Integer heats, List<String> judges,
                            List<String> sponsors, Integer volunteers, Double prizePool,
                            int registrations, boolean hasResults) { }
    public record Standing(int rank, String participant, double score) { }
    public record ResultsView(String eventId, String event, List<Standing> standings) { }
    public record BeachConditions(String id, String name, double waveHeightMeters, double windKmh,
                                  boolean safeForBeginners, boolean safeForAdvanced) { }
    public record ConditionsView(String source, List<BeachConditions> beaches) { }
    public record ConditionsUpdate(BeachConditions conditions, List<String> cancelledBookings) { }
    public record LessonBookingView(String id, String lessonId, String lesson, SkillLevel level, String slotId,
                                    String dateTime, String beach, String instructor, String customer,
                                    String channel, String boardId, String board, double kitTotal,
                                    String status, String statusNote, String bookedAt, boolean conditionsOk) { }
    public record RentalView(String id, String modelId, String model, String boardId, PricingTier tier,
                             String period, boolean insurance, boolean wetsuitAndLeash, boolean offPeak,
                             String customer, double total, List<String> lines, String status,
                             String rentedAt, String returnedAt) { }
    public record RegistrationView(String id, String eventId, String event, String date, String participant,
                                   String registeredAt) { }
    public record BookingsView(List<LessonBookingView> lessons, List<RentalView> rentals,
                               List<RegistrationView> registrations, List<PackagePurchaseView> packagePurchases,
                               List<OutboxChannel.Notice> notices) { }

    // ------------------------------------------------------------------ runtime records

    private static final class LessonRecord {
        final SeedCatalog.Slot slot;
        final SeedCatalog.Lesson lesson;
        final String channel;
        final BookingSummary summary;
        final String bookedAt;
        String status = "CONFIRMED";
        String statusNote = "";

        LessonRecord(SeedCatalog.Slot slot, SeedCatalog.Lesson lesson, String channel, BookingSummary summary,
                     String bookedAt) {
            this.slot = slot;
            this.lesson = lesson;
            this.channel = channel;
            this.summary = summary;
            this.bookedAt = bookedAt;
        }
    }

    private static final class RentalRecord {
        final String id;
        final SeedCatalog.Model model;
        final BoardRental rental;
        final PricingTier tier;
        final boolean insurance, kit, offPeak;
        final String customer, rentedAt;
        String status = "RENTED";
        String returnedAt;

        RentalRecord(String id, SeedCatalog.Model model, BoardRental rental, PricingTier tier, boolean insurance,
                     boolean kit, boolean offPeak, String customer, String rentedAt) {
            this.id = id;
            this.model = model;
            this.rental = rental;
            this.tier = tier;
            this.insurance = insurance;
            this.kit = kit;
            this.offPeak = offPeak;
            this.customer = customer;
            this.rentedAt = rentedAt;
        }
    }

    private record EventRecord(SeedCatalog.Event event, EventKitFactory kit, RegistrationForm form) { }

    private record Done<T>(String id, T view) { }

    @FunctionalInterface
    private interface Action<T> {
        Done<T> run(JsonObject input, String at);
    }

    // ------------------------------------------------------------------ state

    private final SeedCatalog seed;
    private final LocalStore store;
    private final List<Operation> journal = new ArrayList<>();
    private final BookingSystem bookings = BookingSystem.getInstance();
    private final EquipmentInventory inventory = EquipmentInventory.getInstance();
    private final MarineForecastClient marine;
    private final CachedConditions conditions;
    private final MessageLibrary messages = MessageLibrary.withStandardTemplates();
    private final EventBus eventBus = new EventBus();
    private final Map<String, FrontDesk> desks = new LinkedHashMap<>();
    private final List<OutboxChannel.Notice> outbox = new ArrayList<>();
    private final Map<String, DeliveryChannel> channels = Map.of(
            "EMAIL", new OutboxChannel("Email", outbox),
            "SMS", new OutboxChannel("SMS", outbox),
            "APP", new OutboxChannel("App push", outbox));
    private final Map<String, LessonRecord> lessonBookings = new LinkedHashMap<>();
    private final Map<String, RentalRecord> rentals = new LinkedHashMap<>();
    private final Map<String, EventRecord> events = new LinkedHashMap<>();
    private final List<RegistrationView> registrations = new ArrayList<>();
    private final List<PackagePurchaseView> packagePurchases = new ArrayList<>();
    private int nextRental = 1;
    private int nextRegistration = 1;
    private String pendingCancelNote;
    private FrontDesk.WeatherReview lastReview;
    private boolean savingFailed;

    /**
     * Opens the school from its saved state, or from the seed catalogue on first launch or after a reset.
     * Only one school can be open per process because it runs on the shared BookingSystem and
     * EquipmentInventory singletons.
     */
    public static SurfSchoolService open(Path dataDirectory, boolean reset) throws IOException {
        if (!OPENED.compareAndSet(false, true)) {
            throw new IllegalStateException("The school is already open in this process");
        }
        LocalStore store = new LocalStore(dataDirectory);
        try {
            State saved = reset ? null : store.read();
            SeedCatalog current = SeedCatalog.load();
            SeedCatalog seed;
            SurfSchoolService school;
            try {
                seed = saved == null ? current : saved.seed().withNewFleetModels(current);
                school = new SurfSchoolService(seed, store);
            } catch (RuntimeException e) {
                throw new IOException("The catalogue could not be loaded: " + e.getMessage(), e);
            }
            if (saved != null) school.replay(saved.operations());
            if (saved == null || seed != saved.seed()) {
                store.save(new State(seed, school.journal));
            }
            return school;
        } catch (IOException | RuntimeException e) {
            store.close();
            throw e;
        }
    }

    private SurfSchoolService(SeedCatalog seed, LocalStore store) {
        this.seed = seed;
        this.store = store;

        Map<String, String> observations = new HashMap<>();
        seed.beaches().forEach(beach -> observations.put(beach.station(), beach.observation()));
        marine = new MarineForecastClient(observations);
        conditions = new CachedConditions(new MarineForecastConditions(marine), Duration.ofMinutes(30));
        for (SeedCatalog.Beach beach : seed.beaches()) {
            SurfReport report = conditions.currentReport(beach.name());     // the adapter must know the beach
            if (Math.abs(report.waveHeightMeters() - beach.waveFeet() * 0.3048) > 1e-9) {
                throw new IllegalArgumentException("Beach " + beach.id() + " does not use the station "
                        + beach.station() + " known to the forecast adapter");
            }
            desks.put(beach.name(), new FrontDesk(beach.name(), conditions, messages));
        }
        eventBus.subscribe(DomainEvent.WEATHER_CHANGED, event -> {
            FrontDesk desk = desks.get(event.detail());
            if (desk != null) {
                lastReview = desk.reviewWeather();
            }
        });
        bookings.addObserver(this::bookingChanged);

        for (SeedCatalog.Board board : seed.boards()) {
            inventory.registerBoard(board.id(), model(board.modelId()).boardModel());
        }
        for (SeedCatalog.Slot slot : seed.schedule()) {
            desks.get(beach(slot.beachId()).name())
                    .openSlot(lesson(slot.lessonId()).name(), slot.dateTime(), slot.capacity());
        }
        for (SeedCatalog.Event event : seed.events()) {
            EventKitFactory kit;
            if (event.kind() == SeedCatalog.EventKind.COMPETITION) {
                event.competition(beach(event.beachId()).name());          // the builder validates the plan
                kit = new CompetitionKitFactory().forEvent();
            } else {
                kit = new CommunityKitFactory().forEvent();
            }
            ScoringSystem scoring = kit.createScoringSystem();
            if (event.results() != null) {
                event.results().forEach(score -> scoring.record(score.participant(), score.score()));
            }
            events.put(event.id(), new EventRecord(event, kit, kit.createRegistrationForm()));
        }
    }

    // ------------------------------------------------------------------ catalogue reads

    public synchronized List<LessonView> lessons() {
        List<LessonView> result = new ArrayList<>();
        for (SeedCatalog.Lesson lesson : seed.lessons()) {
            List<SlotView> slots = new ArrayList<>();
            for (SeedCatalog.Slot slot : seed.schedule()) {
                if (!slot.lessonId().equals(lesson.id())) continue;
                SeedCatalog.Beach beach = beach(slot.beachId());
                slots.add(new SlotView(slot.id(), slot.dateTime(), beach.id(), beach.name(),
                        instructor(slot.instructorId()).name(), slot.capacity(),
                        bookings.remainingPlaces(lesson.name(), slot.dateTime()),
                        conditions.currentReport(beach.name()).isSafeFor(lesson.level())));
            }
            result.add(new LessonView(lesson.id(), lesson.name(), lesson.level(), lesson.description(), slots));
        }
        return result;
    }

    public synchronized EquipmentView equipment() {
        List<ModelView> models = new ArrayList<>();
        for (SeedCatalog.Model model : seed.models()) {
            List<String> boards = boardsOf(model);
            int available = (int) boards.stream().filter(inventory::isAvailable).count();
            models.add(new ModelView(model.id(), model.name(), model.level(), model.lengthFt(), model.volumeLitres(),
                    model.material(), model.illustration(), boards.size(), available));
        }
        List<RateView> rates = seed.rates().stream().map(rate -> new RateView(rate.id(), rate.label())).toList();
        SeedCatalog.RentalOptions options = seed.rentalOptions();
        return new EquipmentView(models, rates, new RentalOptionsView(options.insurance(), options.offPeak(),
                OffPeakRentalPricing.DISCOUNT_PERCENT));
    }

    /** Prices a rental with the same builder and strategy as a real rental, without checking out a board. */
    public synchronized QuoteView rentalQuote(JsonObject input) {
        SeedCatalog.Model model = modelFrom(input);
        PricingTier tier = tierFrom(input);
        List<String> boards = boardsOf(model);
        if (boards.isEmpty()) throw ApiException.conflict("The school has no " + model.name() + " boards");
        RentalOrder order = rentalOrder("Quote", model, tier, flag(input, "insurance"),
                flag(input, "wetsuitAndLeash"), flag(input, "offPeak"))
                .addBoard(inventory.describeBoard(boards.get(0)))
                .build();
        return new QuoteView(money(order.total()), lines(order.toString()));
    }

    public synchronized PackagesView packages() {
        List<PackageView> result = new ArrayList<>();
        for (SeedCatalog.Package item : seed.packages()) {
            CourseItem course = seed.course(item.id());
            result.add(new PackageView(item.id(), item.name(), item.description(), item.illustration(),
                    item.discountPercent(), money(course.price()), course.hours(), seed.activitiesFor(item),
                    lines(course.outline(""))));
        }
        return new PackagesView(result, seed.extras());
    }

    /** Prices a package with optional extras using the course composite and its decorators. */
    public synchronized PackageQuoteView packageQuote(String packageId, JsonObject input) {
        SeedCatalog.Package item = findOr404(seed.packages(), SeedCatalog.Package::id, packageId, "package");
        return packageQuote(item, input);
    }

    private PackageQuoteView packageQuote(SeedCatalog.Package item, JsonObject input) {
        CourseItem course = seed.course(item.id());
        double requestedSessions = number(input, "privateSessions", "Private coaching sessions", 0, 5, 0.0);
        int sessions = (int) requestedSessions;
        if (sessions != requestedSessions) {
            throw ApiException.badRequest("Private coaching sessions must be a whole number");
        }
        if (sessions > 0) course = new PrivateCoaching(course, sessions);
        if (flag(input, "videoAnalysis")) course = new VideoAnalysis(course);
        return new PackageQuoteView(course.name(), money(course.price()), course.hours(), lines(course.outline("")));
    }

    public synchronized List<EventView> events() {
        List<EventView> result = new ArrayList<>();
        for (EventRecord record : events.values()) {
            SeedCatalog.Event event = record.event();
            boolean competition = event.kind() == SeedCatalog.EventKind.COMPETITION;
            int registered = (int) registrations.stream().filter(r -> r.eventId().equals(event.id())).count();
            result.add(new EventView(event.id(), event.name(), event.kind(), beach(event.beachId()).name(),
                    event.date(), event.description(),
                    competition ? event.permit() : null, competition ? event.heats() : null,
                    competition ? event.judges() : null, competition ? event.sponsors() : null,
                    competition ? event.volunteers() : null, competition ? event.prizePool() : null,
                    registered, competition && !standingsOf(record).isEmpty()));
        }
        return result;
    }

    public synchronized ResultsView results(String eventId) {
        EventRecord record = events.get(eventId);
        if (record == null) throw ApiException.notFound("No event with ID " + eventId);
        if (record.event().kind() != SeedCatalog.EventKind.COMPETITION) {
            throw ApiException.notFound(record.event().name() + " is a community event and has no scored results");
        }
        List<Standing> standings = new ArrayList<>();
        standingsOf(record).forEach((name, score) -> standings.add(new Standing(standings.size() + 1, name, score)));
        return new ResultsView(eventId, record.event().name(), standings);
    }

    public synchronized ConditionsView conditions() {
        return new ConditionsView(CONDITIONS_SOURCE, seed.beaches().stream().map(this::conditionsAt).toList());
    }

    public synchronized BookingsView bookings() {
        List<OutboxChannel.Notice> notices = new ArrayList<>(outbox);
        java.util.Collections.reverse(notices);
        return new BookingsView(lessonBookings.values().stream().map(this::view).toList(),
                rentals.values().stream().map(this::view).toList(), List.copyOf(registrations),
                List.copyOf(packagePurchases), notices);
    }

    // ------------------------------------------------------------------ state-changing operations

    public LessonBookingView bookLesson(JsonObject input) {
        return perform(BOOK_LESSON, input, this::doBookLesson);
    }

    public LessonBookingView cancelBooking(String bookingId) {
        JsonObject input = new JsonObject();
        input.addProperty("bookingId", bookingId);
        return perform(CANCEL_BOOKING, input, this::doCancelBooking);
    }

    public RentalView rentBoard(JsonObject input) {
        return perform(RENT_BOARD, input, this::doRentBoard);
    }

    public RentalView returnRental(String rentalId, JsonObject body) {
        JsonObject input = body.deepCopy();
        input.addProperty("rentalId", rentalId);
        return perform(RETURN_RENTAL, input, this::doReturnRental);
    }

    public RegistrationView register(String eventId, JsonObject body) {
        JsonObject input = body.deepCopy();
        input.addProperty("eventId", eventId);
        return perform(REGISTER_EVENT, input, this::doRegister);
    }

    public PackagePurchaseView purchasePackage(String packageId, JsonObject body) {
        JsonObject input = body.deepCopy();
        input.addProperty("packageId", packageId);
        return perform(PURCHASE_PACKAGE, input, this::doPurchasePackage);
    }

    private Done<PackagePurchaseView> doPurchasePackage(JsonObject input, String at) {
        String packageId = text(input, "packageId", "Package", 40);
        SeedCatalog.Package item = findOr404(seed.packages(), SeedCatalog.Package::id, packageId, "package");
        String customer = text(input, "name", "Your name", 60);
        PackageQuoteView quote = packageQuote(item, input);
        String id = "PK-" + (packagePurchases.size() + 1);
        PackagePurchaseView purchase = new PackagePurchaseView(id, packageId, item.name(), customer, quote, at);
        packagePurchases.add(purchase);
        return new Done<>(id, purchase);
    }

    public ConditionsUpdate updateConditions(JsonObject input) {
        return perform(UPDATE_CONDITIONS, input, this::doUpdateConditions);
    }

    private Done<LessonBookingView> doBookLesson(JsonObject input, String at) {
        SeedCatalog.Slot slot = findOr404(seed.schedule(), SeedCatalog.Slot::id, text(input, "slotId", "Lesson time", 40),
                "lesson time");
        SeedCatalog.Lesson lesson = lesson(slot.lessonId());
        String name = text(input, "name", "Your name", 60);
        String channel = text(input, "channel", "Confirmation channel", 10).toUpperCase(Locale.ROOT);
        DeliveryChannel delivery = channels.get(channel);
        if (delivery == null) throw ApiException.badRequest("Confirmation channel must be EMAIL, SMS or APP");
        String email = optionalText(input, "email", "Email", 120);
        String phone = optionalText(input, "phone", "Phone", 30);
        if (channel.equals("EMAIL") && (email == null || !EMAIL.matcher(email).matches())) {
            throw ApiException.badRequest("Enter a valid email address for an email confirmation");
        }
        if (channel.equals("SMS") && (phone == null || !PHONE.matcher(phone).matches())) {
            throw ApiException.badRequest("Enter a valid phone number for an SMS confirmation");
        }
        FrontDesk desk = desks.get(beach(slot.beachId()).name());
        BookingSummary summary = desk.reserveLesson(new Contact(name, email, phone, delivery),
                lesson.level(), lesson.name(), slot.dateTime());
        LessonRecord record = new LessonRecord(slot, lesson, channel, summary, at);
        lessonBookings.put(summary.confirmation().id(), record);
        return new Done<>(summary.confirmation().id(), view(record));
    }

    private Done<LessonBookingView> doCancelBooking(JsonObject input, String at) {
        String id = text(input, "bookingId", "Booking ID", 40);
        LessonRecord record = lessonBookings.get(id);
        if (record == null) throw ApiException.notFound("No lesson booking with ID " + id);
        if (!record.status.equals("CONFIRMED")) {
            throw ApiException.conflict("Booking " + id + " is already " + record.status.toLowerCase(Locale.ROOT));
        }
        pendingCancelNote = "Cancelled at the customer's request. The place and board were released.";
        try {
            if (!bookings.cancel(record.summary.confirmation())) {
                throw ApiException.conflict("Booking " + id + " can no longer be cancelled");
            }
        } finally {
            pendingCancelNote = null;
        }
        return new Done<>(id, view(record));
    }

    private Done<RentalView> doRentBoard(JsonObject input, String at) {
        SeedCatalog.Model model = modelFrom(input);
        PricingTier tier = tierFrom(input);
        String name = text(input, "name", "Your name", 60);
        boolean insurance = flag(input, "insurance");
        boolean kit = flag(input, "wetsuitAndLeash");
        boolean offPeak = flag(input, "offPeak");
        RentalOrderBuilder order = rentalOrder(name, model, tier, insurance, kit, offPeak);
        String boardId = boardsOf(model).stream().filter(inventory::isAvailable).findFirst()
                .orElseThrow(() -> ApiException.conflict("No " + model.name() + " is available right now"));
        BoardRental rental = RentalPackages.rentBoard(boardId, order);
        String id = "RN-" + nextRental++;
        RentalRecord record = new RentalRecord(id, model, rental, tier, insurance, kit, offPeak, name, at);
        rentals.put(id, record);
        return new Done<>(id, view(record));
    }

    private Done<RentalView> doReturnRental(JsonObject input, String at) {
        String id = text(input, "rentalId", "Rental ID", 40);
        RentalRecord record = rentals.get(id);
        if (record == null) throw ApiException.notFound("No rental with ID " + id);
        if (!record.status.equals("RENTED")) throw ApiException.conflict("Rental " + id + " has already been returned");
        boolean conditionOk = !input.has("conditionOk") || flag(input, "conditionOk");
        if (!record.rental.returnBoard(conditionOk)) {
            throw ApiException.conflict("Board " + record.rental.boardId() + " was not checked out by rental " + id);
        }
        record.status = conditionOk ? "RETURNED" : "RETURNED_FOR_REPAIR";
        record.returnedAt = at;
        return new Done<>(id, view(record));
    }

    private Done<RegistrationView> doRegister(JsonObject input, String at) {
        String eventId = text(input, "eventId", "Event", 60);
        EventRecord record = events.get(eventId);
        if (record == null) throw ApiException.notFound("No event with ID " + eventId);
        String name = text(input, "name", "Your name", 60);
        boolean duplicate = registrations.stream().anyMatch(r -> r.eventId().equals(eventId)
                && r.participant().equalsIgnoreCase(name));
        if (duplicate) throw ApiException.conflict(name + " is already registered for " + record.event().name());
        record.form().register(name);
        String id = "RG-" + nextRegistration++;
        RegistrationView registration = new RegistrationView(id, eventId, record.event().name(), record.event().date(),
                name, at);
        registrations.add(registration);
        return new Done<>(id, registration);
    }

    private Done<ConditionsUpdate> doUpdateConditions(JsonObject input, String at) {
        String beachId = text(input, "beachId", "Beach", 40);
        SeedCatalog.Beach beach = findOr404(seed.beaches(), SeedCatalog.Beach::id, beachId, "beach");
        double waveFeet = number(input, "waveFeet", "Wave height (ft)", 0, 30, null);
        double windKnots = number(input, "windKnots", "Wind speed (kt)", 0, 80, null);
        marine.publishObservation(beach.station(), SeedCatalog.Beach.observation(waveFeet, windKnots));
        lastReview = null;
        eventBus.publish(DomainEvent.weatherChanged("local weather update", beach.name()));
        List<String> cancelled = lastReview == null ? List.of()
                : lastReview.cancelled().stream().map(booking -> booking.confirmation().id()).toList();
        return new Done<>(beach.id(), new ConditionsUpdate(conditionsAt(beach), cancelled));
    }

    /**
     * True once a change could not be saved. The school in memory then holds that unsaved change, so it must
     * not answer any more requests: the server stops and a restart restores the last saved state.
     */
    public synchronized boolean savingFailed() {
        return savingFailed;
    }

    /** Runs one operation; only if it succeeds is it added to the journal and saved. */
    private synchronized <T> T perform(String kind, JsonObject input, Action<T> action) {
        if (savingFailed) throw ApiException.restarting();
        if (journal.size() >= MAX_SAVED_CHANGES) {
            throw new ApiException(503, "This demo has reached its limit of " + MAX_SAVED_CHANGES
                    + " saved changes, so new changes are paused. Ask the team to reset the demo data.");
        }
        JsonObject recorded = input.deepCopy();
        String at = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString();
        Done<T> done = action.run(recorded, at);
        journal.add(new Operation(kind, done.id(), at, recorded));
        try {
            store.save(new State(seed, journal));
        } catch (IOException e) {
            savingFailed = true;
            LOG.log(System.Logger.Level.ERROR, "Saving " + kind + " " + done.id() + " failed. The server will stop;"
                    + " restart it to continue from the last saved state.", e);
            throw ApiException.restarting();
        }
        return done.view();
    }

    private void replay(List<Operation> operations) throws IOException {
        for (int i = 0; i < operations.size(); i++) {
            Operation operation = operations.get(i);
            try {
                if (operation.input() == null) throw new IllegalStateException("the saved request is missing");
                Done<?> done = rerun(operation.kind(), operation.input().deepCopy(), operation.at());
                if (!Objects.equals(done.id(), operation.id())) {
                    throw new IllegalStateException("it produced " + done.id() + " instead of " + operation.id());
                }
                journal.add(operation);
            } catch (RuntimeException e) {
                throw new IOException("Saved data cannot be restored: step " + (i + 1) + " (" + operation.kind() + " "
                        + operation.id() + ") failed: " + e.getMessage()
                        + ". Start the server with --reset-data to return to the seed catalogue.", e);
            }
        }
    }

    private Done<?> rerun(String kind, JsonObject input, String at) {
        return switch (kind == null ? "" : kind) {
            case BOOK_LESSON -> doBookLesson(input, at);
            case CANCEL_BOOKING -> doCancelBooking(input, at);
            case RENT_BOARD -> doRentBoard(input, at);
            case RETURN_RENTAL -> doReturnRental(input, at);
            case PURCHASE_PACKAGE -> doPurchasePackage(input, at);
            case REGISTER_EVENT -> doRegister(input, at);
            case UPDATE_CONDITIONS -> doUpdateConditions(input, at);
            default -> throw new IllegalStateException("unknown operation " + kind);
        };
    }

    @Override
    public void close() throws IOException {
        store.close();
    }

    // ------------------------------------------------------------------ observer of the booking calendar

    private void bookingChanged(BookingEvent event) {
        LessonRecord record = event.bookingId() == null ? null : lessonBookings.get(event.bookingId());
        if (record == null) return;
        switch (event.type()) {
            case CANCELLED -> {
                record.status = "CANCELLED";
                record.statusNote = pendingCancelNote != null ? pendingCancelNote
                        : "Cancelled because conditions became unsafe for " + record.lesson.level().name().toLowerCase(Locale.ROOT)
                        + " surfers. A weather notice was sent.";
            }
            case COMPLETED -> record.status = "COMPLETED";
            default -> { }
        }
    }

    // ------------------------------------------------------------------ helpers

    private RentalOrderBuilder rentalOrder(String customer, SeedCatalog.Model model, PricingTier tier,
                                           boolean insurance, boolean kit, boolean offPeak) {
        if (insurance && !seed.rentalOptions().insurance()) throw ApiException.badRequest("Insurance is not offered");
        if (offPeak && !seed.rentalOptions().offPeak()) throw ApiException.badRequest("Off-peak pricing is not offered");
        RentalOrderBuilder order = kit
                ? RentalPackages.fromKit(customer, tier, GearKit.forLevel(model.level()), null)
                : new RentalOrderBuilder(customer, tier);
        if (insurance) order.addInsurance();
        if (offPeak) order.withPricingStrategy(new OffPeakRentalPricing(tier));
        return order;
    }

    private SeedCatalog.Model modelFrom(JsonObject input) {
        return findOr404(seed.models(), SeedCatalog.Model::id, text(input, "modelId", "Board model", 60), "board model");
    }

    private PricingTier tierFrom(JsonObject input) {
        String tier = text(input, "tier", "Rental period", 20);
        return seed.rates().stream().map(SeedCatalog.Rate::id).filter(id -> id.name().equalsIgnoreCase(tier))
                .findFirst().orElseThrow(() -> ApiException.badRequest("Unknown rental period " + tier));
    }

    private List<String> boardsOf(SeedCatalog.Model model) {
        return seed.boards().stream().filter(board -> board.modelId().equals(model.id()))
                .map(SeedCatalog.Board::id).toList();
    }

    private Map<String, Double> standingsOf(EventRecord record) {
        return record.kit() instanceof CompetitionKitFactory competition ? competition.standings() : Map.of();
    }

    private BeachConditions conditionsAt(SeedCatalog.Beach beach) {
        SurfReport report = conditions.currentReport(beach.name());
        return new BeachConditions(beach.id(), beach.name(), Math.round(report.waveHeightMeters() * 10) / 10.0,
                Math.round(report.windKmh()), report.isSafeFor(SkillLevel.BEGINNER),
                report.isSafeFor(SkillLevel.ADVANCED));
    }

    private LessonBookingView view(LessonRecord record) {
        BookingSummary summary = record.summary;
        String beachName = beach(record.slot.beachId()).name();
        return new LessonBookingView(summary.confirmation().id(), record.lesson.id(), record.lesson.name(),
                record.lesson.level(), record.slot.id(), record.slot.dateTime(), beachName,
                instructor(record.slot.instructorId()).name(), summary.customer().name(), record.channel,
                summary.boardId(), summary.rentalOrder().board(), money(summary.rentalOrder().total()),
                record.status, record.statusNote, record.bookedAt,
                conditions.currentReport(beachName).isSafeFor(record.lesson.level()));
    }

    private RentalView view(RentalRecord record) {
        RentalOrder order = record.rental.order();
        String period = seed.rates().stream().filter(rate -> rate.id() == record.tier).map(SeedCatalog.Rate::label)
                .findFirst().orElse(record.tier.name());
        return new RentalView(record.id, record.model.id(), record.model.name(), record.rental.boardId(), record.tier,
                period, record.insurance, record.kit, record.offPeak, record.customer, money(order.total()),
                lines(order.toString()), record.status, record.rentedAt, record.returnedAt);
    }

    private SeedCatalog.Lesson lesson(String id) { return SeedCatalog.find(seed.lessons(), SeedCatalog.Lesson::id, id); }
    private SeedCatalog.Beach beach(String id) { return SeedCatalog.find(seed.beaches(), SeedCatalog.Beach::id, id); }
    private SeedCatalog.Model model(String id) { return SeedCatalog.find(seed.models(), SeedCatalog.Model::id, id); }
    private SeedCatalog.Instructor instructor(String id) {
        return SeedCatalog.find(seed.instructors(), SeedCatalog.Instructor::id, id);
    }

    private static <T> T findOr404(List<T> entries, java.util.function.Function<T, String> idOf, String id,
                                   String what) {
        return entries.stream().filter(entry -> idOf.apply(entry).equals(id)).findFirst()
                .orElseThrow(() -> ApiException.notFound("No " + what + " with ID " + id));
    }

    private static List<String> lines(String text) {
        return text.lines().filter(line -> !line.isBlank()).toList();
    }

    private static double money(double amount) {
        return Math.round(amount * 100) / 100.0;
    }

    private static String text(JsonObject input, String field, String label, int maxLength) {
        String value = optionalText(input, field, label, maxLength);
        if (value == null) throw ApiException.badRequest(label + " is required");
        return value;
    }

    private static String optionalText(JsonObject input, String field, String label, int maxLength) {
        JsonElement element = input.get(field);
        if (element == null || element.isJsonNull()) return null;
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            throw ApiException.badRequest(label + " must be text");
        }
        String value = element.getAsString().trim();
        if (value.length() > maxLength) throw ApiException.badRequest(label + " is too long");
        return value.isEmpty() ? null : value;
    }

    private static boolean flag(JsonObject input, String field) {
        JsonElement element = input.get(field);
        if (element == null || element.isJsonNull()) return false;
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()) return element.getAsBoolean();
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            String text = element.getAsString();
            if (text.equals("true") || text.equals("false")) return Boolean.parseBoolean(text);
        }
        throw ApiException.badRequest(field + " must be true or false");
    }

    private static double number(JsonObject input, String field, String label, double min, double max,
                                 Double fallback) {
        JsonElement element = input.get(field);
        if (element == null || element.isJsonNull()
                || (element.isJsonPrimitive() && element.getAsString().isBlank())) {
            if (fallback == null) throw ApiException.badRequest(label + " is required");
            return fallback;
        }
        double value;
        try {
            value = element.getAsDouble();
        } catch (RuntimeException e) {
            throw ApiException.badRequest(label + " must be a number");
        }
        if (!Double.isFinite(value) || value < min || value > max) {
            throw ApiException.badRequest(label + " must be between " + fmt(min) + " and " + fmt(max));
        }
        return value;
    }

    private static String fmt(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }
}
