package dev.dev.booking_service.inventory.infrastructure.persistence;

import dev.dev.booking_service.inventory.domain.Inventory;
import dev.dev.booking_service.inventory.domain.InventoryRepository;
import dev.dev.booking_service.inventory.exceptions.InsufficientInventoryException;
import dev.dev.booking_service.inventory.exceptions.InvalidInventoryOperationException;
import dev.dev.booking_service.inventory.exceptions.InventoryNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JpaInventoryRepositoryAdapter implements InventoryRepository {

    private final JpaInventoryRepository jpaInventoryRepository;
    private final JdbcInventoryRepository jdbcInventoryRepository;

    @Override
    public Inventory findByResourceIdOrThrow(Long resourceId) {
        return jpaInventoryRepository.findById(resourceId)
                .orElseThrow(() -> new InventoryNotFoundException(resourceId));
    }

    @Override
    public void reserveOrThrow(Long resourceId, int quantity) {
        boolean success = jdbcInventoryRepository.reserve(resourceId, quantity);
        if (!success) {
            throw new InsufficientInventoryException("Not enough available inventory for resourceId=" + resourceId + ", quantity=" + quantity);
        }
    }

    @Override
    public void releaseOrThrow(Long resourceId, int quantity) {
        boolean updated = jdbcInventoryRepository.release(resourceId, quantity);
        if (!updated) {
            throw new InvalidInventoryOperationException(
                    "Unable to release inventory for resourceId=" + resourceId + ", quantity=" + quantity
            );
        }
    }

    @Override
    public void confirmOrThrow(Long resourceId, int quantity) {
        boolean updated = jdbcInventoryRepository.confirm(resourceId, quantity);
        if (!updated) {
            throw new InvalidInventoryOperationException(
                    "Unable to confirm inventory for resourceId=" + resourceId + ", quantity=" + quantity
            );
        }
    }
}
