package dev.dev.booking_service.common.idempotency.infrastructure.persistence;

import dev.dev.booking_service.common.idempotency.domain.IdempotencyEntity;
import dev.dev.booking_service.common.idempotency.domain.IdempotencyOperation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface JpaIdempotencyKeysRepository extends JpaRepository<IdempotencyEntity, Long> {
    Optional<IdempotencyEntity> findByOperationAndIdempotencyKey(
            IdempotencyOperation operation,
            String idempotencyKey);
}
