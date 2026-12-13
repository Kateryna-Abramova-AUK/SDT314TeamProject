# Behavioral Design Patterns

The maintained Java application demonstrates two GoF behavioral patterns, Observer and Strategy.
`CompetitionRegistration` creates a `CompetitionEntry` that verifies its assigned heat time at check-in. This is
part of the check-in Factory Method example. The GoF State pattern is outside the implemented scope.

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
An observer implements one method, `bookingChanged(BookingEvent)`. The console demo registers a
`BookingActivityLog` and prints its entries at the end of the day. The web application subscribes through
`SurfSchoolService` to record cancellations and completions.

| Aspect | Before | After |
| --- | --- | --- |
| Maintainability | Booking logic calls each subscriber directly | Subscribers implement one interface |
| Flexibility | New subscriber requires editing `BookingSystem` | A subscriber registers at runtime |
| Coupling | Subject knows concrete consumers | Subject knows only `BookingObserver` |

### Step 2: Scenario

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

### Step 3: Java Code

The `booking/` package contains `BookingSystem`, `BookingObserver`, `BookingEvent` and `BookingActivityLog`.

---

## 2. Strategy: Rental pricing (Equipment Rental)

### Step 1: Purpose and Design Improvement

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

### Step 2: Scenario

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

### Step 3: Java Code

The `rental/` package contains `RentalPricingStrategy`, `StandardRentalPricing`,
`OffPeakRentalPricing`, `PricingTier` and `RentalOrderBuilder`. The walk-in example runs in
`TidebreakerApp`. `SurfSchoolService` selects the strategy for web requests.
