package dev.dev.booking_service.reservation.exceptions;

public class ReservationNotYetExpiredException extends RuntimeException {
    public ReservationNotYetExpiredException(String message) {
        super(message);
    }

    public ReservationNotYetExpiredException(Long reservationId) {
        super("Reservation with id " + reservationId + " is not yet expired");
    }
}
