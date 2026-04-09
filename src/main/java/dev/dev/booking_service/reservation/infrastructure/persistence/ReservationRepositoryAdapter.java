package dev.dev.booking_service.reservation.infrastructure.persistence;

import dev.dev.booking_service.reservation.domain.Reservation;
import dev.dev.booking_service.reservation.domain.ReservationRepository;
import dev.dev.booking_service.reservation.domain.ReservationStatus;
import dev.dev.booking_service.reservation.exceptions.ReservationNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ReservationRepositoryAdapter implements ReservationRepository {
    private final ReservationJpaRepository reservationJpaRepository;

    @Override
    public Reservation save(Reservation reservation) {
        return reservationJpaRepository.save(reservation);
    }

    @Override
    public Reservation saveAndFlush(Reservation reservation) {
        return reservationJpaRepository.saveAndFlush(reservation);
    }

    @Override
    public Reservation findByIdOrThrow(Long reservationId) {
        return reservationJpaRepository.findById(reservationId)
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
    }

    @Override
    public List<Reservation> findAllByStatus(ReservationStatus status) {
        return reservationJpaRepository.findAllByStatus(status);
    }

    @Override
    public List<Reservation> findAll() {
        return reservationJpaRepository.findAll();
    }

    @Override
    public void deleteAll() {
        reservationJpaRepository.deleteAll();
    }

    @Override
    public List<Long> findExpiredHeldReservationsIds(OffsetDateTime now, int limit) {
        return reservationJpaRepository.findExpiredHeldReservationIds(
                ReservationStatus.HELD,
                now,
                PageRequest.of(0, limit)
        );
    }


}
