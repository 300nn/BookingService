package dev.dev.booking_service.common.idempotency.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.dev.booking_service.common.idempotency.domain.IdempotencyEntity;
import dev.dev.booking_service.common.idempotency.domain.IdempotencyOperation;
import dev.dev.booking_service.common.idempotency.domain.IdempotencyStatus;
import dev.dev.booking_service.common.idempotency.exceptions.IdempotencyConflictException;
import dev.dev.booking_service.common.idempotency.exceptions.MissingIdempotencyKeyException;
import dev.dev.booking_service.common.idempotency.infrastructure.helper.IdempotencyRequestHasher;
import dev.dev.booking_service.common.idempotency.infrastructure.persistence.JpaIdempotencyKeysRepository;
import dev.dev.booking_service.common.utils.TimeProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
public class IdempotencyService {
    private final JpaIdempotencyKeysRepository idempotencyJpaRepository;
    private final IdempotencyRequestHasher requestHasher;
    private final ObjectMapper objectMapper;
    private final TimeProvider timeProvider;

    @Transactional
    public <T> T execute(
            IdempotencyOperation operation,
            String idempotencyKey,
            Object request,
            Class<T> responseType,
            Supplier<T> action
    ) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new MissingIdempotencyKeyException();
        }

        String requestHash = requestHasher.hash(request);
        OffsetDateTime now = timeProvider.now();

        Optional<IdempotencyEntity> existingOptional =
                idempotencyJpaRepository.findByOperationAndIdempotencyKey(operation, idempotencyKey);

        if (existingOptional.isPresent()) {
            IdempotencyEntity existing = existingOptional.get();

            if (!existing.getRequestHash().equals(requestHash)) {
                throw new IdempotencyConflictException(
                        "Idempotency key was already used with a different request payload"
                );
            }

            if (existing.getStatus() == IdempotencyStatus.IN_PROGRESS) {
                throw new IdempotencyConflictException(
                        "Request with this idempotency key is already in progress"
                );
            }

            if (existing.getStatus() == IdempotencyStatus.COMPLETED) {
                return deserialize(existing.getResponseJson(), responseType);
            }
        }

        try {
            IdempotencyEntity created = new IdempotencyEntity(
                    operation,
                    idempotencyKey,
                    requestHash,
                    IdempotencyStatus.IN_PROGRESS,
                    now,
                    now
            );

            idempotencyJpaRepository.saveAndFlush(created);

            T response = action.get();

            created.complete(serialize(response), timeProvider.now());
            idempotencyJpaRepository.save(created);

            return response;

        } catch (DataIntegrityViolationException ex) {
            throw new IdempotencyConflictException(
                    "Concurrent request with the same idempotency key is already being processed"
            );
        } catch (RuntimeException ex) {
            idempotencyJpaRepository.findByOperationAndIdempotencyKey(operation, idempotencyKey)
                    .ifPresent(entity -> {
                        if (entity.getStatus() == IdempotencyStatus.IN_PROGRESS) {
                            idempotencyJpaRepository.delete(entity);
                        }
                    });
            throw ex;
        }
    }

    private String serialize(Object response) {
        try {
            return objectMapper.writeValueAsString(response);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize idempotent response", ex);
        }
    }

    private <T> T deserialize(String responseJson, Class<T> responseType) {
        try {
            return objectMapper.readValue(responseJson, responseType);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to deserialize idempotent response", ex);
        }
    }
    
}
