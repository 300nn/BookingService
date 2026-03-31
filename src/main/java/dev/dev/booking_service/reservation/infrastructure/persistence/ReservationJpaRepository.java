package dev.dev.booking_service.reservation.infrastructure.persistence;

import dev.dev.booking_service.reservation.domain.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReservationJpaRepository extends JpaRepository<Reservation, Long> {
}
