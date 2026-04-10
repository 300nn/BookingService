package dev.dev.booking_service.reservation;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.dev.booking_service.catalog.infrastructure.persistence.JpaResourceRepository;
import dev.dev.booking_service.common.idempotency.domain.IdempotencyEntity;
import dev.dev.booking_service.common.idempotency.domain.IdempotencyOperation;
import dev.dev.booking_service.common.idempotency.domain.IdempotencyStatus;
import dev.dev.booking_service.common.idempotency.infrastructure.persistence.JpaIdempotencyKeysRepository;
import dev.dev.booking_service.common.utils.TimeProvider;
import dev.dev.booking_service.inventory.domain.Inventory;
import dev.dev.booking_service.inventory.infrastructure.persistence.JpaInventoryRepository;
import dev.dev.booking_service.reservation.api.dto.CreateReservationRequest;
import dev.dev.booking_service.reservation.api.dto.ReservationResponse;
import dev.dev.booking_service.reservation.domain.ReservationRepository;
import dev.dev.booking_service.support.BaseIntegrationTest;
import dev.dev.booking_service.support.TestDataFactory;
import lombok.SneakyThrows;
import lombok.extern.log4j.Log4j2;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Log4j2
class ReservationControllerIdempotencyIntegrationTest extends BaseIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JpaResourceRepository resourceJpaRepository;

    @Autowired
    private JpaIdempotencyKeysRepository idempotencyKeysRepository;

    @Autowired
    private JpaInventoryRepository inventoryJpaRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private TestDataFactory testDataFactory;

    @Autowired
    TimeProvider timeProvider;

    @BeforeEach
    void cleanUpBefore() {
        reservationRepository.deleteAll();
        idempotencyKeysRepository.deleteAll();
        inventoryJpaRepository.deleteAll();
        resourceJpaRepository.deleteAll();
    }

    @AfterEach
    void cleanUpAfter() {
        reservationRepository.deleteAll();
        idempotencyKeysRepository.deleteAll();
        inventoryJpaRepository.deleteAll();
        resourceJpaRepository.deleteAll();
    }

    @Test
    void shouldReturnBadRequestWhenIdempotencyKeyHeaderIsMissing() throws Exception {
        Long resourceId = testDataFactory.createPublishedResourceWithInventory(10, 0 ,0);

        CreateReservationRequest request = new CreateReservationRequest(
                1001L,
                resourceId,
                2
        );

        mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Missing required Idempotency-Key header"));

        assertThat(reservationRepository.findAll()).isEmpty();
        assertThat(idempotencyKeysRepository.findAll()).isEmpty();

        Inventory inventory = inventoryJpaRepository.findById(resourceId).orElseThrow();
        assertThat(inventory.getReservedQuantity()).isZero();
        assertThat(inventory.getConfirmedQuantity()).isZero();
    }

    @Test
    void shouldReturnConflictForDuplicateCreateReservationRequestsInProgress() throws Exception {
        Long resourceId = testDataFactory.createPublishedResourceWithInventory(10, 0 ,0);

        CreateReservationRequest request = new CreateReservationRequest(
                1001L,
                resourceId,
                2
        );

        createIdempotencyKey(
                IdempotencyOperation.CREATE_RESERVATION,
                "test-idempotency-key-in-progress",
                hashRequest(request),
                IdempotencyStatus.IN_PROGRESS,
                null
        );

        mockMvc.perform(post("/api/v1/reservations")
                        .header("Idempotency-Key", "test-idempotency-key-in-progress")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Request with this idempotency key is already in progress"));

        assertThat(reservationRepository.findAll()).isEmpty();
        assertThat(idempotencyKeysRepository.findAll()).hasSize(1);

        Inventory inventory = inventoryJpaRepository.findById(resourceId).orElseThrow();
        assertThat(inventory.getReservedQuantity()).isZero();
        assertThat(inventory.getConfirmedQuantity()).isZero();
    }

    @Test
    void shouldReturnSameResponseForDuplicateCreateReservationRequestsWithSameKeyAndPayload() throws Exception {
        Long resourceId = testDataFactory.createPublishedResourceWithInventory(10, 0 ,0);

        CreateReservationRequest request = new CreateReservationRequest(
                1001L,
                resourceId,
                2
        );

        String key = "test-idempotency-key-same-payload";

        String firstResponseBody = mockMvc.perform(post("/api/v1/reservations")
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String secondResponseBody = mockMvc.perform(post("/api/v1/reservations")
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        ReservationResponse first = objectMapper.readValue(firstResponseBody, ReservationResponse.class);
        ReservationResponse second = objectMapper.readValue(secondResponseBody, ReservationResponse.class);

        assertThat(second.id()).isEqualTo(first.id());
        assertThat(second.userId()).isEqualTo(first.userId());
        assertThat(second.resourceId()).isEqualTo(first.resourceId());
        assertThat(second.quantity()).isEqualTo(first.quantity());
        assertThat(second.status()).isEqualTo(first.status());
        assertThat(second.expiresAt()).isEqualTo(first.expiresAt());
        assertThat(second.createdAt()).isEqualTo(first.createdAt());

        assertThat(reservationRepository.findAll()).hasSize(1);
        assertThat(idempotencyKeysRepository.findAll()).hasSize(1);

        Inventory inventory = inventoryJpaRepository.findById(resourceId).orElseThrow();
        assertThat(inventory.getReservedQuantity()).isEqualTo(2);
        assertThat(inventory.getConfirmedQuantity()).isZero();
    }

    @Test
    void shouldReturnConflictWhenIdempotencyKeyWasUsedWithDifferentPayload() throws Exception {
        Long resourceId = testDataFactory.createPublishedResourceWithInventory(10, 0 ,0);

        CreateReservationRequest firstRequest = new CreateReservationRequest(
                1001L,
                resourceId,
                1
        );

        CreateReservationRequest secondRequest = new CreateReservationRequest(
                1001L,
                resourceId,
                2
        );

        String key = "test-idempotency-key-different-payload";

        mockMvc.perform(post("/api/v1/reservations")
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(firstRequest)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/reservations")
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(secondRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Idempotency key was already used with a different request payload"));

        assertThat(reservationRepository.findAll()).hasSize(1);
        assertThat(idempotencyKeysRepository.findAll()).hasSize(1);

        IdempotencyEntity idempotencyEntity = idempotencyKeysRepository.findByOperationAndIdempotencyKey(
                IdempotencyOperation.CREATE_RESERVATION,
                key
        ).orElseThrow();

        assertThat(idempotencyEntity.getStatus()).isEqualTo(IdempotencyStatus.COMPLETED);

        Inventory inventory = inventoryJpaRepository.findById(resourceId).orElseThrow();
        assertThat(inventory.getReservedQuantity()).isEqualTo(1);
        assertThat(inventory.getConfirmedQuantity()).isZero();
    }

    @Test
    @SneakyThrows
    void shouldCreateOnlyOneReservationForConcurrentRequestsWithSameIdempotencyKey() {
        Long resourceId = testDataFactory.createPublishedResourceWithInventory(10, 0 ,0);

        CreateReservationRequest request = new CreateReservationRequest(
                1001L,
                resourceId,
                2
        );

        String key = "test-idempotency-key-concurrent";

        try (ExecutorService executorService = Executors.newFixedThreadPool(2)) {
            CountDownLatch readyLatch = new CountDownLatch(2);
            CountDownLatch startLatch = new CountDownLatch(1);

            Callable<ActionResult> task = () -> {
                readyLatch.countDown();
                startLatch.await();
                return new ActionResult(mockMvc.perform(post("/api/v1/reservations")
                                .header("Idempotency-Key", key)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                        .andReturn()
                        .getResponse());
            };

            Future<ActionResult> future1 = executorService.submit(task);
            Future<ActionResult> future2 = executorService.submit(task);

            boolean allReady = readyLatch.await(5, TimeUnit.SECONDS);
            assertThat(allReady).isTrue();

            startLatch.countDown();

            ActionResult result1 = future1.get(10, TimeUnit.SECONDS);
            ActionResult result2 = future2.get(10, TimeUnit.SECONDS);

            assertThat(reservationRepository.findAll()).hasSize(1);
            assertThat(idempotencyKeysRepository.findAll()).hasSize(1);

            Inventory inventory = inventoryJpaRepository.findById(resourceId).orElseThrow();
            assertThat(inventory.getReservedQuantity()).isEqualTo(2);
            assertThat(inventory.getConfirmedQuantity()).isZero();

            List<ActionResult> results = List.of(result1, result2);
            long successOrCreatedCount = results.stream()
                    .filter(ActionResult::success)
                    .filter(r -> r.httpStatus == 201 || r.httpStatus == 409)
                    .count();

            assertThat(successOrCreatedCount).isEqualTo(2);
        }
    }

    private void createIdempotencyKey(
            IdempotencyOperation operation,
            String key,
            String requestHash,
            IdempotencyStatus status,
            String responseJson
    ) {
        OffsetDateTime now = timeProvider.now();

        IdempotencyEntity idempotencyEntity = new IdempotencyEntity(
                operation,
                key,
                requestHash,
                status,
                now,
                now
        );

        if (status == IdempotencyStatus.COMPLETED && responseJson != null) {
            idempotencyEntity.complete(responseJson, now);
        }

        idempotencyKeysRepository.saveAndFlush(idempotencyEntity);
    }

    private String hashRequest(Object request) throws Exception {
        String json = objectMapper.writeValueAsString(request);
        java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
        byte[] hashed = digest.digest(json.getBytes(java.nio.charset.StandardCharsets.UTF_8));

        StringBuilder builder = new StringBuilder();
        for (byte b : hashed) {
            builder.append(String.format("%02x", b));
        }
        return builder.toString();
    }


    private static class ActionResult {
        private final boolean success;
        private final int httpStatus;
        private final String body;
        private final String error;

        ActionResult(MockHttpServletResponse resp) throws Exception {
            this.success = resp.getStatus() != 500;
            this.body = resp.getContentAsString();
            this.httpStatus = resp.getStatus();
            this.error = resp.getErrorMessage();
        }

        boolean success() {
            return this.success;
        }

    }
}
