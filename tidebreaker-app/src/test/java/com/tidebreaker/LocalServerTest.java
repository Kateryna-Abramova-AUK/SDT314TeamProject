package com.tidebreaker;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tidebreaker.api.SeedCatalog;
import com.tidebreaker.api.SurfSchoolService;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Runs the real server in its own JVM. That is how it runs in practice, it keeps the server's
 * singletons out of this test JVM, and stopping the process is a genuine restart.
 */
class LocalServerTest {
    /** The local ready line ("ready at http://localhost:N/") or the hosted one ("ready on port N"). */
    private static final Pattern READY = Pattern.compile("ready (?:at http://localhost:|on port )(\\d+)");
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    @TempDir Path data;
    private final List<Process> servers = new ArrayList<>();
    private String base;
    private String authorization;

    @AfterEach
    void stopServers() throws InterruptedException {
        for (Process server : servers) stop(server);
    }

    @Test
    void seedCatalogueIsConsistent() throws IOException {
        SeedCatalog seed = SeedCatalog.load();
        assertEquals(3, seed.lessons().size());
        assertEquals(6, seed.models().size());
        assertTrue(seed.boards().size() > seed.models().size(), "several boards share each model");
        assertEquals(List.of("Beach safety and pop-up", "Whitewater riding", "First green waves", "Sunrise yoga",
                "Sunset yoga"), seed.activitiesFor(SeedCatalog.find(seed.packages(), SeedCatalog.Package::id, "yoga")));
    }

    @Test
    void packagePurchaseUsesTheQuoteAndSurvivesRestart() throws Exception {
        start();
        String purchasePath = "packages/yoga/purchase";
        assertEquals(400, post(purchasePath, "{\"name\":\"Maya\",\"privateSessions\":1.5}").statusCode());
        assertEquals(400, post(purchasePath, "{\"name\":\" \"}").statusCode());
        assertEquals(404, post("packages/unknown/purchase", "{\"name\":\"Maya\"}").statusCode());
        JsonObject quote = object(get("packages/yoga/quote?privateSessions=2&videoAnalysis=true"));
        HttpResponse<String> response = post(purchasePath,
                "{\"name\":\"Maya\",\"privateSessions\":2,\"videoAnalysis\":true,\"price\":1}");
        assertEquals(201, response.statusCode());
        JsonObject purchase = object(response);
        assertEquals("PK-1", purchase.get("id").getAsString());
        assertEquals(quote, purchase.getAsJsonObject("quote"));
        restart();
        assertEquals(purchase, object(get("bookings")).getAsJsonArray("packagePurchases").get(0));
        assertEquals("PK-2", object(post("packages/camp/purchase", "{\"name\":\"Anna\"}")).get("id").getAsString());
    }

    @Test
    void newSeedBoardsAreAddedWithoutLosingOldReservations() throws Exception {
        start();
        JsonObject booking = object(post("bookings", "{\"slotId\":\"slot-001\",\"name\":\"Anna\",\"channel\":\"APP\"}"));
        stop(servers.remove(0));

        Path stateFile = data.resolve("state.json");
        JsonObject state = JsonParser.parseString(Files.readString(stateFile)).getAsJsonObject();
        JsonObject seed = state.getAsJsonObject("seed");
        List<String> added = List.of("mini-mal", "classic-longboard", "twin-fin-fish");
        seed.getAsJsonArray("models").asList().removeIf(model -> added.contains(model.getAsJsonObject().get("id").getAsString()));
        seed.getAsJsonArray("boards").asList().removeIf(board -> added.contains(board.getAsJsonObject().get("modelId").getAsString()));
        Files.writeString(stateFile, state.toString());

        start();
        assertEquals(booking, object(get("bookings")).getAsJsonArray("lessons").get(0));
        assertEquals(1, remaining("slot-001"));
        assertEquals(2, available("soft-top-cruiser"));
        assertEquals(2, available("twin-fin-fish"));
        assertEquals(201, post("rentals", "{\"modelId\":\"twin-fin-fish\",\"tier\":\"HOURLY\",\"name\":\"Leo\"}").statusCode());
        restart();
        assertEquals(1, available("twin-fin-fish"));
        assertEquals(200, post("bookings/TB-1/cancel", "").statusCode());
        assertEquals(3, available("soft-top-cruiser"));
    }

