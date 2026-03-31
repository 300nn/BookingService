package dev.dev.booking_service.reservation.exceptions;

import dev.dev.booking_service.common.exceptions.NotFoundException;

public class ReservationNotFoundException extends NotFoundException {
    public ReservationNotFoundException(Long reservationId) {
        super("Reservation not found with id: " + reservationId);
    }
}
