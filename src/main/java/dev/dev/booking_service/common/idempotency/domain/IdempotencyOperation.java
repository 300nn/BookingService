package dev.dev.booking_service.common.idempotency.domain;

public enum IdempotencyOperation {
    CREATE_RESERVATION,
    CONFIRM_RESERVATION,
    CANCEL_RESERVATION
}
