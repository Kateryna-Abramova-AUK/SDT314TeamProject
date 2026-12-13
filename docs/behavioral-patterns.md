# Behavioral Design Patterns

All code is in `tidebreaker-app/` (`src/main/java/com/tidebreaker/`). Packages are named after business areas; the
patterns are applied inside them. `TidebreakerApp` runs the whole day and shows every pattern in use.

---

## 1. Observer: Booking state changes (Booking / Front Desk)

### Step 1: Purpose and Design Improvement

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
An observer implements one method, `bookingChanged(BookingEvent)`. The demo attaches a console observer in `TidebreakerApp`; future
audit, dashboard or analytics subscribers can register without changing booking logic.

| Aspect | Before | After |
| --- | --- | --- |
| Maintainability | Booking logic calls each subscriber directly | Subscribers implement one interface |
| Flexibility | New subscriber requires editing `BookingSystem` | A subscriber registers at runtime |
| Coupling | Subject knows concrete consumers | Subject knows only `BookingObserver` |

### Step 2: Scenario

- A slot opens, Anna and Maya book it, and midday weather cancels the beginner bookings.
- The console observer reports every `SLOT_OPENED`, `BOOKED` and `CANCELLED` event.
- `BookingSystem` remains responsible for availability; observers only react to the event.
- **Role of the pattern:** let interested parts react to booking state changes without owning the booking workflow.

```
BookingSystem ──publishes──► BookingEvent
      │                           │
      └──► BookingObserver(s) ◄───┘
            └─ console event output
```

### Step 3: Java Code

Package `booking/`: `BookingSystem`, `BookingObserver`, `BookingEvent` (`SLOT_OPENED`, `BOOKED`, `CANCELLED`).

---

## 2. Strategy: Rental pricing (Equipment Rental)

### Step 1: Purpose and Design Improvement

**Why this pattern.** Rental totals can vary with pricing rules. Hourly, daily and weekly rates already vary by tier, and promotions
or member discounts can vary independently of the rental order contents.

**Problem in the original code.** Pricing choices were buried in `RentalOrderBuilder`:

```java
// original design
double base = board + wetsuit + leash;
return new RentalOrder(this, base * tier.multiplier); // every rule uses the same branch
```

Adding another promotion would require another conditional or a second copy of the build method. Pricing rules could not be supplied
per order.

**How the pattern solves it.** `RentalPricingStrategy` defines `apply(basePrice)`. `StandardRentalPricing` implements the selected
`PricingTier` multiplier, while `RentalOrderBuilder.withPricingStrategy(...)` allows an order to replace that rule at runtime.
The demo adds a 10% off-peak lambda to a valid rental.

| Aspect | Before | After |
| --- | --- | --- |
| Maintainability | Multipliers are embedded in the builder | Each pricing rule is isolated |
| Flexibility | New promotion requires builder changes | Pass a new strategy to one order |
| Reusability | Pricing cannot vary by order | Builder builds the common order, strategy calculates the total |

### Step 2: Scenario

- The standard hourly, daily and weekly tiers multiply a rental's item base.
- Leo uses a 10% off-peak strategy for a valid board-and-insurance rental.
- The order validation and item list stay unchanged; only the `apply(...)` calculation changes.
- **Role of the pattern:** select a pricing algorithm independently of the object that is being built.

```
RentalOrderBuilder
  └── RentalPricingStrategy
       ├── StandardRentalPricing
       └── off-peak lambda supplied by the caller
```

### Step 3: Java Code

Package `rental/`: `RentalPricingStrategy`, `StandardRentalPricing`, `RentalOrderBuilder.withPricingStrategy(...)`.
