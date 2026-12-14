# Tidebreaker Surf School App

The Tidebreaker Surf School Java application provides a console demonstration and serves the web
application. The integrated workflows demonstrate 19 GoF implementations. This is the canonical
implementation. The two standalone examples in `../src/` are historical and are not built: they show the
earlier gear Abstract Factory, which also created the surfboard, and the earlier rental Builder, which priced
orders itself. Here, boards come from `inventory.EquipmentInventory`, pricing is a `rental.RentalPricingStrategy`,
and `rental.RentalPackages` combines a `gear.GearKit` with an inventory board.

## Structure

```
tidebreaker-app/
├── pom.xml
└── src/main/java/com/tidebreaker/
    ├── TidebreakerApp.java   entry point: runs one day at the school
    ├── api/                  web application workflows and HTTP server entry point
    ├── persistence/          local JSON state and replay journal storage
    ├── frontdesk/            one-call booking, weather check and returns for desk staff
    ├── booking/              lesson calendar shared by every sales channel
    ├── inventory/            rental board fleet (boards share board model objects)
    ├── weather/              cached surf conditions from a simulated provider
    ├── notifications/        booking notices and weather alerts with simulated delivery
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

This table is the pattern catalogue for the 19 GoF implementations. "Web" means the pattern also runs
behind the website; every pattern runs in the console demonstration.

| Pattern | Class(es) | Used for | Runs in |
| --- | --- | --- | --- |
| Singleton | `booking.BookingSystem`, `inventory.EquipmentInventory` | One calendar and one inventory for the front desk, phone desk and app | Web, console |
| Factory Method | `staff.StaffOnboarding` (+ `InstructorOnboarding`, `LifeguardOnboarding`, `AssistantOnboarding`) | Each onboarding subclass decides which staff member to create | Console |
| Factory Method | `checkin.AttendeeRegistration` (+ `LessonRegistration`, `CompetitionRegistration`, `CampRegistration`) | Each check-in subclass decides which attendee to create | Console |
| Abstract Factory | `gear.GearFactory` (+ `BeginnerGearFactory`, `AdvancedGearFactory`) | Wetsuit and leash that match each other and the skill level | Web, console |
| Abstract Factory | `events.EventKitFactory` (+ `CompetitionKitFactory`, `CommunityKitFactory`) | Registration form and scoring that belong to the same kind of event | Web, console |
| Builder | `rental.RentalOrderBuilder`, `events.CompetitionEvent.Builder` | Objects with many optional parts that are validated in `build()` | Web, console |
| Prototype | `lessons.LessonPlan` (`copy()`) | Copying an approved lesson plan before changing it | Console |
| Prototype | `messaging.MessageTemplate` (`clone()`) | Copying approved message templates before filling them in | Web, console |
| Adapter | `weather.MarineForecastConditions` → `weather.marineapi.MarineForecastClient` | Translating the simulated station feed into a metric beach report through `ConditionsService` | Web, console |
| Bridge | `notifications.Notification` (`BookingNotice`, `WeatherAlert`) × `DeliveryChannel` (`EmailChannel`, `SmsChannel`, `AppPushChannel`; the website records notices through `api.OutboxChannel`) | Any message type over any channel | Web, console |
| Composite | `catalog.CourseItem`, `Lesson`, `CourseBundle` | Programs made of lessons and nested programs | Web, console |
| Decorator | `catalog.CourseExtra` (`PrivateCoaching`, `VideoAnalysis`) | Stackable extras on any course | Web, console |
| Facade | `frontdesk.FrontDesk` | One call to book, check the weather or return a board | Web, console |
| Flyweight | `inventory.BoardModel`, `BoardModelCatalog` | Many boards sharing a few board model objects | Web, console |
| Proxy | `weather.CachedConditions` | Reuses recent reports and supports explicit refresh during weather review | Web, console |
| Observer | `booking.BookingSystem` → `booking.BookingObserver` | Notifies subscribers of slot, booking and cancellation events | Web, console |
| Strategy | `rental.RentalPricingStrategy` (`StandardRentalPricing`, `OffPeakRentalPricing`) | Swaps rental pricing calculations at runtime | Web, console |

Each GoF pattern has its own test in [PatternVerificationTest](src/test/java/com/tidebreaker/PatternVerificationTest.java).
Each test checks the property that separates the pattern from its simpler look-alike: for example, Prototype
copies share no lists, Flyweight boards share one model but keep their own ID and status, and the Proxy reuses
a fresh report for repeated lookups at the same beach. The full write-ups are in
[structural-patterns.md](../docs/structural-patterns.md), [behavioral-patterns.md](../docs/behavioral-patterns.md) and
[section-5-prototype.md](../docs/section-5-prototype.md). The implementation scope of each architectural
example is described in [architectural-patterns.md](../docs/architectural-patterns.md).

### Application workflow

- Onboarded instructors are assigned to lesson plans, and check-in uses the lesson plan's instructor.
- Booking confirmations fill in the placeholders of the approved message templates.
- `FrontDesk.bookLesson` delegates slot and forecast checks to the booking system, then sends a notice after the lesson and its rental are confirmed.
- The weather-event subscriber calls `FrontDesk.reviewWeather()` to refresh conditions, cancel unsafe active bookings for the affected beach, and send simulated alerts. The compatibility method `FrontDesk.weatherCheck()` delegates to that review and returns only the cancelled bookings.

## Build and run

The build, run, test and console demonstration commands are in the root README:
[Run the application](../README.md#run-the-application).

## Local web application

`com.tidebreaker.api.http.TidebreakerServer` serves the `frontend/` pages and a JSON API from one
server (built-in Java `HttpServer`, same origin, no CORS). Locally it listens on localhost only. It
handles one request at a time.

When the `PORT` environment variable is set (as hosting platforms such as Railway do), the server uses
that port and listens on all network interfaces instead. `--port` still takes precedence. An invalid
port is reported at startup with exit code 2.

**Shared demo password.** When `TIDEBREAKER_DEMO_PASSWORD` is set, every page and API call asks for
that password through the browser's sign-in prompt (HTTP Basic authentication; any user name works).
When it is not set, or is blank, access is open, both locally and when hosted.
`GET /health` always answers `{"status":"ok"}` without a password and returns no data, for the hosting
platform's health check. Keep the password in the platform's environment settings, never in the repository.

**Hosting.** The Railway setup (volume, replicas, start command, variables) is in
[DEPLOYMENT.md](../docs/DEPLOYMENT.md).

### Data

- **Seed catalogue:** `src/main/resources/seed/catalog.json`. Lessons, schedule and capacities, instructors,
  board models and individual boards, rental periods and options, package compositions, extras,
  events with seed competition results, beaches and their starting surf conditions. Entries refer to each
  other by ID, and the catalogue is validated at startup (unknown references, unqualified instructors and
  duplicate slots are rejected).
- **Runtime state:** `data/runtime/state.json` (ignored by git). It holds a copy of the seed it started
  from and a journal of every successful change: lesson bookings, cancellations, rentals, returns,
  event registrations, package purchases and local weather updates. Rejected requests are never written.
- **Restoring:** on startup the journal is replayed through the same Java workflows (`FrontDesk`,
  `BookingSystem`, `RentalPackages`, `EquipmentInventory`, the event kits and the weather adapter).
  Booking numbers, remaining places, checked-out boards, weather cancellations and notices therefore
  come back exactly as they were, under the same validation rules. Each replayed step must reproduce
  its original ID, otherwise the server refuses to start and explains how to reset.
- **Safe writes:** the state is written to a temporary file and moved into place atomically. A lock
  file stops two servers from using the same folder.
- **Failed saves:** if a change cannot be saved, the request gets a 503 and the server stops with exit
  code 1 instead of serving the unsaved change. The details are in the server log. Starting the server
  again restores the last saved state.
- **Size limit:** the journal holds at most 2,000 changes (`SurfSchoolService.MAX_SAVED_CHANGES`),
  because it is rewritten on every change and replayed on startup. After that, changes are refused
  with a 503 while pages keep working, until the data is reset.
- **Reset:** start once with `--reset-data`, or stop the server and delete `data/runtime/state.json`.
  On startup, new board models and their stock are appended to the saved catalogue. Other seed changes
  take effect after a reset.

### API

| Method and path | Purpose | Java behind it |
| --- | --- | --- |
| `GET /api/lessons` | Lesson types with their schedule, remaining places and current safety | `BookingSystem.remainingPlaces`, `CachedConditions` |
| `POST /api/bookings` | Book a lesson: `{slotId, name, channel: EMAIL/SMS/APP, email?, phone?}` | `FrontDesk.bookLesson` |
| `POST /api/bookings/{id}/cancel` | Cancel a lesson; frees the place and board | `BookingSystem.cancel` |
| `GET /api/equipment` | Board models, boards per model, availability, rental periods and options | `EquipmentInventory`, `BoardModelCatalog` |
| `GET /api/rentals/quote?modelId&tier&insurance&wetsuitAndLeash&offPeak` | Price a rental without renting | `RentalOrderBuilder`, pricing strategies |
| `POST /api/rentals` | Rent a free board of a model: `{modelId, tier, name, insurance, wetsuitAndLeash, offPeak}` | `RentalPackages.rentBoard` |
| `POST /api/rentals/{id}/return` | Return a rented board: `{conditionOk}` (default true) | `BoardRental.returnBoard` |
| `GET /api/packages` | Packages with composition, price and hours | `CourseBundle` (Composite) |
| `GET /api/packages/{id}/quote?privateSessions&videoAnalysis` | Price a package with extras | `PrivateCoaching`, `VideoAnalysis` (Decorator) |
| `POST /api/packages/{id}/purchase` | Save a demo purchase with `{name, privateSessions, videoAnalysis}` | `SurfSchoolService` uses the same package calculation as the quote |
| `GET /api/events` | Events and registration counts | `CompetitionEvent.Builder` validates competitions |
| `GET /api/events/{id}/results` | Competition standings (404 for community events) | `CompetitionKitFactory.standings` |
| `POST /api/events/{id}/register` | Register a participant: `{name}` | the event kit's `RegistrationForm` |
| `GET /api/conditions` | Local surf conditions per beach | `MarineForecastConditions` (Adapter) via `CachedConditions` (Proxy) |
| `POST /api/conditions` | Publish a local reading `{beachId, waveFeet, windKnots}` and review bookings | `EventBus` → `FrontDesk.reviewWeather` |
| `GET /api/bookings` | Saved lessons, rentals, registrations, package purchases and notices. Contact details are omitted. | |
| `GET /health` | Health check for the hosting platform, no password needed | |

Errors are JSON `{"error": "..."}` with 400 (invalid input), 404 (unknown ID), 409 (full slot, no free
board, already cancelled or returned), 415 (POST without a JSON body), 503 (a change
could not be saved and the server is restarting, or the journal limit is reached) or 500. Without the
demo password, when one is set, the server answers 401.

### Supported workflows

Browse lessons by level and book a time (a matching board, wetsuit and leash are reserved and a
confirmation notice is recorded). Current surf conditions can trigger a warning during online booking.
A later weather review can still cancel an affected session. Cancel a booking. Rent a board for an hour, a day or a week, with
insurance, a matching wetsuit and leash, and off-peak pricing, and return it. Price and buy a demo package with
private coaching and video analysis. Register for an event and view competition results. Publish a
local weather reading: Java cancels lessons that are no longer safe and records weather notices. All
of it is visible on My Bookings and survives a restart.

### Limitations

- Weather is the local simulated marine provider, not live data. Email, SMS and app notifications are
  simulated: they are recorded as notices instead of being sent.
- No customer accounts: anyone who can open the site sees every saved reservation (names only) and
  can cancel or return any of them. Use fictional names and contact details in the demo.
- Package purchases produce a saved ticket. Payment processing and choosing dates for package sessions
  are outside the demo. Withdrawing an event registration, entering scores, completing a lesson and
  returning a repaired board to service are also outside the web workflow.
- One server per data folder, so the hosted service runs as a single replica (see [DEPLOYMENT.md](../docs/DEPLOYMENT.md)).
  If the server cannot be reached, the pages say so instead of showing sample data.
