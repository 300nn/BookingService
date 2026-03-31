package dev.dev.booking_service.reservation.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateReservationRequest (
        @NotNull Long userId,
        @NotNull Long resourceId,
        @NotNull @Positive Integer quantity
) {
}
