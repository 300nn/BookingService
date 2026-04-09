package dev.dev.booking_service.reservation.domain;

import java.time.OffsetDateTime;
import java.util.List;

public interface ReservationRepository {
    Reservation save(Reservation reservation);
    Reservation saveAndFlush(Reservation reservation);
    Reservation findByIdOrThrow(Long reservationId);
    List<Reservation> findAllByStatus(ReservationStatus status);
    List<Reservation> findAll();
    void deleteAll();
    List<Long> findExpiredHeldReservationsIds(OffsetDateTime now, int limit);
}
