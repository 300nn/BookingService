package dev.dev.booking_service.reservation.api.dto;

import java.time.OffsetDateTime;

public record ReservationResponse(
        Long id,
        Long userId,
        Long resourceId,
        Integer quantity,
        String status,
        OffsetDateTime expiresAt,
        OffsetDateTime createdAt
) {
}