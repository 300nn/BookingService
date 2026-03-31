package dev.dev.booking_service.catalog.api.dto;


import java.time.OffsetDateTime;


public record ResourceResponse(
        Long id,
        String code,
        String name,
        String type,
        String status,
        OffsetDateTime startTime
) {}
