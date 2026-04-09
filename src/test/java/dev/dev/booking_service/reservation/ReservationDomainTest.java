package dev.dev.booking_service.reservation;


import dev.dev.booking_service.reservation.domain.Reservation;
import dev.dev.booking_service.reservation.domain.ReservationStatus;
import dev.dev.booking_service.reservation.exceptions.InvalidReservationStateException;
import dev.dev.booking_service.reservation.exceptions.ReservationExpiredException;
import dev.dev.booking_service.reservation.exceptions.ReservationNotYetExpiredException;
import lombok.extern.log4j.Log4j2;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Log4j2
class ReservationDomainTest {

    @Test
    void confirm_shouldChangeStatusToConfirmed_whenReservationIsHeldAndNotExpired() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-01T10:00:00Z");
        Reservation reservation = buildHeldReservation(now.plusMinutes(10), now.minusMinutes(5));

        log.info("Before confirm: status={}, expiresAt={}, now={}",
                reservation.getStatus(), reservation.getExpiresAt(), now);

        reservation.confirm(now);

        log.info("After confirm: status={}, updatedAt={}",
                reservation.getStatus(), reservation.getUpdatedAt());

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(reservation.getUpdatedAt()).isEqualTo(now);
    }

    @Test
    void confirm_shouldThrowReservationExpiredException_whenReservationIsExpired() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-01T10:00:00Z");
        Reservation reservation = buildHeldReservation(now.minusMinutes(1), now.minusMinutes(10));

        log.info("Attempting confirm on expired reservation: status={}, expiresAt={}, now={}",
                reservation.getStatus(), reservation.getExpiresAt(), now);

        assertThatThrownBy(() -> reservation.confirm(now))
                .isInstanceOf(ReservationExpiredException.class);

        log.info("Confirm on expired reservation correctly failed");
    }

    @Test
    void confirm_shouldThrowInvalidReservationStateException_whenReservationIsCancelled() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-01T10:00:00Z");
        Reservation reservation = buildReservation(ReservationStatus.CANCELLED, now.plusMinutes(10), now.minusMinutes(5));

        log.info("Attempting confirm on reservation in invalid state: status={}", reservation.getStatus());

        assertThatThrownBy(() -> reservation.confirm(now))
                .isInstanceOf(InvalidReservationStateException.class);

        log.info("Confirm on CANCELLED reservation correctly failed");
    }

    @Test
    void confirm_shouldThrowInvalidReservationStateException_whenReservationIsAlreadyConfirmed() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-01T10:00:00Z");
        Reservation reservation = buildReservation(ReservationStatus.CONFIRMED, now.plusMinutes(10), now.minusMinutes(5));

        log.info("Attempting confirm on reservation in invalid state: status={}", reservation.getStatus());

        assertThatThrownBy(() -> reservation.confirm(now))
                .isInstanceOf(InvalidReservationStateException.class);

        log.info("Confirm on CONFIRMED reservation correctly failed");
    }

    @Test
    void confirm_shouldThrowInvalidReservationStateException_whenReservationIsExpiredStatus() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-01T10:00:00Z");
        Reservation reservation = buildReservation(ReservationStatus.EXPIRED, now.minusMinutes(1), now.minusMinutes(10));

        log.info("Attempting confirm on reservation in invalid state: status={}", reservation.getStatus());

        assertThatThrownBy(() -> reservation.confirm(now))
                .isInstanceOf(InvalidReservationStateException.class);

        log.info("Confirm on EXPIRED reservation correctly failed");
    }

    @Test
    void cancel_shouldChangeStatusToCancelled_whenReservationIsHeld() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-01T10:00:00Z");
        Reservation reservation = buildHeldReservation(now.plusMinutes(10), now.minusMinutes(5));

        log.info("Before cancel: status={}, expiresAt={}, now={}",
                reservation.getStatus(), reservation.getExpiresAt(), now);

        reservation.cancel(now);

        log.info("After cancel: status={}, updatedAt={}",
                reservation.getStatus(), reservation.getUpdatedAt());

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CANCELLED);
        assertThat(reservation.getUpdatedAt()).isEqualTo(now);
    }

    @Test
    void cancel_shouldThrowInvalidReservationStateException_whenReservationIsConfirmed() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-01T10:00:00Z");
        Reservation reservation = buildReservation(ReservationStatus.CONFIRMED, now.plusMinutes(10), now.minusMinutes(5));

        log.info("Attempting cancel on reservation in invalid state: status={}", reservation.getStatus());

        assertThatThrownBy(() -> reservation.cancel(now))
                .isInstanceOf(InvalidReservationStateException.class);

        log.info("Cancel on CONFIRMED reservation correctly failed");
    }

    @Test
    void cancel_shouldThrowInvalidReservationStateException_whenReservationIsCancelled() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-01T10:00:00Z");
        Reservation reservation = buildReservation(ReservationStatus.CANCELLED, now.plusMinutes(10), now.minusMinutes(5));

        log.info("Attempting cancel on reservation in invalid state: status={}", reservation.getStatus());

        assertThatThrownBy(() -> reservation.cancel(now))
                .isInstanceOf(InvalidReservationStateException.class);

        log.info("Cancel on CANCELLED reservation correctly failed");
    }

    @Test
    void cancel_shouldThrowInvalidReservationStateException_whenReservationIsExpired() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-01T10:00:00Z");
        Reservation reservation = buildReservation(ReservationStatus.EXPIRED, now.minusMinutes(1), now.minusMinutes(10));

        log.info("Attempting cancel on reservation in invalid state: status={}", reservation.getStatus());

        assertThatThrownBy(() -> reservation.cancel(now))
                .isInstanceOf(InvalidReservationStateException.class);

        log.info("Cancel on EXPIRED reservation correctly failed");
    }

    @Test
    void expire_shouldChangeStatusToExpired_whenReservationIsHeldAndExpired() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-01T10:00:00Z");
        Reservation reservation = buildHeldReservation(now.minusMinutes(1), now.minusMinutes(10));

        log.info("Before expire: status={}, expiresAt={}, now={}",
                reservation.getStatus(), reservation.getExpiresAt(), now);

        reservation.expire(now);

        log.info("After expire: status={}, updatedAt={}",
                reservation.getStatus(), reservation.getUpdatedAt());

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.EXPIRED);
        assertThat(reservation.getUpdatedAt()).isEqualTo(now);
    }

    @Test
    void expire_shouldThrowReservationNotYetExpiredException_whenReservationIsNotYetExpired() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-01T10:00:00Z");
        Reservation reservation = buildHeldReservation(now.plusMinutes(5), now.minusMinutes(10));

        log.info("Attempting expire before expiresAt: status={}, expiresAt={}, now={}",
                reservation.getStatus(), reservation.getExpiresAt(), now);

        assertThatThrownBy(() -> reservation.expire(now))
                .isInstanceOf(ReservationNotYetExpiredException.class);

        log.info("Expire before deadline correctly failed");
    }

    @Test
    void expire_shouldThrowInvalidReservationStateException_whenReservationIsConfirmed() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-01T10:00:00Z");
        Reservation reservation = buildReservation(ReservationStatus.CONFIRMED, now.minusMinutes(1), now.minusMinutes(10));

        log.info("Attempting expire on reservation in invalid state: status={}", reservation.getStatus());

        assertThatThrownBy(() -> reservation.expire(now))
                .isInstanceOf(InvalidReservationStateException.class);

        log.info("Expire on CONFIRMED reservation correctly failed");
    }

    @Test
    void expire_shouldThrowInvalidReservationStateException_whenReservationIsCancelled() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-01T10:00:00Z");
        Reservation reservation = buildReservation(ReservationStatus.CANCELLED, now.minusMinutes(1), now.minusMinutes(10));

        log.info("Attempting expire on reservation in invalid state: status={}", reservation.getStatus());

        assertThatThrownBy(() -> reservation.expire(now))
                .isInstanceOf(InvalidReservationStateException.class);

        log.info("Expire on CANCELLED reservation correctly failed");
    }

    @Test
    void expire_shouldThrowInvalidReservationStateException_whenReservationIsAlreadyExpired() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-01T10:00:00Z");
        Reservation reservation = buildReservation(ReservationStatus.EXPIRED, now.minusMinutes(1), now.minusMinutes(10));

        log.info("Attempting expire on reservation in invalid state: status={}", reservation.getStatus());

        assertThatThrownBy(() -> reservation.expire(now))
                .isInstanceOf(InvalidReservationStateException.class);

        log.info("Expire on already EXPIRED reservation correctly failed");
    }

    @Test
    void isExpired_shouldReturnTrue_whenExpiresAtIsBeforeNow() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-01T10:00:00Z");
        Reservation reservation = buildHeldReservation(now.minusSeconds(1), now.minusMinutes(10));

        boolean result = reservation.isExpired(now);

        log.info("Checking isExpired before now: expiresAt={}, now={}, result={}",
                reservation.getExpiresAt(), now, result);

        assertThat(result).isTrue();
    }

    @Test
    void isExpired_shouldReturnTrue_whenExpiresAtEqualsNow() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-01T10:00:00Z");
        Reservation reservation = buildHeldReservation(now, now.minusMinutes(10));

        boolean result = reservation.isExpired(now);

        log.info("Checking isExpired at boundary: expiresAt={}, now={}, result={}",
                reservation.getExpiresAt(), now, result);

        assertThat(result).isTrue();
    }

    @Test
    void isExpired_shouldReturnFalse_whenExpiresAtIsAfterNow() {
        OffsetDateTime now = OffsetDateTime.parse("2026-04-01T10:00:00Z");
        Reservation reservation = buildHeldReservation(now.plusSeconds(1), now.minusMinutes(10));

        boolean result = reservation.isExpired(now);

        log.info("Checking isExpired after now: expiresAt={}, now={}, result={}",
                reservation.getExpiresAt(), now, result);

        assertThat(result).isFalse();
    }



    private Reservation buildHeldReservation(OffsetDateTime expiresAt, OffsetDateTime createdAt) {
        return buildReservation(ReservationStatus.HELD, expiresAt, createdAt);
    }

    private Reservation buildReservation(
            ReservationStatus status,
            OffsetDateTime expiresAt,
            OffsetDateTime createdAt
    ) {
        return new Reservation(
                1001L,
                2001L,
                1,
                status,
                expiresAt,
                createdAt,
                createdAt
        );
    }
}
