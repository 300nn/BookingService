package dev.dev.booking_service.reservation.domain;

public record ReservationExpireBatchResult(
        int proceed,
        int expired,
        int conflicts,
        int failed
) {
}
