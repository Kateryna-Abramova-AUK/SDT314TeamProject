# SDT314 Team Project: Tidebreaker Surf School

Design patterns applied to Tidebreaker, a surf school with lessons, camps, equipment rental,
competitions and a customer service team.

## Repository layout

| Path | Contents |
| --- | --- |
| `tidebreaker-app/` | The application: one Java project where all patterns are used together. See its [README](tidebreaker-app/README.md). |
| `src/` | Creational pattern examples, one package per pattern (Singleton, Factory Method, Abstract Factory, Builder, Prototype). |
| `section-5-prototype.md` | Write-up for the Prototype pattern. |
| `structural-patterns.md` | Write-up for the structural patterns (Adapter, Bridge, Composite, Decorator, Facade, Flyweight, Proxy). |
| `behavioral-patterns.md` | Write-up for the behavioral patterns (Observer, Strategy). |
| `architectural-patterns.md` | Write-up for the architectural patterns (Layered Architecture, Client-Server, MVC, Microservices, Event-Driven Architecture). |

## Run the application

Java 17 or newer:

```
cd tidebreaker-app
javac -d out $(find src/main/java -name "*.java")
java -cp out com.tidebreaker.TidebreakerApp
```

Or with Maven: `mvn package` and `java -jar target/tidebreaker-app-1.0.0.jar`.
