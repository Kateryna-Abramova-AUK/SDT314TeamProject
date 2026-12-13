# Tidebreaker Surf School App

A single Java application for the Tidebreaker surf school. It brings together the
pattern examples from `../src/` (Singleton, Factory Method, Abstract Factory, Builder, Prototype),
adds the structural patterns (Adapter, Bridge, Composite, Decorator, Facade, Flyweight, Proxy),
and now demonstrates behavioral patterns (Observer, Strategy) and architectural patterns
(Layered Architecture, Client-Server, MVC, Microservices, Event-Driven Architecture).
Packages are organized by business area, not by pattern. The structural write-up is in `../structural-patterns.md`.
The behavioral and architectural write-ups are in `../behavioral-patterns.md` and
`../architectural-patterns.md`.

## Structure

```
tidebreaker-app/
├── pom.xml
└── src/main/java/com/tidebreaker/
    ├── TidebreakerApp.java   entry point: runs one day at the school
    ├── frontdesk/            one-call booking, weather check and returns for desk staff
    ├── booking/              lesson calendar shared by every sales channel
    ├── inventory/            rental board fleet (boards share board model objects)
    ├── weather/              surf conditions from the marine provider, cached
    ├── notifications/        booking notices and weather alerts over email, SMS, app push
    ├── architecture/         MVC, client/server, event bus and architectural module boundaries
    ├── catalog/              lessons, programs and optional extras
    ├── rental/               rental orders and ready-made packages
    ├── gear/                 matching wetsuit and leash per skill level
    ├── events/               competitions and community events
    ├── checkin/              beach check-in for lessons, competitions and camps
    ├── staff/                staff onboarding (instructors, lifeguards, assistants)
    ├── lessons/              lesson plans copied from master templates
    └── messaging/            approved Customer Service message templates
```

## Where each pattern is used

| Pattern | Class(es) | Used for |
| --- | --- | --- |
| Singleton | `booking.BookingSystem`, `inventory.EquipmentInventory` | One calendar and one inventory for the front desk, phone desk and app |
| Factory Method | `staff.StaffOnboarding` (+ `InstructorOnboarding`, `LifeguardOnboarding`, `AssistantOnboarding`), `checkin.AttendeeRegistration` (+ `LessonRegistration`, `CompetitionRegistration`, `CampRegistration`) | A shared workflow where each subclass decides which object to create |
| Abstract Factory | `gear.GearFactory` (+ `BeginnerGearFactory`, `AdvancedGearFactory`), `events.EventKitFactory` (+ `CompetitionKitFactory`, `CommunityKitFactory`) | Families of products that must match each other |
| Builder | `rental.RentalOrderBuilder`, `events.CompetitionEvent.Builder` | Objects with many optional parts that are validated in `build()` |
| Prototype | `lessons.LessonPlan` (copy constructor), `messaging.MessageTemplate` (`clone()`) | Copying approved templates before changing them |
| Adapter | `weather.MarineForecastConditions` → `weather.marineapi.MarineForecastClient` | Reading the third-party forecast feed through the school's `ConditionsService` |
| Bridge | `notifications.Notification` (`BookingNotice`, `WeatherAlert`) × `DeliveryChannel` (`EmailChannel`, `SmsChannel`, `AppPushChannel`) | Any message type over any channel |
| Composite | `catalog.CourseItem`, `Lesson`, `CourseBundle` | Programs made of lessons and nested programs |
| Decorator | `catalog.CourseExtra` (`PrivateCoaching`, `VideoAnalysis`) | Stackable extras on any course |
| Facade | `frontdesk.FrontDesk` | One call to book, check the weather or return a board |
| Flyweight | `inventory.BoardModel`, `BoardModelCatalog` | 80 boards sharing 3 model objects |
| Proxy | `weather.CachedConditions` | Fewer calls to the slow, rate-limited forecast API |
| Observer | `booking.BookingSystem` → `booking.BookingObserver` | Notifies subscribers of slot, booking and cancellation events |
| Strategy | `rental.RentalPricingStrategy` (`StandardRentalPricing`, caller-supplied strategies) | Swaps rental pricing calculations at runtime |
| Layered Architecture | presentation, application, domain and infrastructure packages | Separates console/MVC, `FrontDesk`, domain rules and provider code |
| Client-Server | `architecture.clientserver.BookingClient` → `BookingApi` → `InMemoryBookingServer` | Keeps booking state behind a server interface |
| MVC | `architecture.mvc.BookingController`, `BookingView`, `ConsoleBookingView` | Separates booking actions, model state and presentation |
| Microservices | package-level `booking`, `inventory`, `rental`, `weather`, `notifications` boundaries | Identifies independently owned business capabilities |
| Event-Driven Architecture | `architecture.event.EventBus`, `DomainEvent`, `EventListener` | Publishes weather facts to independent subscribers |

Each GoF pattern above also has its own test in `src/test/java/com/tidebreaker/PatternVerificationTest.java`.
Each test checks the property that separates the pattern from its simpler look-alike. Examples: Prototype copies
share no lists, Flyweight boards share one model but keep their own ID and status, and the Proxy reaches the slow
service only once per beach.

How the features connect in `TidebreakerApp`:
- Onboarded instructors are assigned to lesson plans, and check-in uses the lesson plan's instructor.
- Booking confirmations fill in the placeholders of the approved message templates.
- `FrontDesk.bookLesson` books the slot, assigns a board from the fleet, builds a rental with that exact board plus the matching wetsuit and leash, checks the cached forecast and sends a booking notice on the customer's preferred channel.
- `FrontDesk.weatherCheck` cancels bookings that are no longer safe, frees their slots and boards, and sends urgent weather alerts.

## Build and run

With Maven (Java 17+):

```
mvn package
java -jar target/tidebreaker-app-1.0.0.jar
```

Without Maven:

```
javac -d out $(find src/main/java -name "*.java")
java -cp out com.tidebreaker.TidebreakerApp
```
