package com.tidebreaker.api;

import com.tidebreaker.catalog.CourseBundle;
import com.tidebreaker.catalog.CourseItem;
import com.tidebreaker.events.CompetitionEvent;
import com.tidebreaker.gear.SkillLevel;
import com.tidebreaker.inventory.BoardModel;
import com.tidebreaker.inventory.BoardModelCatalog;
import com.tidebreaker.rental.PricingTier;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import static com.tidebreaker.persistence.LocalStore.JSON;


/**
 * Design pattern: Layered Architecture.
 * Purpose: SeedCatalog defines application-service and infrastructure-facing boundaries for the web API.
 * Usage: Use SurfSchoolService for workflows and keep transport-independent JSON/catalog behavior separate.
 */
public record SeedCatalog(List<Beach> beaches, List<Instructor> instructors, List<Lesson> lessons,
                          List<Slot> schedule, List<Model> models, List<Board> boards, List<Rate> rates,
                          RentalOptions rentalOptions, List<Activity> activities, List<Package> packages,
                          List<Extra> extras, List<Event> events) {
    public record Beach(String id, String name, String station, double waveFeet, double windKnots) {
        String observation() { return observation(waveFeet, windKnots); }

        static String observation(double feet, double knots) {
            return "WVHT=" + feet + "ft;WSPD=" + knots + "kt";
        }
    }
    public record Instructor(String id, String name, String certification, SkillLevel level) { }
    public record Lesson(String id, String name, SkillLevel level, String description) { }
    public record Slot(String id, String lessonId, String beachId, String instructorId, String dateTime, int capacity) { }
    public record Model(String id, String name, SkillLevel level, double lengthFt, int volumeLitres,
                        String material, String illustration) {
        public BoardModel boardModel() {
            return BoardModelCatalog.model(name, lengthFt, volumeLitres, material, level);
        }
    }
    public record Board(String id, String modelId) { }
    public record Rate(PricingTier id, String label) { }
    public record RentalOptions(boolean insurance, boolean offPeak) { }
    public record Activity(String id, String name, int hours, double price) { }
    public record Package(String id, String name, String description, String illustration,
                          double discountPercent, List<String> includes) { }
    public record Extra(String id, String name) { }
    public record Score(String participant, double score) { }
    public enum EventKind { COMPETITION, COMMUNITY }
    public record Event(String id, String name, EventKind kind, String beachId, String date,
                        String description, String permit, int heats, List<String> judges,
                        List<String> sponsors, int volunteers, double prizePool, List<Score> results) {
        public CompetitionEvent competition(String beach) {
            var event = CompetitionEvent.builder(name, LocalDate.parse(date), beach)
                    .permit(permit).heats(heats).volunteers(volunteers).prizePool(prizePool);
            judges.forEach(event::addJudge);
            sponsors.forEach(event::addSponsor);
            return event.build();
        }
    }

    public static SeedCatalog load() throws IOException {
        try (InputStream stream = SeedCatalog.class.getResourceAsStream("/seed/catalog.json")) {
            if (stream == null) throw new IOException("Missing classpath resource seed/catalog.json");
            SeedCatalog seed = JSON.fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8), SeedCatalog.class);
            if (seed == null) throw new IllegalArgumentException("Empty catalogue");
            seed.validateIds();
            return seed;
        } catch (RuntimeException e) {
            throw new IOException("Invalid seed/catalog.json", e);
        }
    }

    /** Adds newly released board models and their stock without replacing the saved catalogue. */
    SeedCatalog withNewFleetModels(SeedCatalog current) {
        Set<String> modelIds = new HashSet<>(models.stream().map(Model::id).toList());
        List<Model> additions = current.models().stream().filter(model -> !modelIds.contains(model.id())).toList();
        if (additions.isEmpty()) return this;

        Set<String> addedIds = new HashSet<>(additions.stream().map(Model::id).toList());
        List<Model> expandedModels = new ArrayList<>(models);
        expandedModels.addAll(additions);
        List<Board> expandedBoards = new ArrayList<>(boards);
        current.boards().stream().filter(board -> addedIds.contains(board.modelId())).forEach(expandedBoards::add);
        SeedCatalog expanded = new SeedCatalog(beaches, instructors, lessons, schedule, List.copyOf(expandedModels),
                List.copyOf(expandedBoards), rates, rentalOptions, activities, packages, extras, events);
        expanded.validateIds();
        return expanded;
    }

    public void validateIds() {
        unique(beaches, Beach::id);
        unique(instructors, Instructor::id);
        unique(lessons, Lesson::id);
        unique(schedule, Slot::id);
        unique(models, Model::id);
        unique(boards, Board::id);
        unique(rates, rate -> rate.id().name());
        unique(activities, Activity::id);
        unique(packages, Package::id);
        unique(extras, Extra::id);
        unique(events, Event::id);
        if (rentalOptions == null) throw new IllegalArgumentException("Missing rental options");
        validateReferences();
    }

    /** Every reference must point at an existing entry, so the catalogue never stores the same data twice. */
    private void validateReferences() {
        Set<String> slotKeys = new HashSet<>();
        for (Slot slot : schedule) {
            Lesson lesson = find(lessons, Lesson::id, slot.lessonId());
            find(beaches, Beach::id, slot.beachId());
            Instructor instructor = find(instructors, Instructor::id, slot.instructorId());
            if (instructor.level() != lesson.level() && instructor.level() != SkillLevel.ADVANCED) {
                throw new IllegalArgumentException("Instructor " + instructor.id() + " cannot teach " + lesson.id());
            }
            if (slot.capacity() <= 0) throw new IllegalArgumentException("Slot " + slot.id() + " needs a capacity");
            LocalDate.parse(slot.dateTime().substring(0, 10));
            if (!slotKeys.add(lesson.name() + "@" + slot.dateTime())) {
                throw new IllegalArgumentException("Two slots share " + lesson.name() + " at " + slot.dateTime());
            }
        }
        for (Board board : boards) find(models, Model::id, board.modelId());
        for (Package item : packages) course(item.id());
        for (Event event : events) {
            find(beaches, Beach::id, event.beachId());
            LocalDate.parse(event.date());
        }
    }

    public CourseItem course(String id) {
        return course(id, new HashSet<>());
    }

    private CourseItem course(String id, Set<String> ancestors) {
        for (Activity activity : activities) {
            if (activity.id().equals(id)) {
                return new com.tidebreaker.catalog.Lesson(activity.name(), activity.hours(), activity.price());
            }
        }
        Package item = find(packages, Package::id, id);
        if (!ancestors.add(id)) throw new IllegalArgumentException("Circular package reference " + id);
        CourseBundle bundle = new CourseBundle(item.name(), item.discountPercent());
        for (String component : item.includes()) bundle.add(course(component, ancestors));
        ancestors.remove(id);
        return bundle;
    }

    public List<String> activitiesFor(Package item) {
        return item.includes().stream().flatMap(id -> packages.stream().filter(entry -> entry.id().equals(id))
                .findFirst().map(this::activitiesFor).orElseGet(() -> List.of(course(id).name())).stream()).toList();
    }

    public static <T> T find(List<T> entries, Function<T, String> idOf, String id) {
        return entries.stream().filter(entry -> idOf.apply(entry).equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown catalogue reference " + id));
    }

    private static <T> void unique(List<T> entries, Function<T, String> idOf) {
        if (entries == null) throw new IllegalArgumentException("Missing catalogue list");
        Set<String> ids = new HashSet<>();
        for (T entry : entries) {
            String id = idOf.apply(entry);
            if (id == null || id.isBlank() || !ids.add(id)) throw new IllegalArgumentException("Invalid or duplicate ID " + id);
        }
    }
}
