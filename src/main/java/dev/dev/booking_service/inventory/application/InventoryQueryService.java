package dev.dev.booking_service.inventory.application;

import dev.dev.booking_service.inventory.domain.Inventory;
import dev.dev.booking_service.inventory.domain.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InventoryQueryService {
    private final InventoryRepository inventoryRepository;

    public Inventory getInventoryById(Long resourceId) {
        return inventoryRepository.findByResourceIdOrThrow(resourceId);
    }

}
