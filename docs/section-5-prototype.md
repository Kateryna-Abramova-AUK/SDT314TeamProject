# 5. Prototype

## 5.1 LessonPlan (Surfing and Training)

### Step 1: Purpose and Design Improvement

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

### Step 2: Scenario

- `TidebreakerApp` registers a beginner plan with beach pop-up practice, whitewater paddling, a rip current
  briefing and a leash and board inspection.
- The app creates the Saturday 09:00 plan from the `beginner` template and assigns instructor Leo.
- **Role of the pattern.** Reuse the approved plan while keeping session-specific edits local to its copy.

### Step 3: Java Code

The maintained example uses `Copyable`, `LessonPlan` and `LessonPlanRegistry` in the `lessons/` package.
The example runs in `TidebreakerApp`. [Maintained lesson-plan source](../tidebreaker-app/src/main/java/com/tidebreaker/lessons)

## 5.2 MessageTemplate (Customer Service)

### Step 1: Purpose and Design Improvement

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

### Step 2: Scenario

- `BookingNotice` and `WeatherAlert` request copies of their approved templates.
- Both messages fill in the customer's name, service and time slot. The booking notice adds its reference.
- The weather alert adds the current conditions and cancellation details to its copy.
- **Role of the pattern:** clone an approved template for each message instead of rewriting or sharing it.

### Step 3: Java Code

The maintained `messaging/` package contains `MessageTemplate` and `MessageLibrary`.
`BookingNotice` and `WeatherAlert` use them from the `notifications/` package.
[Maintained message-template source](../tidebreaker-app/src/main/java/com/tidebreaker/messaging)
