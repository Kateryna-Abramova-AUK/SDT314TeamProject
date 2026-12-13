# Architectural Design Patterns

Tidebreaker runs as a single Java application. The sections describe the architectural roles in the console
demo and web application, including where the code illustrates a boundary within the same process.

---

## 1. Layered Architecture

### Purpose and Design Improvement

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

### Scenario

1. The front desk requests a forecast.
2. `FrontDesk` calls the `ConditionsService` application boundary.
3. `MarineForecastConditions` translates provider data.
4. `MarineForecastClient` provides the infrastructure response.

### Java Code

The principal packages are `architecture/mvc/`, `api/http/`, `api/`, `frontdesk/`, `booking/`,
`inventory/`, `catalog/`, `rental/`, `weather/` and `persistence/`.

---

## 2. Client-Server

### Purpose and Design Improvement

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

### Scenario

- The console demo opens a slot and submits a booking through `BookingClient`.
- The browser submits a booking to `POST /api/bookings`. The Java server applies the booking rules and
  returns a JSON response.

### Java Code

The console example uses `BookingApi`, `InMemoryBookingServer` and `BookingClient` in
`architecture/clientserver/`. The HTTP application uses `TidebreakerServer` and `ApiHandler` in `api/http/`.

---

## 3. MVC

### Purpose and Design Improvement

**Why this pattern.** User-interface formatting and request handling should not be placed inside domain classes.
MVC separates model state, user actions and display.

**How the pattern solves it.** `BookingSystem` owns the booking model. For console lesson booking,
`BookingController` handles the action through `BookingClient` and calls `BookingView` to display the
confirmation. `ConsoleBookingView` implements the view.

```
Console ──► BookingController ──► BookingClient ──► booking workflow
                    └──► BookingView.showConfirmation(...)
```

### Scenario

The console asks the controller to book a customer. The controller receives a `BookingSummary` from
`BookingClient.bookLesson(...)` and passes its `Confirmation` to the view. This MVC example covers console
lesson booking.

### Java Code

Package `architecture/mvc/`: `BookingController`, `BookingView`, `ConsoleBookingView`.

---

## 4. Microservices as an architectural example

### Purpose and Design Improvement

**Why this pattern is discussed.** A microservices design allows business capabilities to be independently
deployed. Tidebreaker's booking, inventory, rental, notification and weather packages illustrate possible
boundaries for that design.

**Problem addressed by the pattern.** In a single deployable application, changing one capability requires
releasing the whole application.

**Current implementation.** Tidebreaker is packaged as one Java application JAR with Gson as a runtime
dependency. One Railway service runs that JAR, serves the frontend and JSON API, and uses the `/data`
volume for runtime data. The business packages share a JVM and a release. Independent deployment and
scaling of those packages are outside the implemented scope. [Railway deployment](DEPLOYMENT.md)

| Business capability | Current Java package | Example boundary |
| --- | --- | --- |
| Booking | `booking/` | `BookingSystem`, `Confirmation` |
| Inventory | `inventory/` | `EquipmentInventory` |
| Rental | `rental/` | `RentalOrderBuilder`, `RentalPricingStrategy` |
| Customer messages | `notifications/`, `messaging/` | `Notification`, `DeliveryChannel` |
| Weather | `weather/` | `ConditionsService`, `SurfReport` |

### Scenario

When the user books a lesson, `FrontDesk` coordinates booking and inventory through Java calls in the
same process. A change to either package is deployed through the same Railway service.

### Java Code

The packages in the table illustrate the current module boundaries. `railpack.json` defines the single
application build and start command. [Railpack configuration](../railpack.json)

---

## 5. Event-Driven Architecture

### Purpose and Design Improvement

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

### Scenario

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

### Java Code

Package `architecture/event/`: `DomainEvent`, `EventListener`, `EventBus`.
