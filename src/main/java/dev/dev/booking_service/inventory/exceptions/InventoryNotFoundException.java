package dev.dev.booking_service.inventory.exceptions;

import dev.dev.booking_service.common.exceptions.NotFoundException;

public class InventoryNotFoundException extends NotFoundException {
    public InventoryNotFoundException(Long resourceId) {
        super("Inventory not found for resource: " + resourceId);
    }
}
