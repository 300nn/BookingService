package dev.dev.booking_service.catalog.api;

import dev.dev.booking_service.catalog.api.dto.ResourceAvailabilityResponse;
import dev.dev.booking_service.catalog.api.dto.ResourceResponse;
import dev.dev.booking_service.catalog.application.CatalogQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/resources")
public class ResourcesController {
    private final CatalogQueryService catalogQueryService;

    @GetMapping
    public List<ResourceResponse> getResources() {
        return catalogQueryService.getPublishedResources();
    }

    @GetMapping("/{id}")
    public ResourceResponse getResource(@PathVariable Long id) {
        return catalogQueryService.getResourceById(id);
    }

    @GetMapping("/{id}/availability")
    public ResourceAvailabilityResponse getAvailability(@PathVariable Long id) {
        return catalogQueryService.getResourceAvailabilityById(id);
    }
}
