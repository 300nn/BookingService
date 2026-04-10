package dev.dev.booking_service.common.idempotency.exceptions;

public class MissingIdempotencyKeyException extends RuntimeException {
    public MissingIdempotencyKeyException() {
        super("Missing required Idempotency-Key header");
    }
}
