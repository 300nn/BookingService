package dev.dev.booking_service.inventory.domain;

public interface InventoryRepository {
    Inventory findByResourceIdOrThrow(Long resourceId);
    void reserveOrThrow(Long resourceId, int quantity);
    void releaseOrThrow(Long resourceId, int quantity);
    void confirmOrThrow(Long resourceId, int quantity);
}
