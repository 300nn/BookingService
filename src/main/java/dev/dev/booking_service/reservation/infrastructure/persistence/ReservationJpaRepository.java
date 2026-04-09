package dev.dev.booking_service.reservation.infrastructure.persistence;

import dev.dev.booking_service.reservation.domain.Reservation;
import dev.dev.booking_service.reservation.domain.ReservationStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public interface ReservationJpaRepository extends JpaRepository<Reservation, Long> {
    @Query("""
    select r.id
    from Reservation r
    where r.status = :status
      and r.expiresAt <= :now
    order by r.expiresAt asc
""")
    List<Long> findExpiredHeldReservationIds(
            @Param("status") ReservationStatus status,
            @Param("now") OffsetDateTime now,
            Pageable pageable
    );

    List<Reservation> findAllByStatus(ReservationStatus status);
}
