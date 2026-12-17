package com.tidebreaker.api;

/** A rejected request, with the HTTP status that best describes why. */

/**
 * Design pattern: Layered Architecture.
 * Purpose: ApiException defines application-service and infrastructure-facing boundaries for the web API.
 * Usage: Use SurfSchoolService for workflows and keep transport-independent JSON/catalog behavior separate.
 */
public final class ApiException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final int status;

    public ApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int status() { return status; }

    static ApiException badRequest(String message) { return new ApiException(400, message); }
    static ApiException notFound(String message)   { return new ApiException(404, message); }
    static ApiException conflict(String message)   { return new ApiException(409, message); }

    /** A change could not be saved; the server is stopping so it can restart from the last saved state. */
    public static ApiException restarting() {
        return new ApiException(503, "The school system could not save the latest change and is restarting."
                + " Please try again in a moment.");
    }
}
