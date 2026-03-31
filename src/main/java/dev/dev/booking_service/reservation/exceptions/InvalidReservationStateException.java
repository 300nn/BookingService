package dev.dev.booking_service.reservation.exceptions;

public class InvalidReservationStateException extends RuntimeException {
    public InvalidReservationStateException(String message) {
        super(message);
    }

    public InvalidReservationStateException(String action, String currentStatus) {
        super("Cannot perform action '" + action + "' for reservation in status '" + currentStatus + "'");
    }
}
