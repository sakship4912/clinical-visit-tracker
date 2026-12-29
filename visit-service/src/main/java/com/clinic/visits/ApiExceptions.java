package com.clinic.visits;

/** ErrorHandler turns each of these into an HTTP status. */
public final class ApiExceptions {
    private ApiExceptions() { }

    public static class NotFound extends RuntimeException {
        public NotFound(String message) { super(message); }
    }

    public static class InvalidRequest extends RuntimeException {
        public InvalidRequest(String message) { super(message); }
    }

    public static class Conflict extends RuntimeException {
        public Conflict(String message) { super(message); }
    }
}
