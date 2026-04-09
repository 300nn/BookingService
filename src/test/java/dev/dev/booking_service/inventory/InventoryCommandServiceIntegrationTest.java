package dev.dev.booking_service.inventory;

import dev.dev.booking_service.catalog.infrastructure.persistence.JpaResourceRepository;
import dev.dev.booking_service.inventory.application.InventoryCommandService;
import dev.dev.booking_service.inventory.domain.Inventory;
import dev.dev.booking_service.inventory.exceptions.InsufficientInventoryException;
import dev.dev.booking_service.inventory.exceptions.InvalidInventoryOperationException;
import dev.dev.booking_service.inventory.infrastructure.persistence.JpaInventoryRepository;
import dev.dev.booking_service.support.BaseIntegrationTest;
import dev.dev.booking_service.support.TestDataFactory;
import lombok.extern.log4j.Log4j2;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Основные сценарии тестирования InventoryCommandService:
 *Reserve
 * - reserve успешно увеличивает reservedQuantity
 * - reserve при нехватке ресурса кидает InsufficientInventoryException
 * - reserve при quantity <= 0 кидает IllegalArgumentException
 * Release
 * - release успешно уменьшает reservedQuantity
 * - release при попытке освободить больше, чем зарезервировано, кидает InvalidInventoryOperationException
 * - release при quantity <= 0 кидает IllegalArgumentException
 * Confirm
 * - confirm успешно переводит reserved -> confirmed
 * - confirm при reservedQuantity < quantity кидает InvalidInventoryOperationException
 * - confirm при quantity <= 0 кидает IllegalArgumentException
 */

