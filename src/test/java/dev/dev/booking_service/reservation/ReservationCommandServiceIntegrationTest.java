package dev.dev.booking_service.reservation;

import dev.dev.booking_service.catalog.infrastructure.persistence.JpaResourceRepository;
import dev.dev.booking_service.inventory.domain.Inventory;
import dev.dev.booking_service.inventory.exceptions.InsufficientInventoryException;
import dev.dev.booking_service.inventory.infrastructure.persistence.JpaInventoryRepository;
import dev.dev.booking_service.reservation.api.dto.CreateReservationRequest;
import dev.dev.booking_service.reservation.api.dto.ReservationResponse;
import dev.dev.booking_service.reservation.application.ReservationCommandService;
import dev.dev.booking_service.reservation.domain.Reservation;
import dev.dev.booking_service.reservation.domain.ReservationRepository;
import dev.dev.booking_service.reservation.domain.ReservationStatus;
import dev.dev.booking_service.reservation.exceptions.InvalidReservationStateException;
import dev.dev.booking_service.reservation.exceptions.ReservationExpiredException;
import dev.dev.booking_service.reservation.exceptions.ReservationNotFoundException;
import dev.dev.booking_service.reservation.exceptions.ReservationNotYetExpiredException;
import dev.dev.booking_service.support.BaseIntegrationTest;
import dev.dev.booking_service.support.TestDataFactory;
import lombok.extern.log4j.Log4j2;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Log4j2
class ReservationCommandServiceIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private ReservationCommandService reservationCommandService;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private JpaInventoryRepository inventoryJpaRepository;

    @Autowired
    private JpaResourceRepository resourceJpaRepository;

    @Autowired
    private TestDataFactory testDataFactory;

    @BeforeEach
    void cleanUpBefore() {
        log.info("Cleaning database before test");
        reservationRepository.deleteAll();
        inventoryJpaRepository.deleteAll();
        resourceJpaRepository.deleteAll();
    }

    @AfterEach
    void cleanUpAfter() {
        log.info("Cleaning database after test");
        reservationRepository.deleteAll();
        inventoryJpaRepository.deleteAll();
        resourceJpaRepository.deleteAll();
    }

    @Test
    void createReservation_shouldCreateHeldReservationAndReserveInventory() {
        Long resourceId = testDataFactory.createPublishedResourceWithInventory(10, 0, 0);

        CreateReservationRequest request = new CreateReservationRequest(1001L, resourceId, 2);

        log.info("Creating reservation: userId={}, resourceId={}, quantity={}",
                request.userId(), request.resourceId(), request.quantity());

        ReservationResponse response = reservationCommandService.createReservation(request);

        Reservation reservation = reservationRepository.findByIdOrThrow(response.id());
        Inventory inventory = inventoryJpaRepository.findById(resourceId).orElseThrow();

        log.info("After create: reservationStatus={}, inventoryReserved={}, inventoryConfirmed={}",
                reservation.getStatus(), inventory.getReservedQuantity(), inventory.getConfirmedQuantity());

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.HELD);
        assertThat(reservation.getQuantity()).isEqualTo(2);
        assertThat(inventory.getReservedQuantity()).isEqualTo(2);
        assertThat(inventory.getConfirmedQuantity()).isZero();
        assertThat(response.status()).isEqualTo(ReservationStatus.HELD.name());
    }

    @Test
    void createReservation_shouldThrowInsufficientInventoryException_whenNotEnoughInventory() {
        Long resourceId = testDataFactory.createPublishedResourceWithInventory(10, 9, 1); // available = 0

        CreateReservationRequest request = new CreateReservationRequest(1001L, resourceId, 1);

        log.info("Creating reservation with insufficient inventory: resourceId={}, quantity={}",
                request.resourceId(), request.quantity());

        assertThatThrownBy(() -> reservationCommandService.createReservation(request))
                .isInstanceOf(InsufficientInventoryException.class);

        List<Reservation> reservations = reservationRepository.findAll();
        Inventory inventory = inventoryJpaRepository.findById(resourceId).orElseThrow();

        assertThat(reservations).isEmpty();
        assertThat(inventory.getReservedQuantity()).isEqualTo(9);
        assertThat(inventory.getConfirmedQuantity()).isEqualTo(1);
    }

    @Test
    void confirmReservation_shouldChangeStatusToConfirmedAndConfirmInventory() {
        Long reservationId = testDataFactory.createHeldReservation(1, false);

        log.info("Confirming reservation: id={}", reservationId);

        ReservationResponse response = reservationCommandService.confirmReservation(reservationId);

        Reservation reservation = reservationRepository.findByIdOrThrow(reservationId);
        Inventory inventory = inventoryJpaRepository.findById(reservation.getResourceId()).orElseThrow();

        log.info("After confirm: reservationStatus={}, inventoryReserved={}, inventoryConfirmed={}",
                reservation.getStatus(), inventory.getReservedQuantity(), inventory.getConfirmedQuantity());

        assertThat(response.status()).isEqualTo(ReservationStatus.CONFIRMED.name());
        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(inventory.getReservedQuantity()).isZero();
        assertThat(inventory.getConfirmedQuantity()).isEqualTo(1);
    }

    @Test
    void confirmReservation_shouldThrowReservationExpiredException_whenReservationIsExpired() {
        Long reservationId = testDataFactory.createHeldReservation(1, true);

        log.info("Confirming expired reservation: id={}", reservationId);

        assertThatThrownBy(() -> reservationCommandService.confirmReservation(reservationId))
                .isInstanceOf(ReservationExpiredException.class);

        Reservation reservation = reservationRepository.findByIdOrThrow(reservationId);
        Inventory inventory = inventoryJpaRepository.findById(reservation.getResourceId()).orElseThrow();

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.HELD);
        assertThat(inventory.getReservedQuantity()).isEqualTo(1);
        assertThat(inventory.getConfirmedQuantity()).isZero();
    }

    @Test
    void confirmReservation_shouldThrowReservationNotFoundException_whenReservationDoesNotExist() {
        log.info("Confirming missing reservation");

        assertThatThrownBy(() -> reservationCommandService.confirmReservation(999999L))
                .isInstanceOf(ReservationNotFoundException.class);
    }

    @Test
    void cancelReservation_shouldChangeStatusToCancelledAndReleaseInventory() {
        Long reservationId = testDataFactory.createHeldReservation(1, false);

        log.info("Cancelling reservation: id={}", reservationId);

        ReservationResponse response = reservationCommandService.cancelReservation(reservationId);

        Reservation reservation = reservationRepository.findByIdOrThrow(reservationId);
        Inventory inventory = inventoryJpaRepository.findById(reservation.getResourceId()).orElseThrow();

        log.info("After cancel: reservationStatus={}, inventoryReserved={}, inventoryConfirmed={}",
                reservation.getStatus(), inventory.getReservedQuantity(), inventory.getConfirmedQuantity());

        assertThat(response.status()).isEqualTo(ReservationStatus.CANCELLED.name());
        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CANCELLED);
        assertThat(inventory.getReservedQuantity()).isZero();
        assertThat(inventory.getConfirmedQuantity()).isZero();
    }

    @Test
    void cancelReservation_shouldThrowInvalidReservationStateException_whenReservationAlreadyConfirmed() {
        Long reservationId = testDataFactory.createConfirmedReservation();

        log.info("Cancelling already confirmed reservation: id={}", reservationId);

        assertThatThrownBy(() -> reservationCommandService.cancelReservation(reservationId))
                .isInstanceOf(InvalidReservationStateException.class);

        Reservation reservation = reservationRepository.findByIdOrThrow(reservationId);
        Inventory inventory = inventoryJpaRepository.findById(reservation.getResourceId()).orElseThrow();

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(inventory.getReservedQuantity()).isZero();
        assertThat(inventory.getConfirmedQuantity()).isEqualTo(1);
    }

    @Test
    void expireReservation_shouldChangeStatusToExpiredAndReleaseInventory() {
        Long reservationId = testDataFactory.createHeldReservation(1, true);

        log.info("Expiring reservation: id={}", reservationId);

        ReservationResponse response = reservationCommandService.expireReservation(reservationId);

        Reservation reservation = reservationRepository.findByIdOrThrow(reservationId);
        Inventory inventory = inventoryJpaRepository.findById(reservation.getResourceId()).orElseThrow();

        log.info("After expire: reservationStatus={}, inventoryReserved={}, inventoryConfirmed={}",
                reservation.getStatus(), inventory.getReservedQuantity(), inventory.getConfirmedQuantity());

        assertThat(response.status()).isEqualTo(ReservationStatus.EXPIRED.name());
        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.EXPIRED);
        assertThat(inventory.getReservedQuantity()).isZero();
        assertThat(inventory.getConfirmedQuantity()).isZero();
    }

    @Test
    void expireReservation_shouldThrowReservationNotYetExpiredException_whenReservationIsNotYetExpired() {
        Long reservationId = testDataFactory.createHeldReservation(1, false);

        log.info("Expiring not yet expired reservation: id={}", reservationId);

        assertThatThrownBy(() -> reservationCommandService.expireReservation(reservationId))
                .isInstanceOf(ReservationNotYetExpiredException.class);

        Reservation reservation = reservationRepository.findByIdOrThrow(reservationId);
        Inventory inventory = inventoryJpaRepository.findById(reservation.getResourceId()).orElseThrow();

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.HELD);
        assertThat(inventory.getReservedQuantity()).isEqualTo(1);
        assertThat(inventory.getConfirmedQuantity()).isZero();
    }
}
