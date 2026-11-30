# Structural Design Patterns

All code is in the application `tidebreaker-app/` (`src/main/java/com/tidebreaker/`). Packages are named after business areas; the
patterns are applied inside them. `TidebreakerApp` runs the whole day and shows every pattern in use.

---

## 1. Adapter: Marine forecast feed (Safety / Front Desk)

### Step 1: Purpose and Design Improvement

**Why this pattern.** Lessons depend on surf conditions. Tidebreaker buys forecasts from a regional marine provider whose client library
cannot be changed, and its interface does not match how the school works.

**Problem in the original code.** Every class that needed conditions called the provider directly and converted its data itself:

```java
// original design
String raw = marineClient.fetchObservation("NB-042");          // station codes, not beach names
double feet = Double.parseDouble(raw.split(";")[0].replace("WVHT=", "").replace("ft", ""));
double meters = feet * 0.3048;                                  // repeated in booking, desk and safety code
```

The station codes, the text format and the unit conversions (feet → metres, knots → km/h) were copied wherever conditions were needed.
If the provider changes its format, or the school changes provider, every copy has to change.

**How the pattern solves it.** The school defines its own interface, `ConditionsService.currentReport(beach)`, which returns a `SurfReport`
in metres and km/h. `MarineForecastConditions` implements that interface and translates calls for the provider's
`MarineForecastClient`: it maps the beach to a station, parses the text and converts the units. The rest of the app only uses `ConditionsService`.

| Aspect | Before | After |
| --- | --- | --- |
| Maintainability | Parsing and conversions copied in many classes | One class knows the provider's format |
| Flexibility | Changing provider means editing all callers | Write a new class that implements `ConditionsService` |
| Code organization | Provider details everywhere | Third-party code isolated in `weather.marineapi` |

### Step 2: Scenario

- The front desk checks conditions when it books a lesson, and again before the session.
- The school thinks in beach names, metres and km/h; the provider uses station codes, feet and knots.
- The provider's client library is third-party code and cannot be modified.
- **Role of the pattern:** `MarineForecastConditions` converts the provider's interface into the school's `ConditionsService`.

```
FrontDesk ──► ConditionsService ◄── MarineForecastConditions ──► MarineForecastClient (third-party)
```

### Step 3: Java Code

Package `weather/`: `ConditionsService`, `SurfReport`, `MarineForecastConditions`; package `weather/marineapi/`: `MarineForecastClient`.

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

**Why this pattern.** The school owns 80 rental boards but only 3 board models. Every board of a model has the same specification;
only the board ID and its status differ.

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

Package `inventory/`: `BoardModel`, `BoardModelCatalog`, `EquipmentInventory` (`registerBoard`, `checkOutBoardFor`, `describeBoard`).

---

## 7. Proxy: Cached surf conditions (Safety / Front Desk)

### Step 1: Purpose and Design Improvement

**Why this pattern.** The marine provider's API is slow and rate-limited, but the front desk asks for conditions on every booking and every
weather check. Conditions change slowly, so a report is good for about 30 minutes.

**Problem in the original code.** Every call went to the remote API:

```java
// original design
SurfReport r = new MarineForecastConditions(client).currentReport(beach);   // a network request for every booking
```

A busy morning used up the request quota, and every booking waited on the network.

**How the pattern solves it.** `CachedConditions` implements the same `ConditionsService` interface and wraps the real service. It
returns the stored report while it is younger than the maximum age, and only calls the real service when the report is missing or old.
`invalidate(beach)` forces a fresh reading when a lifeguard reports a change. `FrontDesk` cannot tell it is talking to a proxy.

| Aspect | Before | After |
| --- | --- | --- |
| Performance | 1 remote request per lookup | 2 remote requests for 5 lookups in the demo run |
| Flexibility | Caching would need changes in each caller | Added by wrapping; callers unchanged |
| Code organization | Caching mixed with business logic | Caching in its own class |

### Step 2: Scenario

- Three bookings and the morning check need conditions; only the first lookup reaches the provider.
- At midday the lifeguard radios that the swell is building; the desk invalidates the cache and the next check gets fresh data.
- **Role of the pattern:** control access to an expensive remote service through a stand-in with the same interface.

```
FrontDesk ──► ConditionsService ◄── CachedConditions ──wraps──► MarineForecastConditions ──► provider
```

### Step 3: Java Code

Package `weather/`: `CachedConditions` (wraps any `ConditionsService`).
