package dev.dev.booking_service.reservation.infrastructure.mapper;

import dev.dev.booking_service.reservation.api.dto.ReservationResponse;
import dev.dev.booking_service.reservation.domain.Reservation;
import lombok.experimental.UtilityClass;

@UtilityClass
public class ReservationApiMapper {
    public static ReservationResponse toReservationResponse(Reservation reservation) {
        return new ReservationResponse(
                reservation.getId(),
                reservation.getUserId(),
                reservation.getResourceId(),
                reservation.getQuantity(),
                reservation.getStatus().name(),
                reservation.getExpiresAt(),
                reservation.getCreatedAt()
        );
    }
}
