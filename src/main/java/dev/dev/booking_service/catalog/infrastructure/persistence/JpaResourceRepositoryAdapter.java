package dev.dev.booking_service.catalog.infrastructure.persistence;

import dev.dev.booking_service.catalog.domain.Resource;
import dev.dev.booking_service.catalog.domain.ResourceRepository;
import dev.dev.booking_service.catalog.domain.ResourceStatus;
import dev.dev.booking_service.common.exceptions.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class JpaResourceRepositoryAdapter implements ResourceRepository {
    private final JpaResourceRepository jpaResourceRepository;

    @Override
    public List<Resource> findAll() {
        return jpaResourceRepository.findAll();
    }

    @Override
    public List<Resource> findPublishedResources() {
        return jpaResourceRepository.findAllByStatus(ResourceStatus.PUBLISHED);
    }

    @Override
    public Resource findByIdOrThrow(Long id) {
        return jpaResourceRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Resource not found: " + id));
    }
}
