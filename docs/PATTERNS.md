# Tidebreaker design patterns and architecture

The integrated application demonstrates ten creational, seven structural, and two behavioral examples. The architecture section covers the implemented patterns and the microservices design example. See the [project README](../README.md) for setup, API, and deployment.

- [Pattern catalogue](#pattern-catalogue)
- [Creational patterns and examples](#creational-patterns-and-examples)
- [Structural patterns](#structural-patterns)
- [Behavioral patterns](#behavioral-patterns)
- [Architectural patterns](#architectural-patterns)

## Pattern catalogue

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

[PatternVerificationTest](../tidebreaker-app/src/test/java/com/tidebreaker/PatternVerificationTest.java) checks pattern behavior. [BookingLifecycleTest](../tidebreaker-app/src/test/java/com/tidebreaker/BookingLifecycleTest.java) covers integrated front desk workflows.

### Application workflow

- Onboarded instructors are assigned to lesson plans, and check-in uses the lesson plan's instructor.
- Booking confirmations fill in the placeholders of the approved message templates.
- `FrontDesk.bookLesson` delegates slot and forecast checks to the booking system for desk bookings. The web API uses `FrontDesk.reserveLesson` for bookings that can proceed with a weather warning. Both paths send a notice after the lesson and its rental are confirmed.
- The weather-event subscriber calls `FrontDesk.reviewWeather()` to refresh conditions, cancel unsafe active bookings for the affected beach, and send simulated alerts. The compatibility method `FrontDesk.weatherCheck()` delegates to that review and returns only the cancelled bookings.

## Creational patterns and examples

The [canonical application](../tidebreaker-app/src/main/java/com/tidebreaker) contains all ten examples in the catalogue. Two standalone examples show how the design evolved.

- [Gear Abstract Factory](../src/abstractfactory/gear) previously created a surfboard as part of the gear family. The integrated `GearFactory` makes a wetsuit and leash, and `EquipmentInventory` supplies boards.
- [Rental Builder](../src/builder/rental) previously priced orders and offered a fixed beginner package. The integrated builder delegates pricing to `RentalPricingStrategy`, and `RentalPackages` combines a `GearKit` with an inventory board.

### Prototype

#### 5.1 LessonPlan (Surfing and Training)

##### Step 1: Purpose and Design Improvement

**Why this pattern.** Instructors reuse an approved lesson plan for several sessions. Each session needs its
own title and instructor and may need changes to its drills or safety checks.

**Problem in a design without Prototype.** If two sessions share the same plan object, editing one session
also changes the master. Rebuilding each plan from scratch requires repeating the drills and safety checks.

**How the pattern solves it.** `LessonPlan` implements `Copyable<LessonPlan>`. Its `copy()` method uses a
private copy constructor that copies the fields and puts the drill and safety-check entries into separate
lists. `LessonPlanRegistry.register(key, template)` stores a copy and `create(key)` returns a fresh copy
of the stored template.

| Aspect | Before | After |
| --- | --- | --- |
| Maintainability | Instructors repeat the same drills and checks | A master plan defines them once |
| Flexibility | Editing a shared plan affects other sessions | Each session can change its title, instructor, drills or checks |
| Reusability / organization | Sessions share a mutable object | The registry provides an independent plan for each session |

##### Step 2: Scenario

- `TidebreakerApp` registers a beginner plan with beach pop-up practice, whitewater paddling, a rip current
  briefing and a leash and board inspection.
- The app creates the Saturday 09:00 plan from the `beginner` template and assigns instructor Leo.
- **Role of the pattern.** Reuse the approved plan while keeping session-specific edits local to its copy.

##### Step 3: Java Code

The maintained example uses `Copyable`, `LessonPlan` and `LessonPlanRegistry` in the `lessons/` package.
The example runs in `TidebreakerApp`. [Maintained lesson-plan source](../tidebreaker-app/src/main/java/com/tidebreaker/lessons)

#### 5.2 MessageTemplate (Customer Service)

##### Step 1: Purpose and Design Improvement

**Why this pattern.** Customer Service reuses approved wording for booking confirmations and weather alerts.
Each message still needs the details of the individual booking.

**Problem in the original code.** Each agent writes messages from scratch or changes a shared template directly:

```java
// original design
MessageTemplate weather = new MessageTemplate("Change of plans", "Dear customer,", "Regards");
weather.addLine("Your lesson is cancelled.");      // every agent words this differently

MessageTemplate forBen = sharedWeatherTemplate;    // not a copy, the same object
forBen.addLine("Your deposit carries over.");      // now every later customer gets Ben's note
```

The tone drifts from agent to agent, and a note meant for one customer can reach everyone who receives that template afterwards.

**How the pattern solves it.** `MessageTemplate` implements `Cloneable` (a second prototype style, different from the copy constructor in 5.1). `clone()` copies the object and then gives the copy its own list of lines. A `MessageLibrary` keeps the approved templates, and `create(key)` returns a fresh copy, so an agent can personalize it without touching the approved wording.

| Aspect | Before | After |
| --- | --- | --- |
| Maintainability | The wording is retyped by each agent | One approved template per message type |
| Flexibility | A personal note means changing the shared object or starting again | Copy, then add only the note |
| Reusability / organization | Edits leak into later messages | Each message owns an independent copy |

##### Step 2: Scenario

- `BookingNotice` and `WeatherAlert` request copies of their approved templates.
- Both messages fill in the customer's name, service and time slot. The booking notice adds its reference.
- The weather alert adds the current conditions and cancellation details to its copy.
- **Role of the pattern:** clone an approved template for each message instead of rewriting or sharing it.

##### Step 3: Java Code

The maintained `messaging/` package contains `MessageTemplate` and `MessageLibrary`.
`BookingNotice` and `WeatherAlert` use them from the `notifications/` package.
[Maintained message-template source](../tidebreaker-app/src/main/java/com/tidebreaker/messaging)

## Structural patterns

All code is in the application `tidebreaker-app/` (`src/main/java/com/tidebreaker/`). Packages are named after business areas; the
patterns are applied inside them. `TidebreakerApp` runs the whole day and shows every pattern in use.

---

### 1. Adapter: Marine forecast feed (Safety / Front Desk)

#### Step 1: Purpose and Design Improvement

**Why this pattern.** Booking and safety checks need surf conditions by beach in metric units. The marine
provider's simulated feed identifies locations by station code and reports measurements in feet and knots.
`MarineForecastClient` is an in-process simulator backed by local observations. The application makes no
external weather API calls.

**Problem in a design without Adapter.** Each caller would need to fetch and convert the station observation.

```java
// Hypothetical conversion at the point of use
String raw = marineClient.fetchObservation("NB-042");          // station codes, not beach names
double feet = Double.parseDouble(raw.split(";")[0].replace("WVHT=", "").replace("ft", ""));
double meters = feet * 0.3048;                                  // repeated in booking, desk and safety code
```

Repeating this code would spread the station mapping, the text format and both unit conversions across
booking and weather review.

**How the pattern solves it.** The school defines its own interface, `ConditionsService.currentReport(beach)`, which returns a `SurfReport`
in metres and km/h. `MarineForecastConditions` implements that interface and translates calls for the provider's
`MarineForecastClient` by mapping the beach to a station, calling `fetchObservation(stationCode)`,
parsing `WVHT` and `WSPD` and converting feet to metres (× 0.3048) and knots to km/h (× 1.852).

| Aspect | Before | After |
| --- | --- | --- |
| Maintainability | Parsing and conversions copied in many classes | One class knows the provider's format |
| Flexibility | Changing provider means editing all callers | Write a new class that implements `ConditionsService` |
| Code organization | Provider details spread across callers | Simulator and translation have separate classes |

#### Step 2: Scenario

- Booking and weather review request the report through `ConditionsService`.
- A report for North Beach uses station `NB-042`. An observation of `WVHT=3.0ft;WSPD=9kt` becomes
  0.9144 metres of wave height and 16.668 km/h of wind.
- **Role of the pattern.** Translate the simulator's station-based feed into the school's beach-based report.

```
FrontDesk ──► ConditionsService ◄── MarineForecastConditions ──► MarineForecastClient (simulator)
```

#### Step 3: Java Code

The `weather/` package contains `ConditionsService`, `SurfReport` and `MarineForecastConditions`.
`MarineForecastClient` is in `weather/marineapi/`.
[Maintained weather source](../tidebreaker-app/src/main/java/com/tidebreaker/weather)

---

### 2. Bridge: Customer notifications (Customer Service)

#### Step 1: Purpose and Design Improvement

**Why this pattern.** Customers receive different kinds of message (booking notices, urgent weather alerts) and choose how to receive
them (email, SMS, app push). The two choices vary independently.

**Problem in the original code.** One class per combination:

```java
// original design
class BookingEmail { ... }    class BookingSms { ... }    class BookingPush { ... }
class WeatherEmail { ... }    class WeatherSms { ... }    class WeatherPush { ... }
```

Two message types × three channels = six classes, with SMS shortening and email formatting repeated in each. One new channel
(e.g. WhatsApp) would mean one new class for every message type.

**How the pattern solves it.** The abstraction `Notification` (what to say) holds a reference to the implementation
`DeliveryChannel` (how to deliver it). `BookingNotice` and `WeatherAlert` only build the subject and body; `EmailChannel`, `SmsChannel` and
`AppPushChannel` only handle delivery. Any notice can go through any channel, and the channel comes from the customer's preference.

| Aspect | Before | After |
| --- | --- | --- |
| Maintainability | Channel formatting duplicated per message type | Each channel's rules in one class |
| Flexibility | New channel = N new classes | New channel = 1 class; works with every notice |
| Reusability | Combinations fixed at compile time | Combination chosen at runtime (`Contact.preferredChannel()`) |

#### Step 2: Scenario

- A booking notice goes out after every booking; an urgent weather alert goes out when a session is cancelled.
- Anna wants SMS (max 160 characters), Maya wants email, Jonas wants app push.
- Message wording comes from the approved templates (`MessageLibrary`).
- **Role of the pattern:** separate *what* is sent from *how* it is delivered so both can grow independently.

```
Notification ──────────has-a──────────► DeliveryChannel
 ├─ BookingNotice                        ├─ EmailChannel
 └─ WeatherAlert                         ├─ SmsChannel
                                         └─ AppPushChannel
```

#### Step 3: Java Code

Package `notifications/`: `Notification`, `BookingNotice`, `WeatherAlert`, `DeliveryChannel`, `EmailChannel`, `SmsChannel`,
`AppPushChannel`, `Contact`.

---

### 3. Composite: Course catalog (Surfing and Training)

#### Step 1: Purpose and Design Improvement

**Why this pattern.** The school sells single lessons, but also programs made of lessons ("Beginner Camp") and programs that contain other
programs ("Surf and Yoga Weekend" contains the Beginner Camp).

**Problem in the original code.** Lessons and programs were different types, so every calculation had to check the type:

```java
// original design
double total = 0;
for (Object item : program.getItems()) {
    if (item instanceof Lesson l)       total += l.getPrice();
    else if (item instanceof Camp c)    for (Lesson l : c.getLessons()) total += l.getPrice();  // only one level deep
}
```

The type checks were repeated for price, hours and printing, and only worked to a fixed depth.

**How the pattern solves it.** `Lesson` (leaf) and `CourseBundle` (composite) both implement `CourseItem`. A bundle holds any
`CourseItem`s and calculates `price()`, `hours()` and `outline()` by asking its children, then applies its own discount. Nesting depth no
longer matters, and client code treats one lesson and a whole program the same way.

| Aspect | Before | After |
| --- | --- | --- |
| Maintainability | `instanceof` checks in every calculation | Each class calculates its own part |
| Flexibility | Fixed nesting depth | Programs can be nested to any depth |
| Reusability | Separate code for lessons and programs | One `CourseItem` interface for both |

#### Step 2: Scenario

- Beginner Camp = 3 lessons, 10% off. Surf and Yoga Weekend = Beginner Camp + 2 yoga lessons, 15% off.
- Sales staff need the total price, total hours and a breakdown for any item.
- **Role of the pattern:** build programs as trees and treat a single lesson and a whole program the same way.

```
CourseItem
 ├─ Lesson            (leaf)
 └─ CourseBundle      (contains CourseItems)
```

#### Step 3: Java Code

Package `catalog/`: `CourseItem`, `Lesson`, `CourseBundle`.

---

### 4. Decorator: Course extras (Sales)

#### Step 1: Purpose and Design Improvement

**Why this pattern.** Customers add extras to any lesson or program: private coaching and video analysis, in any combination.

**Problem in the original code.** Extras were either subclasses or flags:

```java
// original design
class BeginnerCampWithVideo extends BeginnerCamp { ... }
class BeginnerCampWithVideoAndPhotos extends BeginnerCamp { ... }   // one class per combination
// or
if (hasVideo) price += 40; if (hasPhotos) price += 25; if (hasCoaching) ...   // in every course class
```

Subclasses multiply with every combination; flags put every extra's rules inside every course class.

**How the pattern solves it.** `CourseExtra` implements `CourseItem` and wraps another `CourseItem`. `PrivateCoaching` and
`VideoAnalysis` add their own price, hours and line to the outline, then delegate to the wrapped item. Extras stack at runtime:
`new VideoAnalysis(new PrivateCoaching(beginnerCamp, 2))`. Because extras are `CourseItem`s too, they work
with single lessons and bundles from section 3.

| Aspect | Before | After |
| --- | --- | --- |
| Maintainability | Extras' rules spread across course classes | One small class per extra |
| Flexibility | Combinations fixed by subclasses | Any combination, chosen per order |
| Reusability | Extra written for one course type | Every extra works on every `CourseItem` |

#### Step 2: Scenario

- Maya buys the Beginner Camp plus 2 private coaching sessions and video analysis.
- The total price and hours must include the extras, and the breakdown must list them.
- **Role of the pattern:** add responsibilities to a course object at runtime without changing course classes.

#### Step 3: Java Code

Package `catalog/`: `CourseExtra`, `PrivateCoaching`, `VideoAnalysis` (wrapping `CourseItem`).

---

### 5. Facade: Front desk booking (Front Desk)

#### Step 1: Purpose and Design Improvement

**Why this pattern.** Booking one lesson involves six subsystems: the booking calendar, gear kits, rental orders, the board inventory,
surf conditions and customer notifications. Desk staff should not have to know all of them.

**Problem in the original code.** The desk screen called every subsystem itself, in the right order:

```java
// original design
Confirmation c = BookingSystem.getInstance().book(name, service, slot);
GearKit kit = GearKit.forLevel(level);
RentalOrder order = RentalPackages.fromKit(name, PricingTier.HOURLY, kit).addInsurance().build();
String board = EquipmentInventory.getInstance().checkOutBoardFor(level);
SurfReport r = conditions.currentReport(beach);
new BookingNotice(c, messages, contact.preferredChannel()).sendTo(contact);
// ...and the same again, reversed, for weather cancellations, in every screen that books
```

Every screen (front desk, phone desk, app) repeated this sequence; a missed step meant a booking without a board or a customer with no confirmation.

**How the pattern solves it.** `FrontDesk` offers three simple operations: `bookLesson(...)`, `weatherCheck()` and `returnBoard(...)`.
Inside, it coordinates all subsystems in the correct order. The subsystems are unchanged and still available for special cases.

| Aspect | Before | After |
| --- | --- | --- |
| Maintainability | Booking workflow copied in each screen | Workflow in one place |
| Code organization | Screens depend on 6+ subsystems | Screens depend on `FrontDesk` only |
| Reliability | Steps can be forgotten or reordered | Steps always run in the same order |

#### Step 2: Scenario

- Staff book Anna and Maya (beginner) and Jonas (advanced) with one call each; Ben is refused when the slot is full.
- At midday the swell builds; one `weatherCheck()` cancels the unsafe beginner bookings, frees their slots and boards, and alerts the customers.
- **Role of the pattern:** give staff one simple interface to a complex set of subsystems.

```
              ┌──► BookingSystem      ┌──► EquipmentInventory
FrontDesk ────┼──► GearKit / Rental   ├──► ConditionsService
              └──► MessageLibrary     └──► Notification
```

#### Step 3: Java Code

Package `frontdesk/`: `FrontDesk`, `BookingSummary`.

---

### 6. Flyweight: Board fleet (Equipment Rental)

#### Step 1: Purpose and Design Improvement

**Why this pattern.** The console demo registers 80 rental boards across 3 models. Boards of the same
model share a specification. Each board has its own ID and availability.

**Problem in the original code.** Each board object stored its full specification:

```java
// original design
for (int i = 1; i <= 40; i++) {
    boards.add(new Board("SC-" + i, "Soft-top Cruiser", 9.0, 80, "foam", SkillLevel.BEGINNER));  // 40 copies of the same data
}
```

The same model data was duplicated for every board, and correcting a model's specification meant updating every copy.

**How the pattern solves it.** `BoardModel` holds the shared, immutable data (intrinsic state: name, length, volume, construction,
level). `BoardModelCatalog.model(...)` returns the existing object for a model name instead of creating a new one. `EquipmentInventory`
stores only what is unique per board (extrinsic state: ID and status) plus a reference to the shared model.

| Aspect | Before | After |
| --- | --- | --- |
| Memory | 80 specification objects | 3 shared `BoardModel` objects |
| Maintainability | Fixing a spec means editing every board | Fix it once in the shared model |
| Code organization | Shared and per-board data mixed | Shared data in `BoardModel`, per-board data in the inventory |

#### Step 2: Scenario

- Fleet: 40 Soft-top Cruisers, 20 Foam Funboards, 20 Performance Thrusters.
- The front desk assigns the first free board suited to the customer's level.
- **Role of the pattern:** share one model object between many boards and keep per-board state outside it.

#### Step 3: Java Code

The `inventory/` package contains `BoardModel`, `BoardModelCatalog` and `EquipmentInventory`.
`RentalPackages.rentLessonKit(...)` uses `availableBoardFor(...)` and issues the board through `checkOut(...)`.

---

### 7. Proxy: Cached surf conditions (Safety / Front Desk)

#### Step 1: Purpose and Design Improvement

**Why this pattern.** Booking repeatedly asks for conditions at the same beach. A proxy demonstrates how
Tidebreaker can reuse recent observations between lookups. The console and web workflows use a 30-minute
cache with the simulated provider.

**Problem in a design without Proxy.** Each lookup would call the adapter and fetch another observation.

```java
// An uncached report lookup
SurfReport r = new MarineForecastConditions(client).currentReport(beach);
```

**How the pattern solves it.** `CachedConditions` implements `ConditionsService` and wraps the adapter.
`currentReport(beach)` reuses a report until it expires. `refreshReport(beach)` invalidates that beach's
entry, fetches a fresh report and caches it. `FrontDesk.reviewWeather()` uses this explicit refresh.

| Aspect | Before | After |
| --- | --- | --- |
| Provider calls | Every lookup fetches an observation | Repeated lookups use the cached observation until expiration or refresh |
| Flexibility | Caching would need changes in each caller | Added by wrapping; callers unchanged |
| Code organization | Caching mixed with business logic | Caching in its own class |

#### Step 2: Scenario

- Repeated booking lookups at a beach can use the same cached report.
- The morning review explicitly refreshes the report. At midday, a simulated observation changes and the
  weather event triggers another refresh.
- **Role of the pattern.** Control access to the underlying source through the same interface.

```
FrontDesk ──► ConditionsService ◄── CachedConditions ──wraps──► MarineForecastConditions ──► provider
```

#### Step 3: Java Code

Package `weather/`: `CachedConditions` (wraps any `ConditionsService`).

## Behavioral patterns

The maintained Java application demonstrates two GoF behavioral patterns, Observer and Strategy.
`CompetitionRegistration` creates a `CompetitionEntry` that verifies its assigned heat time at check-in. This is
part of the check-in Factory Method example. The GoF State pattern is outside the implemented scope.

---

### 1. Observer: Booking state changes (Booking / Front Desk)

#### Step 1: Purpose and Design Improvement

**Why this pattern.** Slot openings, confirmed bookings and cancellations are state changes that several parts of the school may need
to observe, without the booking system knowing which parts are interested.

**Problem in the original code.** The booking system would need direct calls to dashboards, audit logs and notification code:

```java
// original design
remaining.put(key, left - 1);
auditLog.record("BOOKED", customer, key);     // booking system knows the observer
dashboard.refresh(key);
```

Every new subscriber made `BookingSystem` depend on another concrete type. Publishing and business rules were coupled.

**How the pattern solves it.** `BookingSystem` maintains a list of `BookingObserver`s and publishes an immutable `BookingEvent`.
An observer implements one method, `bookingChanged(BookingEvent)`. The console demo registers a
`BookingActivityLog` and prints its entries at the end of the day. The web application subscribes through
`SurfSchoolService` to record cancellations and completions.

| Aspect | Before | After |
| --- | --- | --- |
| Maintainability | Booking logic calls each subscriber directly | Subscribers implement one interface |
| Flexibility | New subscriber requires editing `BookingSystem` | A subscriber registers at runtime |
| Coupling | Subject knows concrete consumers | Subject knows only `BookingObserver` |

#### Step 2: Scenario

- A slot opens, Anna and Maya book it, and midday weather cancels the beginner bookings.
- The activity log captures `SLOT_OPENED`, `BOOKED`, `CANCELLED` and `COMPLETED` events.
- `BookingSystem` remains responsible for availability. Observers react to the published events.
- **Role of the pattern:** let interested parts react to booking state changes without owning the booking workflow.

```
BookingSystem ──publishes──► BookingEvent
      │                           │
      └──► BookingObserver(s) ◄───┘
            └─ BookingActivityLog
```

#### Step 3: Java Code

The `booking/` package contains `BookingSystem`, `BookingObserver`, `BookingEvent` and `BookingActivityLog`.

---

### 2. Strategy: Rental pricing (Equipment Rental)

#### Step 1: Purpose and Design Improvement

**Why this pattern.** The rental desk needs to price the same equipment and extras at a standard or off-peak
rate. The hourly, daily or weekly tier applies to either rate.

**Problem in a design without Strategy.** The builder would have to handle every price rule itself.

```java
// Hypothetical pricing inside the builder
double total = base * tier.multiplier;
if (offPeak) {
    total *= 0.90;
}
```

Adding a price rule would require editing the builder, which already validates selections and assembles orders.

**How the pattern solves it.** `RentalPricingStrategy.apply(double basePrice)` calculates the total.
`RentalOrderBuilder.build()` validates the selections, sums their base prices, applies the selected
strategy and checks that the result is finite and non-negative. The builder defaults to
`StandardRentalPricing`, which multiplies the base price by the `PricingTier` multiplier
(hourly × 1, daily × 4, weekly × 20). `withPricingStrategy(...)` lets the caller supply
`OffPeakRentalPricing`, which uses the standard tier price and applies a 10% discount.

| Aspect | Before | After |
| --- | --- | --- |
| Maintainability | Multipliers are embedded in the builder | Each pricing rule is isolated |
| Flexibility | New promotion requires builder changes | Pass a new strategy to one order |
| Reusability | The pricing branches live inside order assembly | The same builder can use either calculation |

#### Step 2: Scenario

- In the console demo, Leo rents board `SC-03` with insurance at the hourly off-peak rate.
- The board costs $25 and insurance adds $12. The standard hourly total is $37.00. Applying
  the 10% discount gives $33.30.
- In the web application, the off-peak option selects the same strategy for rental quotes and reservations.
- **Role of the pattern:** select a pricing algorithm independently of the object that is being built.

```
RentalOrderBuilder
  └── RentalPricingStrategy
       ├── StandardRentalPricing
       └── OffPeakRentalPricing ──uses──► StandardRentalPricing
```

#### Step 3: Java Code

The `rental/` package contains `RentalPricingStrategy`, `StandardRentalPricing`,
`OffPeakRentalPricing`, `PricingTier` and `RentalOrderBuilder`. The walk-in example runs in
`TidebreakerApp`. `SurfSchoolService` selects the strategy for web requests.

## Architectural patterns

Tidebreaker runs as a single Java application. The sections describe the architectural roles in the console
demo and web application, including where the code illustrates a boundary within the same process.

---

### 1. Layered Architecture

#### Purpose and Design Improvement

**Why this pattern.** Layered architecture separates console output, application workflows, business rules and provider access.
Layered architecture assigns responsibilities to separate levels and keeps dependencies directed inward.

**Problem in an unlayered design.** Console output, HTTP request handling, booking, rental, inventory and provider details would be mixed in one class.
Changing provider parsing or adding an interface would spread across business workflows.

**How the pattern solves it.** The app separates presentation, application coordination, domain rules and
infrastructure. The separation is partial. The console workflows still print directly from
`StaffOnboarding`, `AttendeeRegistration` and `EventDesk`.

| Layer | Tidebreaker role | Examples |
| --- | --- | --- |
| Presentation | Console output and HTTP request handling | `TidebreakerApp`, `ConsoleBookingView`, `ApiHandler` |
| Application | Coordinates domain services | `FrontDesk`, `SurfSchoolService` |
| Domain | Business rules and state | `BookingSystem`, `RentalOrder`, `EquipmentInventory` |
| Infrastructure | Simulated forecast feed and JSON file storage | `MarineForecastClient`, `MarineForecastConditions`, `LocalStore` |

#### Scenario

1. The front desk requests a forecast.
2. `FrontDesk` calls the `ConditionsService` application boundary.
3. `MarineForecastConditions` translates provider data.
4. `MarineForecastClient` provides the infrastructure response.

#### Java Code

The principal packages are `architecture/mvc/`, `api/http/`, `api/`, `frontdesk/`, `booking/`,
`inventory/`, `catalog/`, `rental/`, `weather/` and `persistence/`.

---

### 2. Client-Server

#### Purpose and Design Improvement

**Why this pattern.** A client submits a booking through a contract while the server controls access to the
calendar.

**Problem.** If every channel has direct `BookingSystem` access, adding validation or authorization to one channel would create
inconsistent behavior.

**How the pattern solves it.** In the console example, `BookingClient` calls the `BookingApi` contract.
`InMemoryBookingServer` delegates to `FrontDesk` in the same JVM. In the web application, the browser sends
HTTP requests with JSON to `TidebreakerServer`. Its `ApiHandler` dispatches requests to `SurfSchoolService`.

```
Console: BookingClient ──► BookingApi ──► InMemoryBookingServer ──► FrontDesk
Web:     Browser ──HTTP/JSON──► TidebreakerServer / ApiHandler ──► SurfSchoolService
```

#### Scenario

- The console demo opens a slot and submits a booking through `BookingClient`.
- The browser submits a booking to `POST /api/bookings`. The Java server applies the booking rules and
  returns a JSON response.

#### Java Code

The console example uses `BookingApi`, `InMemoryBookingServer` and `BookingClient` in
`architecture/clientserver/`. The HTTP application uses `TidebreakerServer` and `ApiHandler` in `api/http/`.

---

### 3. MVC

#### Purpose and Design Improvement

**Why this pattern.** User-interface formatting and request handling should not be placed inside domain classes.
MVC separates model state, user actions and display.

**How the pattern solves it.** `BookingSystem` owns the booking model. For console lesson booking,
`BookingController` handles the action through `BookingClient` and calls `BookingView` to display the
confirmation. `ConsoleBookingView` implements the view.

```
Console ──► BookingController ──► BookingClient ──► booking workflow
                    └──► BookingView.showConfirmation(...)
```

#### Scenario

The console asks the controller to book a customer. The controller receives a `BookingSummary` from
`BookingClient.bookLesson(...)` and passes its `Confirmation` to the view. This MVC example covers console
lesson booking.

#### Java Code

Package `architecture/mvc/`: `BookingController`, `BookingView`, `ConsoleBookingView`.

---

### 4. Microservices as an architectural example

#### Purpose and Design Improvement

**Why this pattern is discussed.** A microservices design allows business capabilities to be independently
deployed. Tidebreaker's booking, inventory, rental, notification and weather packages illustrate possible
boundaries for that design.

**Problem addressed by the pattern.** In a single deployable application, changing one capability requires
releasing the whole application.

**Current implementation.** Tidebreaker is packaged as one Java application JAR with Gson as a runtime
dependency. One Railway service runs that JAR, serves the frontend and JSON API, and uses the `/data`
volume for runtime data. The business packages share a JVM and a release. Independent deployment and
scaling of those packages are outside the implemented scope. [Railway deployment](../README.md#deploy-on-railway)

| Business capability | Current Java package | Example boundary |
| --- | --- | --- |
| Booking | `booking/` | `BookingSystem`, `Confirmation` |
| Inventory | `inventory/` | `EquipmentInventory` |
| Rental | `rental/` | `RentalOrderBuilder`, `RentalPricingStrategy` |
| Customer messages | `notifications/`, `messaging/` | `Notification`, `DeliveryChannel` |
| Weather | `weather/` | `ConditionsService`, `SurfReport` |

#### Scenario

When the user books a lesson, `FrontDesk` coordinates booking and inventory through Java calls in the
same process. A change to either package is deployed through the same Railway service.

#### Java Code

The packages in the table illustrate the current module boundaries. `railpack.json` defines the single
application build and start command. [Railpack configuration](../railpack.json)

---

### 5. Event-Driven Architecture

#### Purpose and Design Improvement

**Why this pattern.** Weather reports and booking changes can trigger work in several independent components. Producers should publish
facts rather than call every consumer.

**Problem.** If `FrontDesk.weatherCheck()` directly updates dashboards, reservations, inventory and analytics, one workflow owns
all downstream behavior and becomes harder to extend.

**How the pattern solves it.** `EventBus` stores subscribers by event type and delivers each
`DomainEvent` synchronously on the publishing thread. Delivery is in-process. The web application's
JSON journal records the weather update operation for replay at startup. The bus itself keeps no event
history.

| Aspect | Before | After |
| --- | --- | --- |
| Coupling | Publisher calls every consumer | Publisher publishes a named fact |
| Flexibility | Add one call per consumer | Subscribe one listener |
| Coordination | Workflows call downstream services directly | Producers and consumers communicate through events |

#### Scenario

1. The lifeguard reports building swell.
2. `TidebreakerApp` publishes `WEATHER_CHANGED`.
3. The console listener logs the change. The review listener for the affected beach calls
   `FrontDesk.reviewWeather()`.
4. The review refreshes the report, cancels unsafe bookings, releases their places and boards, and
   issues simulated alerts. A local weather update in the web application triggers the same review.

```
TidebreakerApp ──publish──► EventBus ──► WEATHER_CHANGED listeners
                                        ├── console listener
                                        └── beach weather review ──► FrontDesk
```

#### Java Code

Package `architecture/event/`: `DomainEvent`, `EventListener`, `EventBus`.
