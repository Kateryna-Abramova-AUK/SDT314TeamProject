# SDT314 Team Project: Tidebreaker Surf School

Design patterns applied to Tidebreaker, a surf school with lessons, camps, equipment rental,
competitions and a customer service team.

## Repository layout

| Path | Contents |
| --- | --- |
| `tidebreaker-app/` | The application: one Java project where all patterns are used together. See its [README](tidebreaker-app/README.md). |
| `src/` | Earlier standalone creational pattern examples, one package per pattern (Singleton, Factory Method, Abstract Factory, Builder, Prototype). Kept for reference; they are not built or run. The maintained versions are in `tidebreaker-app/`. |
| `frontend/` | Website (HTML, CSS, vanilla JavaScript), served by the Java server. The whole application is hosted on Railway: see [DEPLOYMENT.md](docs/DEPLOYMENT.md). |
| `data/runtime/` | Saved local state of the web application (not committed). |
| `railpack.json` | Build and start settings for Railway's Railpack builder: see [DEPLOYMENT.md](docs/DEPLOYMENT.md). |
| [Prototype write-up](docs/section-5-prototype.md) | Lesson plans and message templates. |
| [Structural patterns](docs/structural-patterns.md) | Adapter, Bridge, Composite, Decorator, Facade, Flyweight and Proxy. |
| [Behavioral patterns](docs/behavioral-patterns.md) | Observer and Strategy. |
| [Architectural patterns](docs/architectural-patterns.md) | Layered Architecture, Client-Server, MVC, and Event-Driven Architecture in Tidebreaker, plus Microservices as a design example. |

## Run the application

These are the instructions for running the application on your own computer. You need Java 17 or newer and Maven.
Run every command from the repository root.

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
| `--port N` | Port to listen on | 8080 |
| `--data DIR` | Folder for saved data | `data/runtime` |
| `--frontend DIR` | Folder with the website | `frontend` or `../frontend` |
| `--reset-data` | Return to the seed catalogue, discarding saved bookings, rentals and registrations | |

Locally the server listens on localhost only. No password is needed unless `TIDEBREAKER_DEMO_PASSWORD` is set. Bookings, rentals and
registrations are saved in `data/runtime/` and restored on the next start. How data is saved, and the API,
are described in the [app README](tidebreaker-app/README.md#local-web-application).

**Console demonstration** (one scripted day at the school):

```
java -jar tidebreaker-app/target/tidebreaker-app-1.0.0.jar
```

The console demonstration also runs without Maven, because it does not need the Gson library that the
web server uses:

```
cd tidebreaker-app
javac -d out $(find src/main/java -name "*.java" -not -path "*/api/*" -not -path "*/persistence/*")
java -cp out com.tidebreaker.TidebreakerApp
```

**Tests:** `mvn -f tidebreaker-app/pom.xml test` runs the pattern tests, the lifecycle tests and
`LocalServerTest`, which starts the real server in a separate JVM, books, cancels, rents and restarts it.

**Hosted demo** (Railway, optionally protected by a shared demo password): see [DEPLOYMENT.md](docs/DEPLOYMENT.md).
