package dev.dev.booking_service.catalog.api.dto;

public record ResourceAvailabilityResponse (
    Long resourceId,
    Integer totalQuantity,
    Integer reservedQuantity,
    Integer confirmedQuantity,
    Integer availableQuantity
) {}
