package dev.dev.booking_service.catalog.application;

import dev.dev.booking_service.catalog.api.dto.ResourceAvailabilityResponse;
import dev.dev.booking_service.catalog.api.dto.ResourceResponse;
import dev.dev.booking_service.catalog.domain.Resource;
import dev.dev.booking_service.catalog.domain.ResourceRepository;
import dev.dev.booking_service.catalog.infrastructure.mapper.ResourceApiMapper;
import dev.dev.booking_service.inventory.application.InventoryQueryService;
import dev.dev.booking_service.inventory.domain.Inventory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogQueryService {
    private final ResourceRepository resourceRepository;
    private final InventoryQueryService inventoryQueryService;

    public List<ResourceResponse> getPublishedResources() {
        return resourceRepository.findPublishedResources().stream()
                .map(ResourceApiMapper::toResourceResponse)
                .toList();
    }

    public ResourceResponse getResourceById(Long id) {
        Resource resource = resourceRepository.findByIdOrThrow(id);
        return ResourceApiMapper.toResourceResponse(resource);
    }

    public ResourceAvailabilityResponse getResourceAvailabilityById(Long id) {
        Resource resource = resourceRepository.findByIdOrThrow(id);
        Inventory inventory = inventoryQueryService.getInventoryById(resource.getId());

        return new ResourceAvailabilityResponse(
                inventory.getResourceId(),
                inventory.getTotalQuantity(),
                inventory.getReservedQuantity(),
                inventory.getConfirmedQuantity(),
                inventory.getTotalQuantity()
                        - inventory.getReservedQuantity()
                        - inventory.getConfirmedQuantity()
        );
    }
}
