package com.tidebreaker.api.http;

import com.sun.net.httpserver.Authenticator;
import com.sun.net.httpserver.BasicAuthenticator;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.tidebreaker.api.SurfSchoolService;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;

/**
 * Server entry point: restores the school's saved state, then serves the frontend and the JSON API
 * on http://localhost:8080/. The console demonstration (TidebreakerApp) is a separate entry point.
 *
 * <pre>
 * Options:
 *   --port N          port to listen on (default 8080, or the PORT environment variable; 0 picks a free port)
 *   --data DIR        runtime data folder (default: data/runtime next to the frontend folder)
 *   --frontend DIR    folder with the web pages (default: ./frontend or ../frontend)
 *   --reset-data      discard saved bookings and rentals and start again from the seed catalogue
 * </pre>
 *
 * <p>Without a PORT environment variable the server only accepts connections from this computer.
 * A hosting platform such as Railway sets PORT, and then the server listens on all network interfaces.
 *
 * <p>When TIDEBREAKER_DEMO_PASSWORD is set, every page and API call asks for that shared password
 * (HTTP Basic authentication, any user name). When it is absent or blank, access is open, locally and hosted.
 * GET /health always answers without a password, for the platform's health check; it reveals no data.
 */

/**
 * Design pattern: Client-Server and Layered Architecture.
 * Purpose: TidebreakerServer provides the HTTP presentation boundary to the application service.
 * Usage: Keep transport and static-file concerns here while delegating domain work to SurfSchoolService.
 */
public final class TidebreakerServer {
    static final String PASSWORD_VARIABLE = "TIDEBREAKER_DEMO_PASSWORD";

    private TidebreakerServer() { }

    public static void main(String[] args) {
        String portVariable = System.getenv("PORT");
        boolean hosted = portVariable != null && !portVariable.isBlank();
        String password = System.getenv(PASSWORD_VARIABLE);
        boolean passwordProtected = password != null && !password.isBlank();
        int port = 8080;
        Path data = null;
        Path frontend = null;
        boolean reset = false;
        try {
            if (hosted) port = parsePort(portVariable.trim(), "The PORT environment variable");
            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--port" -> port = parsePort(value(args, ++i), "--port");
                    case "--data" -> data = Path.of(value(args, ++i));
                    case "--frontend" -> frontend = Path.of(value(args, ++i));
                    case "--reset-data" -> reset = true;
                    default -> throw new IllegalArgumentException("Unknown option " + args[i]);
                }
            }
            frontend = frontend != null ? frontend : defaultFrontend();
            if (!Files.isRegularFile(frontend.resolve("index.html"))) {
                throw new IllegalArgumentException("No index.html in " + frontend.toAbsolutePath());
            }
            if (data == null) {
                data = frontend.toAbsolutePath().normalize().getParent().resolve("data").resolve("runtime");
            }
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.err.println("Usage: TidebreakerServer [--port N] [--data DIR] [--frontend DIR] [--reset-data]");
            System.exit(2);
            return;
        }

        try {
            SurfSchoolService school = SurfSchoolService.open(data, reset);
            InetSocketAddress address = hosted
                    ? new InetSocketAddress(port)                                  // all interfaces
                    : new InetSocketAddress(InetAddress.getLoopbackAddress(), port);
            HttpServer server = HttpServer.create(address, 0);
            server.createContext("/health", TidebreakerServer::health);
            var api = server.createContext("/api/", new ApiHandler(school));
            var pages = server.createContext("/", new StaticFiles(frontend));
            if (passwordProtected) {
                Authenticator demoPassword = demoPassword(password);
                api.setAuthenticator(demoPassword);
                pages.setAuthenticator(demoPassword);
            }
            server.setExecutor(null);       // one request at a time: no interleaved changes to the school
            server.start();
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                server.stop(0);
                try {
                    school.close();
                } catch (IOException ignored) {
                    // the process is ending; the lock is released by the operating system
                }
            }));
            System.out.println((reset ? "Local data reset to the seed catalogue. " : "")
                    + "Runtime data: " + data.toAbsolutePath().normalize());
            System.out.println("Weather: " + SurfSchoolService.CONDITIONS_SOURCE);
            System.out.println(passwordProtected ? "Access: shared demo password required"
                    : "Access: open (no " + PASSWORD_VARIABLE + " set)");
            int actualPort = server.getAddress().getPort();
            System.out.println(hosted
                    ? "Tidebreaker server ready on port " + actualPort + " (all network interfaces)"
                    : "Tidebreaker server ready at http://localhost:" + actualPort + "/");
        } catch (IOException | RuntimeException e) {
            System.err.println("Tidebreaker server could not start: " + e.getMessage());
            System.exit(1);
        }
    }

    private static String value(String[] args, int index) {
        if (index >= args.length) throw new IllegalArgumentException(args[index - 1] + " needs a value");
        return args[index];
    }

    /** Accepts any user name with the shared password; the comparison takes the same time for every guess. */
    private static Authenticator demoPassword(String password) {
        byte[] expected = password.getBytes(StandardCharsets.UTF_8);
        return new BasicAuthenticator("Tidebreaker demo", StandardCharsets.UTF_8) {
            @Override
            public boolean checkCredentials(String user, String given) {
                return MessageDigest.isEqual(expected, given.getBytes(StandardCharsets.UTF_8));
            }
        };
    }

    /** Health check for the hosting platform: no password, no data. */
    private static void health(HttpExchange exchange) throws IOException {
        byte[] body = "{\"status\":\"ok\"}".getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    private static int parsePort(String text, String source) {
        try {
            int port = Integer.parseInt(text);
            if (port >= 0 && port <= 65535) return port;
        } catch (NumberFormatException ignored) {
            // reported below
        }
        throw new IllegalArgumentException(source + " must be a port number from 0 to 65535, not \"" + text + "\"");
    }

    private static Path defaultFrontend() {
        Path here = Path.of("frontend");
        return Files.isDirectory(here) ? here : Path.of("..", "frontend");
    }
}