    @Test
    void everyPageGetsItsDataAndExistingPricesStayTheSame() throws Exception {
        start();
        for (String path : List.of("lessons", "equipment", "packages", "events", "conditions", "bookings")) {
            assertEquals(200, get(path).statusCode(), path);
        }
        JsonArray packages = json(get("packages")).getAsJsonObject().getAsJsonArray("packages");
        assertEquals(121.50, packages.get(0).getAsJsonObject().get("price").getAsDouble(), 1e-9);   // composite
        assertEquals(137.28, packages.get(1).getAsJsonObject().get("price").getAsDouble(), 1e-9);   // nested
        assertEquals(137.28 + 120 + 40, object(get("packages/yoga/quote?privateSessions=2&videoAnalysis=true"))
                .get("price").getAsDouble(), 0.01);                                                   // decorators
        assertEquals((25 + 12) * 4 * 0.9, object(get("rentals/quote?modelId=soft-top-cruiser&tier=DAILY"
                + "&insurance=true&offPeak=true")).get("total").getAsDouble(), 1e-9);                 // strategy
        assertEquals(200, get("events/summer-open/results").statusCode());
        assertEquals("Maya", object(get("events/summer-open/results")).getAsJsonArray("standings")
                .get(0).getAsJsonObject().get("participant").getAsString());
        assertEquals(404, get("events/beach-clean-up/results").statusCode(), "community events are not scored");
        assertEquals(200, HTTP.send(HttpRequest.newBuilder(URI.create(base + "lessons.html")).build(),
                HttpResponse.BodyHandlers.discarding()).statusCode(), "the frontend is served too");
        HttpResponse<Void> font = HTTP.send(HttpRequest.newBuilder(
                URI.create(base + "assets/fonts/fraunces-variable.woff2")).build(), HttpResponse.BodyHandlers.discarding());
        assertEquals(200, font.statusCode(), "the self-hosted fonts are served");
        assertEquals("font/woff2", font.headers().firstValue("Content-Type").orElse(""));
        assertEquals("public, max-age=604800", font.headers().firstValue("Cache-Control").orElse(""),
                "fonts are cached, so the text does not redraw on every page");
    }

