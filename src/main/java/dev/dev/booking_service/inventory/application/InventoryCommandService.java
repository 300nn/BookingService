package dev.dev.booking_service.inventory.application;

import dev.dev.booking_service.inventory.domain.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class InventoryCommandService {
    private final InventoryRepository inventoryRepository;

    public void reserve(Long resourceId, int quantity) {
        validateQuantity(quantity);
        inventoryRepository.reserveOrThrow(resourceId, quantity);
    }

    public void release(Long resourceId, int quantity) {
        validateQuantity(quantity);
        inventoryRepository.releaseOrThrow(resourceId, quantity);
    }

    public void confirm(Long resourceId, int quantity) {
        validateQuantity(quantity);
        inventoryRepository.confirmOrThrow(resourceId, quantity);
    }

    private void validateQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }
    }
}
