# Architectural Design Patterns

The Tidebreaker application is intentionally small, but its organization demonstrates five architectural patterns. The patterns can
coexist: business modules are layered, clients call an API, and domain changes can be communicated through events.

---

## 1. Layered Architecture

### Purpose and Design Improvement

**Why this pattern.** A single class should not mix console output, application workflows, business rules and third-party access.
Layered architecture assigns responsibilities to separate levels and keeps dependencies directed inward.

**Problem in an unlayered design.** `TidebreakerApp`, booking, rental, inventory and provider HTTP details would be mixed in one class.
Changing provider parsing or adding an interface would spread across business workflows.

**How the pattern solves it.** The app uses presentation (`TidebreakerApp` and MVC views), application (`FrontDesk`),
domain (`BookingSystem`, `CourseBundle`, `EquipmentInventory`) and infrastructure (`weather/marineapi`) roles.

| Layer | Tidebreaker role | Examples |
| --- | --- | --- |
| Presentation | Console entry point and MVC view | `TidebreakerApp`, `ConsoleBookingView` |
| Application | Coordinates domain services | `FrontDesk` |
| Domain | Business rules and state | `BookingSystem`, `RentalOrder`, `EquipmentInventory` |
| Infrastructure | External provider details | `MarineForecastClient`, `MarineForecastConditions` |

### Scenario

1. The front desk requests a forecast.
2. `FrontDesk` calls the `ConditionsService` application boundary.
3. `MarineForecastConditions` translates provider data.
4. `MarineForecastClient` provides the infrastructure response.

### Java Code

The package roles are `architecture/mvc/`, `frontdesk/`, `booking/`, `inventory/`, `catalog/`, `rental/`, and
`weather/marineapi/`.

---

## 2. Client-Server

### Purpose and Design Improvement

**Why this pattern.** Desktop, phone and future web clients should not manipulate `BookingSystem` directly. A client sends requests
through an API, and the server owns access to the calendar.

**Problem.** If every channel has direct `BookingSystem` access, adding validation or authorization to one channel would create
inconsistent behavior.

**How the pattern solves it.** `BookingApi` is the server contract. `InMemoryBookingServer` wraps `BookingSystem`, and
`BookingClient` exposes a client-facing request interface.

```
BookingClient ──► BookingApi ──► InMemoryBookingServer ──► BookingSystem
```

### Scenario

- A desk or app client opens a slot or submits a booking through `BookingClient`.
- The client does not know the internal map or singleton implementation.
- The server owns the real booking state and can later be replaced with a network implementation.

### Java Code

Package `architecture/clientserver/`: `BookingApi`, `InMemoryBookingServer`, `BookingClient`.

---

## 3. MVC

### Purpose and Design Improvement

**Why this pattern.** User-interface formatting and request handling should not be placed inside domain classes.
MVC separates model state, user actions and display.

**How the pattern solves it.** `BookingSystem` is the model, `BookingController` handles a booking request and
`BookingView`/`ConsoleBookingView` formats the response.

```
Client/UI ──► BookingController ──► BookingSystem (model)
                                      │
                                      └──► BookingView
```

### Scenario

A UI asks the controller to book a customer. The controller calls the model, receives a `Confirmation`, and sends it to the view.
The console view can be replaced by a web or GUI view without changing the model.

### Java Code

Package `architecture/mvc/`: `BookingController`, `BookingView`, `ConsoleBookingView`.

---

## 4. Microservices

### Purpose and Design Improvement

**Why this pattern.** Tidebreaker has several independently deployable business capabilities: booking, inventory, rentals,
notifications and weather. Microservice boundaries prevent one module from becoming a single undifferentiated service.

**Problem.** A monolith can grow until a catalog change forces a deployment of booking, weather and inventory code together.

**How the pattern solves it.** The current in-process application organizes these capabilities as module boundaries with explicit
facades. `BookingSystem`, `EquipmentInventory`, `FrontDesk`, `MessageLibrary` and `ConditionsService` are the seeds of separate
services. A later deployment can replace local calls with API or event adapters without rewriting domain classes.

| Candidate service | Current boundary | Shared contract |
| --- | --- | --- |
| Booking | `booking/` | `BookingSystem`, `Confirmation` |
| Inventory | `inventory/` | `EquipmentInventory` |
| Rental | `rental/` | `RentalOrderBuilder`, `RentalPricingStrategy` |
| Customer messages | `notifications/`, `messaging/` | `Notification`, `DeliveryChannel` |
| Weather | `weather/` | `ConditionsService`, `SurfReport` |

### Scenario

The Booking and Inventory services can scale independently while the Front Desk application coordinates the user workflow.

### Java Code

The business areas above are already package-separated and use explicit interfaces at important boundaries.

---

## 5. Event-Driven Architecture

### Purpose and Design Improvement

**Why this pattern.** Weather reports and booking changes can trigger work in several independent components. Producers should publish
facts rather than call every consumer.

**Problem.** If `FrontDesk.weatherCheck()` directly updates dashboards, reservations, inventory and analytics, one workflow owns
all downstream behavior and becomes harder to extend.

**How the pattern solves it.** `EventBus` stores subscribers by event type and publishes a `DomainEvent`. The demo publishes
`WEATHER_CHANGED` after a lifeguard reports a swell change; subscribers react asynchronously in concept and independently of the
publisher.

| Aspect | Before | After |
| --- | --- | --- |
| Coupling | Publisher calls every consumer | Publisher publishes a named fact |
| Flexibility | Add one call per consumer | Subscribe one listener |
| Coordination | Workflows call downstream services directly | Producers and consumers communicate through events |

### Scenario

1. The lifeguard reports building swell.
2. `TidebreakerApp` publishes `WEATHER_CHANGED`.
3. The event listener prints and future weather, booking, inventory or analytics listeners can react.
4. The existing weather check still performs the synchronous safety workflow.

```
TidebreakerApp ──publish──► EventBus ──► WEATHER_CHANGED listeners
                                        ├── console listener
                                        └── future notification/listener modules
```

### Java Code

Package `architecture/event/`: `DomainEvent`, `EventListener`, `EventBus`.
