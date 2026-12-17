package com.tidebreaker.api.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

/** Serves the frontend/ folder, so the pages and the API share one origin and need no CORS setup. */

/**
 * Design pattern: Client-Server and Layered Architecture.
 * Purpose: StaticFiles provides the HTTP presentation boundary to the application service.
 * Usage: Keep transport and static-file concerns here while delegating domain work to SurfSchoolService.
 */
final class StaticFiles implements HttpHandler {
    private static final Map<String, String> TYPES = Map.of(
            "html", "text/html; charset=utf-8",
            "css", "text/css; charset=utf-8",
            "js", "text/javascript; charset=utf-8",
            "svg", "image/svg+xml",
            "woff2", "font/woff2");

    private final Path root;

    StaticFiles(Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        if (!method.equals("GET") && !method.equals("HEAD")) {
            sendText(exchange, 405, "Method not allowed");
            return;
        }
        String path = exchange.getRequestURI().getPath();
        if (path.endsWith("/")) path += "index.html";
        Path file = root.resolve(path.substring(1)).normalize();
        String extension = file.getFileName() == null ? "" : extensionOf(file.getFileName().toString());
        if (!file.startsWith(root) || !Files.isRegularFile(file) || !TYPES.containsKey(extension)) {
            sendText(exchange, 404, "Not found");
            return;
        }
        exchange.getResponseHeaders().set("Content-Type", TYPES.get(extension));
        // Pages, styles and scripts are checked on every load; fonts rarely change, so the browser keeps them for a
        // week instead of downloading them again and redrawing the text on every page.
        exchange.getResponseHeaders().set("Cache-Control",
                extension.equals("woff2") ? "public, max-age=604800" : "no-cache");
        if (method.equals("HEAD")) {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
            return;
        }
        byte[] bytes = Files.readAllBytes(file);
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static void sendText(HttpExchange exchange, int status, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
