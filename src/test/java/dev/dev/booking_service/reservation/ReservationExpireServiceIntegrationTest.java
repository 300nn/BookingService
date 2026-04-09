package dev.dev.booking_service.reservation;

import dev.dev.booking_service.catalog.infrastructure.persistence.JpaResourceRepository;
import dev.dev.booking_service.inventory.domain.Inventory;
import dev.dev.booking_service.inventory.infrastructure.persistence.JpaInventoryRepository;
import dev.dev.booking_service.reservation.application.ReservationExpireService;
import dev.dev.booking_service.reservation.domain.Reservation;
import dev.dev.booking_service.reservation.domain.ReservationExpireBatchResult;
import dev.dev.booking_service.reservation.domain.ReservationRepository;
import dev.dev.booking_service.reservation.domain.ReservationStatus;
import dev.dev.booking_service.support.BaseIntegrationTest;
import dev.dev.booking_service.support.TestDataFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class ReservationExpireServiceIntegrationTest extends BaseIntegrationTest {
    @Autowired
    private ReservationExpireService reservationExpireService;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private JpaResourceRepository resourceJpaRepository;

    @Autowired
    private JpaInventoryRepository inventoryJpaRepository;

    @Autowired
    private TestDataFactory testDataFactory;

    @BeforeEach
    void cleanUpBefore() {
        reservationRepository.deleteAll();
        inventoryJpaRepository.deleteAll();
        resourceJpaRepository.deleteAll();
    }

    @AfterEach
    void cleanUpAfter() {
        reservationRepository.deleteAll();
        inventoryJpaRepository.deleteAll();
        resourceJpaRepository.deleteAll();
    }

    @Test
    void expireExpiredReservations_shouldExpireHeldExpiredReservations() {
        Long reservationId = testDataFactory.createHeldReservation(5, true);

        ReservationExpireBatchResult result =
                reservationExpireService.expireReservations(100);

        assertThat(result.proceed()).isEqualTo(1);
        assertThat(result.expired()).isEqualTo(1);
        assertThat(result.conflicts()).isZero();
        assertThat(result.failed()).isZero();

        Reservation reservation = reservationRepository.findByIdOrThrow(reservationId);
        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.EXPIRED);

        Inventory inventory = inventoryJpaRepository.findById(reservation.getResourceId()).orElseThrow();
        assertThat(inventory.getReservedQuantity()).isZero();
        assertThat(inventory.getConfirmedQuantity()).isZero();
    }

    @Test
    void expireExpiredReservations_shouldSkipNotYetExpiredHeldReservations() {
        Long reservationId = testDataFactory.createHeldReservation(5, false);

        ReservationExpireBatchResult result =
                reservationExpireService.expireReservations(100);

        assertThat(result.proceed()).isZero();
        assertThat(result.expired()).isZero();
        assertThat(result.conflicts()).isZero();
        assertThat(result.failed()).isZero();

        Reservation reservation = reservationRepository.findByIdOrThrow(reservationId);
        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.HELD);

        Inventory inventory = inventoryJpaRepository.findById(reservation.getResourceId()).orElseThrow();
        assertThat(inventory.getReservedQuantity()).isEqualTo(5);
        assertThat(inventory.getConfirmedQuantity()).isZero();
    }

    @Test
    void expireExpiredReservations_shouldSkipNonHeldReservations() {
        Long confirmedId = testDataFactory.createConfirmedReservation(true);
        Long cancelledId = testDataFactory.createCancelledReservation(true);

        ReservationExpireBatchResult result =
                reservationExpireService.expireReservations(100);

        assertThat(result.proceed()).isZero();
        assertThat(result.expired()).isZero();
        assertThat(result.conflicts()).isZero();
        assertThat(result.failed()).isZero();

        assertThat(reservationRepository.findByIdOrThrow(confirmedId).getStatus())
                .isEqualTo(ReservationStatus.CONFIRMED);

        assertThat(reservationRepository.findByIdOrThrow(cancelledId).getStatus())
                .isEqualTo(ReservationStatus.CANCELLED);
    }

    @Test
    void expireExpiredReservations_shouldRespectBatchLimit() {
        for (int i = 0; i < 5; i++) {
            testDataFactory.createHeldReservation(1, true);
        }

        ReservationExpireBatchResult result =
                reservationExpireService.expireReservations(3);

        assertThat(result.proceed()).isEqualTo(3);
        assertThat(result.expired()).isEqualTo(3);
        assertThat(result.conflicts()).isZero();
        assertThat(result.failed()).isZero();

        long expiredCount = reservationRepository.findAllByStatus(ReservationStatus.EXPIRED).size();
        assertThat(expiredCount).isEqualTo(3);
    }


}