    @Test
    void bookingsRentalsAndWeatherChangesSurviveARestart() throws Exception {
        start();
        assertEquals(201, post("bookings", "{\"slotId\":\"slot-001\",\"name\":\"Anna\",\"channel\":\"APP\"}").statusCode());
        assertEquals(201, post("bookings", "{\"slotId\":\"slot-001\",\"name\":\"Maya\",\"channel\":\"APP\"}").statusCode());
        assertEquals(409, post("bookings", "{\"slotId\":\"slot-001\",\"name\":\"Ben\",\"channel\":\"APP\"}").statusCode(),
                "a full slot is rejected");
        assertEquals(400, post("bookings", "{\"slotId\":\"slot-002\",\"name\":\"Ben\",\"channel\":\"EMAIL\"}").statusCode(),
                "an email confirmation needs an address");
        assertEquals(0, remaining("slot-001"));
        assertEquals(1, available("soft-top-cruiser"), "each lesson booking holds a board");

        assertEquals(201, post("bookings", "{\"slotId\":\"slot-003\",\"name\":\"Jonas\",\"channel\":\"APP\"}").statusCode());
        assertEquals(201, post("rentals", "{\"modelId\":\"foam-funboard\",\"tier\":\"DAILY\",\"name\":\"Leo\"}").statusCode());
        assertEquals(201, post("rentals", "{\"modelId\":\"foam-funboard\",\"tier\":\"DAILY\",\"name\":\"Kai\"}").statusCode());
        assertEquals(409, post("rentals", "{\"modelId\":\"foam-funboard\",\"tier\":\"DAILY\",\"name\":\"Ira\"}").statusCode(),
                "no Foam Funboard is left");
        assertEquals(200, post("rentals/RN-1/return", "{\"conditionOk\":true}").statusCode());
        assertEquals(409, post("rentals/RN-1/return", "{}").statusCode(), "a board is returned only once");
        assertEquals(201, post("events/summer-open/register", "{\"name\":\"Sofia\"}").statusCode());

        assertEquals(200, post("bookings/TB-2/cancel", "").statusCode());
        assertEquals(1, remaining("slot-001"), "cancelling frees the place");
        assertEquals(2, available("soft-top-cruiser"), "cancelling frees the board");

        JsonObject weather = object(post("conditions", "{\"beachId\":\"north-beach\",\"waveFeet\":5.5,\"windKnots\":16}"));
        assertEquals("[\"TB-1\"]", weather.getAsJsonArray("cancelledBookings").toString(),
                "the weather review cancels the unsafe beginner lesson only");

        String before = get("bookings").body();
        String equipmentBefore = get("equipment").body();
        restart();
        assertEquals(before, get("bookings").body(), "bookings, rentals, registrations and notices are restored");
        assertEquals(equipmentBefore, get("equipment").body(), "checked-out boards are restored");
        assertEquals(2, remaining("slot-001"));
        assertEquals(1, remaining("slot-003"));

        assertEquals(200, post("bookings/TB-3/cancel", "").statusCode(), "a restored booking can be cancelled");
        assertEquals(3, available("performance-thruster"));
        assertEquals(409, post("bookings/TB-3/cancel", "").statusCode());
        assertEquals(200, post("rentals/RN-2/return", "{}").statusCode(), "a restored rental can be returned");
        HttpResponse<String> roughConditionsBooking = post("bookings",
                "{\"slotId\":\"slot-005\",\"name\":\"Ben\",\"channel\":\"APP\"}");
        assertEquals(201, roughConditionsBooking.statusCode(), "rough conditions are advisory for online bookings");
        JsonObject bookedWithWarning = object(roughConditionsBooking);
        assertEquals("TB-4", bookedWithWarning.get("id").getAsString(), "booking numbers continue after a restart");
        assertEquals("CONFIRMED", bookedWithWarning.get("status").getAsString());
        assertFalse(bookedWithWarning.get("conditionsOk").getAsBoolean());
        assertEquals(1, remaining("slot-005"));
        JsonObject next = object(post("bookings", "{\"slotId\":\"slot-004\",\"name\":\"Ben\",\"channel\":\"APP\"}"));
        assertEquals("TB-5", next.get("id").getAsString(), "the advisory booking uses a booking number");
    }

