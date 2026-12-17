# SDT314 Team Project: Tidebreaker Surf School

Tidebreaker is a surf school demo for lessons, board rentals, events, and packages. The [academic guide](docs/PATTERNS.md) collects the pattern catalogue, design explanations, and architecture examples.

- [Run the application](#run-the-application)
- [Website](#website)
- [Data and persistence](#data-and-persistence)
- [API](#api)
- [Deploy on Railway](#deploy-on-railway)
- [Demo limits](#demo-limits)
- [Repository layout](#repository-layout)

## Run the application

Use Java 17 or newer and Maven. Run the build and launch commands from the repository root.

**Build** (compiles and runs all tests):

```
mvn -f tidebreaker-app/pom.xml package
```

**Local web application** (the website and the Java API on one server). Start it, then open http://localhost:8080/:

```
java -cp tidebreaker-app/target/tidebreaker-app-1.0.0.jar com.tidebreaker.api.http.TidebreakerServer
```

The options are:

| Option | Effect | Default |
| --- | --- | --- |
| `--port N` | Port to listen on | 8080 or the value of `PORT` |
| `--data DIR` | Folder for saved data | `data/runtime` |
| `--frontend DIR` | Folder with the website | `frontend` or `../frontend` |
| `--reset-data` | Return to the seed catalogue, discarding saved bookings, rentals, registrations and package purchases | |

The server binds to localhost by default. With `PORT` set, it binds to all interfaces. `--port` takes precedence for the port number. An invalid port fails startup with exit code 2.

**Console demonstration** (one scripted day at the school):

```
java -jar tidebreaker-app/target/tidebreaker-app-1.0.0.jar
```

The console demonstration also runs without Maven, because it does not need the Gson library that the
web server uses. From the repository root, run these commands in Git Bash or another POSIX shell.

```
cd tidebreaker-app
javac -d out $(find src/main/java -name "*.java" -not -path "*/api/*" -not -path "*/persistence/*")
java -cp out com.tidebreaker.TidebreakerApp
```

**Tests:** `mvn -f tidebreaker-app/pom.xml test` runs the pattern tests, the lifecycle tests and
`LocalServerTest`, which starts the real server in a separate JVM, books, cancels, rents and restarts it.

## Website

The Java server serves these vanilla HTML, CSS, and JavaScript pages and the same-origin API. [api.js](frontend/js/api.js) makes requests and [main.js](frontend/js/main.js) holds shared UI helpers. Java calculates prices and decides availability. Pages opened without the server show a connection error.

| Page | What it does |
| --- | --- |
| [Home](frontend/index.html) | Upcoming events, surf conditions by beach and a control to publish a demo reading that triggers a weather review |
| [Lessons](frontend/lessons.html) | Lesson catalogue, available places, level filters and online booking with weather warnings |
| [Rental](frontend/rental.html) | Board availability, rental period, off-peak pricing, insurance and gear, a Java-calculated total, and reservation |
| [Events](frontend/events.html) | Event details, registration and full competition standings |
| [Packages](frontend/packages.html) | Add private coaching or video analysis, see the calculated price and save a demo purchase |
| [My Bookings](frontend/bookings.html) | Lessons, rentals, event registrations, package purchases, lesson cancellation, board returns and notices |

Artwork and font licences live in [frontend/assets/](frontend/assets/). The [design gallery](design-preview/index.html) records earlier visual directions.

## Data and persistence

- **Seed catalogue:** [catalog.json](tidebreaker-app/src/main/resources/seed/catalog.json). Lessons, schedule and capacities, instructors,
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
- **Reset:** start once with `--reset-data` if you intend to discard saved activity.
  On startup, new board models and their stock are appended to the saved catalogue. Other seed changes
  take effect after a reset.

## API

| Method and path | Purpose | Java behind it |
| --- | --- | --- |
| `GET /api/lessons` | Lesson types with their schedule, remaining places and current safety | `BookingSystem.remainingPlaces`, `CachedConditions` |
| `POST /api/bookings` | Book a lesson: `{slotId, name, channel: EMAIL/SMS/APP, email?, phone?}` | `FrontDesk.reserveLesson` |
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

## Deploy on Railway

Run one Railway service with a persistent `/data` volume. [railpack.json](railpack.json) builds with Java 17 and Maven 3, runs the tests, and starts the HTTP server. [Java CI](.github/workflows/java-ci.yml) checks pushes and pull requests targeting `main`. Railway's GitHub integration handles deployment.

| Railway setting | Value |
| --- | --- |
| Source | This repository, branch `main`, automatic deploys enabled. Turn on Wait for CI if available. |
| Builder and root directory | Railpack, repository root `/` |
| Custom build and start commands | Leave both empty so Railpack uses the repository configuration. |
| Volume | Mount at `/data` to keep reservations, purchases, and weather updates across deployments. |
| Replicas | 1 |
| Health check | `/health` |
| Restart policy | On failure |

Railway supplies `PORT`. Generate a public domain in the service settings. Optionally set `TIDEBREAKER_DEMO_PASSWORD` in Railway Variables. HTTP Basic authentication accepts any username with the correct password. A blank or absent password leaves the pages and API open. `/health` remains public. Keep the password out of Git.

For a deployment check, confirm `/health` returns `{"status":"ok"}`, load the surf report, and create a fictional reservation. Restart the service and confirm the reservation is still in My Bookings. If the old GitHub Pages site is still published, unpublish it so visitors reach the Java-backed site.

For an intentional hosted reset, use the start command below once as Railway's custom start command with `--reset-data` appended. Clear the override immediately afterward. Leaving it in place resets saved state on every start.

```sh
exec java -cp tidebreaker-app/target/tidebreaker-app-1.0.0.jar com.tidebreaker.api.http.TidebreakerServer --data /data --frontend frontend
```

## Demo limits

Weather uses a simulated marine provider. Email, SMS, and app confirmations appear as notices. Use fictional names and contact details. The demo has no customer accounts, so anyone with access can see names on reservations and cancel lessons or return boards.

Demo package purchases save tickets without processing payment or assigning dates. Event withdrawal, scoring, lesson completion, and returning repaired boards to service are outside the web workflow. The server handles one request at a time and supports one instance per data folder.

## Repository layout

| Path | Purpose |
| --- | --- |
| [tidebreaker-app/](tidebreaker-app/) | Canonical Maven project with Java source, tests, and seed resources. |
| [frontend/](frontend/) | Six pages, styles, scripts, and assets served by Java. |
| [src/](src/) | Two standalone teaching examples for the earlier gear Abstract Factory and rental Builder. The academic guide explains how the integrated versions evolved. |
| [data/runtime/](data/runtime/) | Local runtime data. Git tracks only the ignore rules in this directory. |
| [design-preview/](design-preview/) | Design gallery and static images. |
| [docs/PATTERNS.md](docs/PATTERNS.md) | Pattern catalogue, architecture, scenarios, and code references. |
