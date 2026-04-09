package dev.dev.booking_service.reservation.domain;

import java.util.List;

public interface ReservationRepository {
    Reservation save(Reservation reservation);
    Reservation saveAndFlush(Reservation reservation);
    Reservation findByIdOrThrow(Long reservationId);
    List<Reservation> findAll();
    void deleteAll();
}
