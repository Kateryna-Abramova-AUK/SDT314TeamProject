# Structural Design Patterns

All code is in the application `tidebreaker-app/` (`src/main/java/com/tidebreaker/`). Packages are named after business areas; the
patterns are applied inside them. `TidebreakerApp` runs the whole day and shows every pattern in use.

---

## 1. Adapter: Marine forecast feed (Safety / Front Desk)

### Step 1: Purpose and Design Improvement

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

### Step 2: Scenario

- Booking and weather review request the report through `ConditionsService`.
- A report for North Beach uses station `NB-042`. An observation of `WVHT=3.0ft;WSPD=9kt` becomes
  0.9144 metres of wave height and 16.668 km/h of wind.
- **Role of the pattern.** Translate the simulator's station-based feed into the school's beach-based report.

```
FrontDesk ──► ConditionsService ◄── MarineForecastConditions ──► MarineForecastClient (simulator)
```

### Step 3: Java Code

The `weather/` package contains `ConditionsService`, `SurfReport` and `MarineForecastConditions`.
`MarineForecastClient` is in `weather/marineapi/`.
[Maintained weather source](../tidebreaker-app/src/main/java/com/tidebreaker/weather)

---

## 2. Bridge: Customer notifications (Customer Service)

### Step 1: Purpose and Design Improvement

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

### Step 2: Scenario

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

### Step 3: Java Code

Package `notifications/`: `Notification`, `BookingNotice`, `WeatherAlert`, `DeliveryChannel`, `EmailChannel`, `SmsChannel`,
`AppPushChannel`, `Contact`.

---

## 3. Composite: Course catalog (Surfing and Training)

### Step 1: Purpose and Design Improvement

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

### Step 2: Scenario

- Beginner Camp = 3 lessons, 10% off. Surf and Yoga Weekend = Beginner Camp + 2 yoga lessons, 15% off.
- Sales staff need the total price, total hours and a breakdown for any item.
- **Role of the pattern:** build programs as trees and treat a single lesson and a whole program the same way.

```
CourseItem
 ├─ Lesson            (leaf)
 └─ CourseBundle      (contains CourseItems)
```

### Step 3: Java Code

Package `catalog/`: `CourseItem`, `Lesson`, `CourseBundle`.

---

## 4. Decorator: Course extras (Sales)

### Step 1: Purpose and Design Improvement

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

### Step 2: Scenario

- Maya buys the Beginner Camp plus 2 private coaching sessions and video analysis.
- The total price and hours must include the extras, and the breakdown must list them.
- **Role of the pattern:** add responsibilities to a course object at runtime without changing course classes.

### Step 3: Java Code

Package `catalog/`: `CourseExtra`, `PrivateCoaching`, `VideoAnalysis` (wrapping `CourseItem`).

---

## 5. Facade: Front desk booking (Front Desk)

### Step 1: Purpose and Design Improvement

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

### Step 2: Scenario

- Staff book Anna and Maya (beginner) and Jonas (advanced) with one call each; Ben is refused when the slot is full.
- At midday the swell builds; one `weatherCheck()` cancels the unsafe beginner bookings, frees their slots and boards, and alerts the customers.
- **Role of the pattern:** give staff one simple interface to a complex set of subsystems.

```
              ┌──► BookingSystem      ┌──► EquipmentInventory
FrontDesk ────┼──► GearKit / Rental   ├──► ConditionsService
              └──► MessageLibrary     └──► Notification
```

### Step 3: Java Code

Package `frontdesk/`: `FrontDesk`, `BookingSummary`.

---

## 6. Flyweight: Board fleet (Equipment Rental)

### Step 1: Purpose and Design Improvement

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

### Step 2: Scenario

- Fleet: 40 Soft-top Cruisers, 20 Foam Funboards, 20 Performance Thrusters.
- The front desk assigns the first free board suited to the customer's level.
- **Role of the pattern:** share one model object between many boards and keep per-board state outside it.

### Step 3: Java Code

The `inventory/` package contains `BoardModel`, `BoardModelCatalog` and `EquipmentInventory`.
`RentalPackages.rentLessonKit(...)` uses `availableBoardFor(...)` and issues the board through `checkOut(...)`.

---

## 7. Proxy: Cached surf conditions (Safety / Front Desk)

### Step 1: Purpose and Design Improvement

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

### Step 2: Scenario

- Repeated booking lookups at a beach can use the same cached report.
- The morning review explicitly refreshes the report. At midday, a simulated observation changes and the
  weather event triggers another refresh.
- **Role of the pattern.** Control access to the underlying source through the same interface.

```
FrontDesk ──► ConditionsService ◄── CachedConditions ──wraps──► MarineForecastConditions ──► provider
```

### Step 3: Java Code

Package `weather/`: `CachedConditions` (wraps any `ConditionsService`).
