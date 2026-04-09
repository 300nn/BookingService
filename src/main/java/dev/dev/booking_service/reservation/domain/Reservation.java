package dev.dev.booking_service.reservation.domain;

import dev.dev.booking_service.reservation.exceptions.InvalidReservationStateException;
import dev.dev.booking_service.reservation.exceptions.ReservationExpiredException;
import dev.dev.booking_service.reservation.exceptions.ReservationNotYetExpiredException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "reservations")
public class Reservation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "resource_id", nullable = false)
    private Long resourceId;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private ReservationStatus status;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    public Reservation(
            Long userId,
            Long resourceId,
            Integer quantity,
            ReservationStatus status,
            OffsetDateTime expiresAt,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
        this.userId = userId;
        this.resourceId = resourceId;
        this.quantity = quantity;
        this.status = status;
        this.expiresAt = expiresAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public void confirm(OffsetDateTime now) {
        ensureHeld("confirm");
        ensureNotExpired(now);
        status = ReservationStatus.CONFIRMED;
        updatedAt = now;
    }

    public void cancel(OffsetDateTime now) {
        ensureHeld("cancel");
        status = ReservationStatus.CANCELLED;
        updatedAt = now;
    }

    public void expire(OffsetDateTime now) {
        ensureHeld("expire");

        if (!isExpired(now)) {
            throw new ReservationNotYetExpiredException(this.getId());
        }

        status = ReservationStatus.EXPIRED;
        updatedAt = now;
    }

    private void ensureHeld(String action) {
        if (this.status != ReservationStatus.HELD) {
            throw new InvalidReservationStateException(action, this.status.name());
        }
    }

    private void ensureNotExpired(OffsetDateTime now) {
        if(isExpired(now)) {
            throw new ReservationExpiredException(this.id);
        }
    }

    public boolean isExpired(OffsetDateTime now) {
        return !expiresAt.isAfter(now);
    }

}
