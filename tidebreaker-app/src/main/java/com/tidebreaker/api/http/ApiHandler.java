package com.tidebreaker.api.http;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.tidebreaker.api.ApiException;
import com.tidebreaker.api.SurfSchoolService;
import com.tidebreaker.booking.BookingConflictException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/** Translates HTTP requests under /api/ into calls on the surf school, and results or errors into JSON. */

/**
 * Design pattern: Client-Server and Layered Architecture.
 * Purpose: ApiHandler provides the HTTP presentation boundary to the application service.
 * Usage: Keep transport and static-file concerns here while delegating domain work to SurfSchoolService.
 */
final class ApiHandler implements HttpHandler {
    private static final System.Logger LOG = System.getLogger(ApiHandler.class.getName());
    private static final Gson JSON = new GsonBuilder().serializeNulls().create();
    private static final int MAX_BODY_BYTES = 16 * 1024;

    private record Response(int status, Object body) { }

    private final SurfSchoolService school;

    ApiHandler(SurfSchoolService school) {
        this.school = school;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        Response response;
        try {
            if (school.savingFailed()) throw ApiException.restarting();    // never answer from unsaved state
            response = route(exchange);
        } catch (ApiException e) {
            response = error(e.status(), e.getMessage());
        } catch (BookingConflictException | IllegalStateException e) {
            response = error(409, e.getMessage());
        } catch (IllegalArgumentException | JsonParseException e) {
            response = error(400, e.getMessage());
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.ERROR, "Request failed: " + exchange.getRequestURI(), e);
            response = error(500, "Unexpected server error. See the server console for details.");
        }
        send(exchange, response);
        if (school.savingFailed()) stopProcess();
    }

    /**
     * Ends the process with exit code 1 so the hosting platform restarts it from the last saved state.
     * It runs on its own thread because the shutdown hook waits for this request thread to finish.
     */
    private static void stopProcess() {
        Thread exit = new Thread(() -> System.exit(1), "tidebreaker-stop-after-save-failure");
        exit.start();
    }

    private Response route(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        List<String> path = List.of(exchange.getRequestURI().getPath().replaceFirst("^/api/?", "").split("/"));
        String first = path.get(0);
        String id = path.size() > 1 ? path.get(1) : null;

        if (method.equals("GET")) {
            JsonObject query = query(exchange);
            if (matches(path, "lessons")) return ok(school.lessons());
            if (matches(path, "equipment")) return ok(school.equipment());
            if (matches(path, "rentals", "quote")) return ok(school.rentalQuote(query));
            if (matches(path, "packages")) return ok(school.packages());
            if (matches(path, "packages", "*", "quote")) return ok(school.packageQuote(id, query));
            if (matches(path, "events")) return ok(school.events());
            if (matches(path, "events", "*", "results")) return ok(school.results(id));
            if (matches(path, "conditions")) return ok(school.conditions());
            if (matches(path, "bookings")) return ok(school.bookings());
        } else if (method.equals("POST")) {
            JsonObject body = body(exchange);
            if (matches(path, "bookings")) return new Response(201, school.bookLesson(body));
            if (matches(path, "bookings", "*", "cancel")) return ok(school.cancelBooking(id));
            if (matches(path, "rentals")) return new Response(201, school.rentBoard(body));
            if (matches(path, "rentals", "*", "return")) return ok(school.returnRental(id, body));
            if (matches(path, "packages", "*", "purchase")) return new Response(201, school.purchasePackage(id, body));
            if (matches(path, "events", "*", "register")) return new Response(201, school.register(id, body));
            if (matches(path, "conditions")) return ok(school.updateConditions(body));
        }
        boolean known = List.of("lessons", "equipment", "rentals", "packages", "events", "conditions", "bookings")
                .contains(first);
        throw known ? new ApiException(405, method + " is not supported for " + exchange.getRequestURI().getPath())
                : new ApiException(404, "Unknown API path " + exchange.getRequestURI().getPath());
    }

    private static boolean matches(List<String> path, String... pattern) {
        if (path.size() != pattern.length) return false;
        for (int i = 0; i < pattern.length; i++) {
            boolean wildcard = pattern[i].equals("*");
            if (wildcard ? path.get(i).isBlank() : !pattern[i].equals(path.get(i))) return false;
        }
        return true;
    }

    private static JsonObject query(HttpExchange exchange) {
        JsonObject query = new JsonObject();
        String raw = exchange.getRequestURI().getRawQuery();
        if (raw == null || raw.isBlank()) return query;
        for (String pair : raw.split("&")) {
            String[] parts = pair.split("=", 2);
            query.addProperty(URLDecoder.decode(parts[0], StandardCharsets.UTF_8),
                    parts.length > 1 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "");
        }
        return query;
    }

    /**
     * Reads a JSON object body. Requiring the JSON content type also keeps other websites from posting to
     * this local server: a browser only sends that header cross-origin after a preflight we never approve.
     */
    private static JsonObject body(HttpExchange exchange) throws IOException {
        String type = exchange.getRequestHeaders().getFirst("Content-Type");
        if (type == null || !type.toLowerCase().startsWith("application/json")) {
            throw new ApiException(415, "Send the request body as application/json");
        }
        byte[] bytes;
        try (InputStream in = exchange.getRequestBody()) {
            bytes = in.readNBytes(MAX_BODY_BYTES + 1);
        }
        if (bytes.length > MAX_BODY_BYTES) throw new ApiException(413, "Request body is too large");
        String text = new String(bytes, StandardCharsets.UTF_8);
        if (text.isBlank()) return new JsonObject();
        JsonElement element;
        try {
            element = JsonParser.parseString(text);
        } catch (JsonParseException e) {
            throw new ApiException(400, "Request body is not valid JSON");
        }
        if (!element.isJsonObject()) throw new ApiException(400, "Request body must be a JSON object");
        return element.getAsJsonObject();
    }

    private static Response ok(Object body) {
        return new Response(200, body);
    }

    private static Response error(int status, String message) {
        return new Response(status, Map.of("error", message == null ? "Request failed" : message));
    }

    private static void send(HttpExchange exchange, Response response) throws IOException {
        byte[] bytes = JSON.toJson(response.body()).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(response.status(), bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
