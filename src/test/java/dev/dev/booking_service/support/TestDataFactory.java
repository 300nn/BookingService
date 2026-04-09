package dev.dev.booking_service.support;

import dev.dev.booking_service.catalog.domain.Resource;
import dev.dev.booking_service.catalog.domain.ResourceStatus;
import dev.dev.booking_service.catalog.domain.ResourceType;
import dev.dev.booking_service.catalog.infrastructure.persistence.JpaResourceRepository;
import dev.dev.booking_service.common.utils.TimeProvider;
import dev.dev.booking_service.inventory.domain.Inventory;
import dev.dev.booking_service.inventory.infrastructure.persistence.JpaInventoryRepository;
import dev.dev.booking_service.reservation.domain.Reservation;
import dev.dev.booking_service.reservation.domain.ReservationRepository;
import dev.dev.booking_service.reservation.domain.ReservationStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Component
@RequiredArgsConstructor
public class TestDataFactory {

    private final JpaResourceRepository resourceJpaRepository;
    private final JpaInventoryRepository inventoryJpaRepository;
    private final ReservationRepository reservationRepository;
    private final TimeProvider timeProvider;

    public Long createResourceWithInventory(
            String code,
            ResourceStatus resourceStatus,
            int totalQuantity,
            int reservedQuantity,
            int confirmedQuantity
    ) {
        OffsetDateTime now = timeProvider.now();

        Resource resource = new Resource(
                code,
                "Test Resource " + code,
                ResourceType.FLIGHT,
                resourceStatus,
                now.plusDays(1),
                now
        );
        Resource savedResource = resourceJpaRepository.saveAndFlush(resource);

        Inventory inventory = new Inventory(
                savedResource.getId(),
                totalQuantity,
                reservedQuantity,
                confirmedQuantity,
                now,
                now
        );
        inventoryJpaRepository.saveAndFlush(inventory);

        return savedResource.getId();
    }

    public Long createPublishedResourceWithInventory(
            int totalQuantity,
            int reservedQuantity,
            int confirmedQuantity
    ) {
        return createResourceWithInventory(
                "RES-" + System.nanoTime(),
                ResourceStatus.PUBLISHED,
                totalQuantity,
                reservedQuantity,
                confirmedQuantity
        );
    }

    public Long createHeldReservation(int quantity, boolean expired) {
        OffsetDateTime now = timeProvider.now();
        Long resourceId = createPublishedResourceWithInventory(10, quantity, 0);

        OffsetDateTime expiresAt = expired
                ? now.minusMinutes(1)
                : now.plusMinutes(10);

        Reservation reservation = new Reservation(
                1001L,
                resourceId,
                quantity,
                ReservationStatus.HELD,
                expiresAt,
                now,
                now
        );

        return reservationRepository.saveAndFlush(reservation).getId();
    }

    public Long createConfirmedReservation() {
        OffsetDateTime now = timeProvider.now();
        Long resourceId = createPublishedResourceWithInventory(10, 0, 1);

        Reservation reservation = new Reservation(
                1001L,
                resourceId,
                1,
                ReservationStatus.CONFIRMED,
                now.plusMinutes(10),
                now,
                now
        );

        return reservationRepository.saveAndFlush(reservation).getId();
    }

    public Long createConfirmedReservation(boolean expired) {
        OffsetDateTime now = timeProvider.now();
        OffsetDateTime expiresAt = expired? now.minusMinutes(1) : now.plusMinutes(10);
        Long resourceId = createPublishedResourceWithInventory(10, 0, 1);

        Reservation reservation = new Reservation(
                1001L,
                resourceId,
                1,
                ReservationStatus.CONFIRMED,
                expiresAt,
                now,
                now
        );

        return reservationRepository.saveAndFlush(reservation).getId();
    }

    public Long createCancelledReservation() {
        OffsetDateTime now = timeProvider.now();
        Long resourceId = createPublishedResourceWithInventory(10, 0, 0);

        Reservation reservation = new Reservation(
                1001L,
                resourceId,
                1,
                ReservationStatus.CANCELLED,
                now.plusMinutes(10),
                now,
                now
        );

        return reservationRepository.saveAndFlush(reservation).getId();
    }

    public Long createCancelledReservation(boolean expired) {
        OffsetDateTime now = timeProvider.now();
        OffsetDateTime expiresAt = expired? now.minusMinutes(1) : now.plusMinutes(10);

        Long resourceId = createPublishedResourceWithInventory(10, 0, 0);

        Reservation reservation = new Reservation(
                1001L,
                resourceId,
                1,
                ReservationStatus.CANCELLED,
                expiresAt,
                now,
                now
        );

        return reservationRepository.saveAndFlush(reservation).getId();
    }
}