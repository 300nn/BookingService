package dev.dev.booking_service.catalog.infrastructure.persistence;

import dev.dev.booking_service.catalog.domain.Resource;
import dev.dev.booking_service.catalog.domain.ResourceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JpaResourceRepository extends JpaRepository<Resource, Long> {
    List<Resource> findAllByStatus(ResourceStatus status);
}
