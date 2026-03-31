package dev.dev.booking_service.reservation.domain;

public interface ReservationRepository {
    Reservation save(Reservation reservation);
    Reservation findByIdOrThrow(Long reservationId);
}
