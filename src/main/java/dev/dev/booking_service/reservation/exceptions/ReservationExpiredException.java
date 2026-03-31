package dev.dev.booking_service.reservation.exceptions;

public class ReservationExpiredException extends RuntimeException {
    public ReservationExpiredException(Long reservationId) {
        super("Reservation is expired: " + reservationId);
    }
}