@SpringBootTest
@Log4j2
class InventoryCommandServiceIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private InventoryCommandService inventoryCommandService;

    @Autowired
    private JpaInventoryRepository inventoryJpaRepository;

    @Autowired
    private JpaResourceRepository resourceJpaRepository;

    @Autowired
    private TestDataFactory testDataFactory;

    @BeforeEach
    void cleanUpBefore() {
        inventoryJpaRepository.deleteAll();
        resourceJpaRepository.deleteAll();
    }

    @AfterEach
    void cleanUpAfter() {
        inventoryJpaRepository.deleteAll();
        resourceJpaRepository.deleteAll();
    }

    @Test
    void reserve_shouldIncreaseReservedQuantity_whenEnoughInventoryExists() {
        Long resourceId = testDataFactory.createPublishedResourceWithInventory(10, 0, 0);

        log.info("Reserve start: resourceId={}, quantity=3", resourceId);

        inventoryCommandService.reserve(resourceId, 3);

        Inventory inventory = inventoryJpaRepository.findById(resourceId).orElseThrow();

        log.info("After reserve: total={}, reserved={}, confirmed={}",
                inventory.getTotalQuantity(),
                inventory.getReservedQuantity(),
                inventory.getConfirmedQuantity());

        assertThat(inventory.getReservedQuantity()).isEqualTo(3);
        assertThat(inventory.getConfirmedQuantity()).isEqualTo(0);
    }

    @Test
    void reserve_shouldThrowInsufficientInventoryException_whenNotEnoughInventoryExists() {
        Long resourceId = testDataFactory.createPublishedResourceWithInventory(10, 8, 1);

        log.info("Reserve attempt with insufficient inventory: resourceId={}, quantity=2", resourceId);

        assertThatThrownBy(() -> inventoryCommandService.reserve(resourceId, 2))
                .isInstanceOf(InsufficientInventoryException.class);

        Inventory inventory = inventoryJpaRepository.findById(resourceId).orElseThrow();

        log.info("After failed reserve: reserved={}, confirmed={}",
                inventory.getReservedQuantity(),
                inventory.getConfirmedQuantity());

        assertThat(inventory.getReservedQuantity()).isEqualTo(8);
    }

    @Test
    void reserve_shouldThrowIllegalArgumentException_whenQuantityBelowZero() {
        Long resourceId = testDataFactory.createPublishedResourceWithInventory(5, 1, 1);

        log.info("Reserve attempt with insufficient inventory: resourceId={}, quantity=-1", resourceId);

        assertThatThrownBy(() -> inventoryCommandService.reserve(resourceId, -1))
                .isInstanceOf(IllegalArgumentException.class);

        Inventory inventory = inventoryJpaRepository.findById(resourceId).orElseThrow();

        log.info("After failed reserve: reserved={}, confirmed={}",
                inventory.getReservedQuantity(),
                inventory.getConfirmedQuantity());

        assertThat(inventory.getReservedQuantity()).isEqualTo(1);
    }

    @Test
    void release_shouldDecreaseReservedQuantity_whenReservedAmountIsEnough() {
        Long resourceId = testDataFactory.createPublishedResourceWithInventory(10, 5, 0);

        log.info("Release start: resourceId={}, quantity=3", resourceId);

        inventoryCommandService.release(resourceId, 3);

        Inventory inventory = inventoryJpaRepository.findById(resourceId).orElseThrow();

        log.info("After release: reserved={}, confirmed={}",
                inventory.getReservedQuantity(),
                inventory.getConfirmedQuantity());

        assertThat(inventory.getReservedQuantity()).isEqualTo(2);
        assertThat(inventory.getConfirmedQuantity()).isZero();
    }

    @Test
    void release_shouldThrowInvalidInventoryOperationException_whenReleasingMoreThanReserved() {
        Long resourceId = testDataFactory.createPublishedResourceWithInventory(10, 2, 0);

        log.info("Release attempt with invalid quantity: resourceId={}, quantity=3", resourceId);

        assertThatThrownBy(() -> inventoryCommandService.release(resourceId, 3))
                .isInstanceOf(InvalidInventoryOperationException.class);

        Inventory inventory = inventoryJpaRepository.findById(resourceId).orElseThrow();

        log.info("After failed release: reserved={}, confirmed={}",
                inventory.getReservedQuantity(),
                inventory.getConfirmedQuantity());

        assertThat(inventory.getReservedQuantity()).isEqualTo(2);
        assertThat(inventory.getConfirmedQuantity()).isZero();
    }

    @Test
    void release_shouldThrowIllegalArgumentException_whenQuantityBelowZero() {
        Long resourceId = testDataFactory.createPublishedResourceWithInventory(5, 1, 1);

        log.info("Release attempt with insufficient inventory: resourceId={}, quantity=-1", resourceId);

        assertThatThrownBy(() -> inventoryCommandService.release(resourceId, -1))
                .isInstanceOf(IllegalArgumentException.class);

        Inventory inventory = inventoryJpaRepository.findById(resourceId).orElseThrow();

        log.info("After failed release: reserved={}, confirmed={}",
                inventory.getReservedQuantity(),
                inventory.getConfirmedQuantity());

        assertThat(inventory.getReservedQuantity()).isEqualTo(1);
    }

    @Test
    void confirm_shouldMoveReservedQuantityToConfirmed_whenReservedAmountIsEnough() {
        Long resourceId = testDataFactory.createPublishedResourceWithInventory(10, 4, 1);

        log.info("Confirm start: resourceId={}, quantity=3", resourceId);

        inventoryCommandService.confirm(resourceId, 3);

        Inventory inventory = inventoryJpaRepository.findById(resourceId).orElseThrow();

        log.info("After confirm: reserved={}, confirmed={}",
                inventory.getReservedQuantity(),
                inventory.getConfirmedQuantity());

        assertThat(inventory.getReservedQuantity()).isEqualTo(1);
        assertThat(inventory.getConfirmedQuantity()).isEqualTo(4);
    }

    @Test
    void confirm_shouldThrowInvalidInventoryOperationException_whenReservedAmountIsNotEnough() {
        Long resourceId = testDataFactory.createPublishedResourceWithInventory(10, 1, 2);

        log.info("Confirm attempt with insufficient reserved: resourceId={}, quantity=2", resourceId);

        assertThatThrownBy(() -> inventoryCommandService.confirm(resourceId, 2))
                .isInstanceOf(InvalidInventoryOperationException.class);

        Inventory inventory = inventoryJpaRepository.findById(resourceId).orElseThrow();

        log.info("After failed confirm: reserved={}, confirmed={}",
                inventory.getReservedQuantity(),
                inventory.getConfirmedQuantity());

        assertThat(inventory.getReservedQuantity()).isEqualTo(1);
        assertThat(inventory.getConfirmedQuantity()).isEqualTo(2);
    }

    @Test
    void confirm_shouldThrowIllegalArgumentException_whenQuantityBelowZero() {
        Long resourceId = testDataFactory.createPublishedResourceWithInventory(5, 1, 1);

        log.info("Confirm attempt with insufficient inventory: resourceId={}, quantity=-1", resourceId);

        assertThatThrownBy(() -> inventoryCommandService.confirm(resourceId, -1))
                .isInstanceOf(IllegalArgumentException.class);

        Inventory inventory = inventoryJpaRepository.findById(resourceId).orElseThrow();

        log.info("After failed confirm: reserved={}, confirmed={}",
                inventory.getReservedQuantity(),
                inventory.getConfirmedQuantity());

        assertThat(inventory.getReservedQuantity()).isEqualTo(1);
    }

    /*private Long prepareInventory(int totalQuantity, int reservedQuantity, int confirmedQuantity) {
        OffsetDateTime now = timeProvider.now();

        Resource resource = new Resource(
                "INV-" + System.nanoTime(),
                "Inventory Test Resource",
                ResourceType.FLIGHT,
                ResourceStatus.PUBLISHED,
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
    }*/
}
