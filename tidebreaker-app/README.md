# Tidebreaker Surf School App

A single Java application for the Tidebreaker surf school. It brings together the
pattern examples from `../src/` (Singleton, Factory Method, Abstract Factory, Builder, Prototype)
and adds the structural patterns (Adapter, Bridge, Composite, Decorator, Facade, Flyweight, Proxy).
Packages are organized by business area, not by pattern. The structural write-up is in `../structural-patterns.md`.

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