    @Test
    void damagedDataIsReportedAndCanBeReset() throws Exception {
        start();
        assertEquals(201, post("bookings", "{\"slotId\":\"slot-001\",\"name\":\"Anna\",\"channel\":\"APP\"}").statusCode());
        stop(servers.remove(0));
        Files.writeString(data.resolve("state.json"), "{ not json");

        Process failed = launch();
        assertTrue(failed.waitFor(30, TimeUnit.SECONDS));
        String output = new String(failed.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(1, failed.exitValue());
        assertTrue(output.contains("--reset-data"), output);

        start("--reset-data");
        assertEquals("[]", object(get("bookings")).getAsJsonArray("lessons").toString());
        assertEquals(2, remaining("slot-001"));
    }

    @Test
    void aFailedSaveStopsTheServerAndARestartRestoresTheLastSavedState() throws Exception {
        start();
        assertEquals(201, post("bookings", "{\"slotId\":\"slot-001\",\"name\":\"Anna\",\"channel\":\"APP\"}").statusCode());
        Path state = data.resolve("state.json");
        String saved = Files.readString(state);
        Files.delete(state);                                 // a non-empty folder in its place makes the next save fail
        Files.createDirectory(state);
        Files.writeString(state.resolve("blocker.txt"), "x");

        HttpResponse<String> failed = post("bookings", "{\"slotId\":\"slot-001\",\"name\":\"Maya\",\"channel\":\"APP\"}");
        assertEquals(503, failed.statusCode(), "an unsaved change is never reported as a success");
        assertFalse(failed.body().contains(data.toString()), "no server paths in the response: " + failed.body());
        Process server = servers.get(0);
        assertTrue(server.waitFor(30, TimeUnit.SECONDS), "the server stops instead of serving unsaved state");
        assertEquals(1, server.exitValue());

        Files.delete(state.resolve("blocker.txt"));
        Files.delete(state);
        Files.writeString(state, saved);
        start();
        JsonArray lessons = object(get("bookings")).getAsJsonArray("lessons");
        assertEquals(1, lessons.size(), "only the saved booking is restored");
        assertEquals("Anna", lessons.get(0).getAsJsonObject().get("customer").getAsString());
        assertEquals(1, remaining("slot-001"));
    }

    @Test
    void theDemoPasswordProtectsPagesAndApiButNotTheHealthCheck() throws Exception {
        start(Map.of("TIDEBREAKER_DEMO_PASSWORD", "surf-demo"));
        assertEquals(401, get("lessons").statusCode(), "the API needs the password");
        assertEquals(401, HTTP.send(HttpRequest.newBuilder(URI.create(base + "index.html")).build(),
                HttpResponse.BodyHandlers.discarding()).statusCode(), "so do the pages");
        assertEquals(401, post("conditions", "{\"beachId\":\"north-beach\",\"waveFeet\":9,\"windKnots\":30}").statusCode(),
                "and every change, such as a weather update");
        HttpResponse<String> health = HTTP.send(HttpRequest.newBuilder(URI.create(base + "health")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, health.statusCode(), "the platform's health check needs no password");
        assertEquals("{\"status\":\"ok\"}", health.body());

        authorization = basic("visitor", "wrong");
        assertEquals(401, get("lessons").statusCode());
        authorization = basic("any-name", "surf-demo");
        assertEquals(200, get("lessons").statusCode());
        assertEquals(201, post("bookings", "{\"slotId\":\"slot-001\",\"name\":\"Anna\",\"channel\":\"EMAIL\","
                + "\"email\":\"anna@example.org\",\"phone\":\"+44 20 7946 0000\"}").statusCode());
        String bookings = get("bookings").body();
        assertTrue(bookings.contains("Anna"), bookings);
        assertFalse(bookings.contains("anna@example.org") || bookings.contains("7946"),
                "contact details are never returned: " + bookings);
    }

    @Test
    void aHostedServerWithoutADemoPasswordIsOpen() throws Exception {
        start(Map.of("PORT", "0", "TIDEBREAKER_DEMO_PASSWORD", "  "));   // a blank password counts as none
        assertEquals(200, get("lessons").statusCode(), "the API needs no password");
        assertEquals(200, HTTP.send(HttpRequest.newBuilder(URI.create(base + "index.html")).build(),
                HttpResponse.BodyHandlers.discarding()).statusCode(), "nor do the pages");
        assertEquals(200, HTTP.send(HttpRequest.newBuilder(URI.create(base + "health")).build(),
                HttpResponse.BodyHandlers.discarding()).statusCode());
    }

    @Test
    void changesPauseAtTheJournalLimitWhileReadingStillWorks() throws Exception {
        start();
        stop(servers.remove(0));
        Path state = data.resolve("state.json");
        JsonObject saved = JsonParser.parseString(Files.readString(state)).getAsJsonObject();
        JsonArray operations = new JsonArray();
        for (int i = 0; i < SurfSchoolService.MAX_SAVED_CHANGES; i++) {
            JsonObject input = new JsonObject();
            input.addProperty("beachId", "north-beach");
            input.addProperty("waveFeet", 3.0);
            input.addProperty("windKnots", 9.0);
            JsonObject operation = new JsonObject();
            operation.addProperty("kind", "UPDATE_CONDITIONS");
            operation.addProperty("id", "north-beach");
            operation.addProperty("at", "2027-07-01T08:00");
            operation.add("input", input);
            operations.add(operation);
        }
        saved.add("operations", operations);
        Files.writeString(state, saved.toString());

        start();
        HttpResponse<String> paused = post("bookings", "{\"slotId\":\"slot-001\",\"name\":\"Anna\",\"channel\":\"APP\"}");
        assertEquals(503, paused.statusCode());
        assertTrue(paused.body().contains("limit of " + SurfSchoolService.MAX_SAVED_CHANGES), paused.body());
        assertEquals(2, remaining("slot-001"), "the refused booking changed nothing");
        assertEquals(200, get("bookings").statusCode(), "reading still works");
    }

    @Test
    void anInvalidPortVariableIsReportedClearly() throws Exception {
        Process server = launch(Map.of("PORT", "eighty"));
        assertTrue(server.waitFor(30, TimeUnit.SECONDS));
        String output = new String(server.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(2, server.exitValue());
        assertTrue(output.contains("The PORT environment variable must be a port number"), output);
    }

    // ------------------------------------------------------------------ helpers

    private int remaining(String slotId) throws Exception {
        for (JsonElement lesson : json(get("lessons")).getAsJsonArray()) {
            for (JsonElement slot : lesson.getAsJsonObject().getAsJsonArray("slots")) {
                if (slot.getAsJsonObject().get("id").getAsString().equals(slotId)) {
                    return slot.getAsJsonObject().get("remaining").getAsInt();
                }
            }
        }
        throw new AssertionError("no slot " + slotId);
    }

    private int available(String modelId) throws Exception {
        for (JsonElement model : object(get("equipment")).getAsJsonArray("models")) {
            if (model.getAsJsonObject().get("id").getAsString().equals(modelId)) {
                return model.getAsJsonObject().get("available").getAsInt();
            }
        }
        throw new AssertionError("no model " + modelId);
    }

    private HttpResponse<String> get(String path) throws Exception {
        return HTTP.send(request(path).build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String body) throws Exception {
        return HTTP.send(request(path).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String path) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + "api/" + path));
        if (authorization != null) builder.header("Authorization", authorization);
        return builder;
    }

    private static String basic(String user, String password) {
        return "Basic " + Base64.getEncoder().encodeToString((user + ":" + password).getBytes(StandardCharsets.UTF_8));
    }

    private static JsonElement json(HttpResponse<String> response) {
        return JsonParser.parseString(response.body());
    }

    private static JsonObject object(HttpResponse<String> response) {
        assertTrue(response.statusCode() < 300, response.statusCode() + " " + response.body());
        return json(response).getAsJsonObject();
    }

    private void restart() throws Exception {
        stop(servers.remove(servers.size() - 1));
        start();
    }

    private void start(String... extra) throws Exception {
        start(Map.of(), extra);
    }

    private void start(Map<String, String> environment, String... extra) throws Exception {
        Process server = launch(environment, extra);
        servers.add(server);
        BufferedReader output = new BufferedReader(new InputStreamReader(server.getInputStream(), StandardCharsets.UTF_8));
        StringBuilder seen = new StringBuilder();
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
        String line;
        while (System.nanoTime() < deadline && (line = output.readLine()) != null) {
            seen.append(line).append('\n');
            Matcher ready = READY.matcher(line);
            if (ready.find()) {
                base = "http://localhost:" + ready.group(1) + "/";
                Thread drain = new Thread(() -> {
                    try {
                        output.transferTo(java.io.Writer.nullWriter());
                    } catch (IOException ignored) {
                        // the server was stopped
                    }
                });
                drain.setDaemon(true);
                drain.start();
                return;
            }
        }
        fail("Server did not start:\n" + seen);
    }

    private Process launch(String... extra) throws IOException {
        return launch(Map.of(), extra);
    }

    /** Starts the server locally: a PORT variable inherited from this machine would switch it to hosted mode. */
    private Process launch(Map<String, String> environment, String... extra) throws IOException {
        List<String> command = new ArrayList<>(List.of(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", System.getProperty("java.class.path"),
                "com.tidebreaker.api.http.TidebreakerServer",
                "--port", "0", "--data", data.toString(), "--frontend", frontend().toString()));
        command.addAll(List.of(extra));
        ProcessBuilder builder = new ProcessBuilder(command).redirectErrorStream(true);
        builder.environment().remove("PORT");
        builder.environment().remove("TIDEBREAKER_DEMO_PASSWORD");
        builder.environment().putAll(environment);
        return builder.start();
    }

    private static Path frontend() {
        for (Path candidate : List.of(Path.of("frontend"), Path.of("..", "frontend"))) {
            if (Files.isRegularFile(candidate.resolve("index.html"))) return candidate.toAbsolutePath();
        }
        throw new IllegalStateException("Run the tests from the repository or tidebreaker-app folder");
    }

    private static void stop(Process server) throws InterruptedException {
        server.destroyForcibly();          // like closing the window: nothing is saved on the way out
        server.waitFor(15, TimeUnit.SECONDS);
    }
}
