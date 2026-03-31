package dev.dev.booking_service.catalog.domain;

import java.util.List;

public interface ResourceRepository {
    List<Resource> findAll();
    List<Resource> findPublishedResources();
    Resource findByIdOrThrow(Long id);
}
