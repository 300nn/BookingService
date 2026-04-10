package dev.dev.booking_service.reservation;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.dev.booking_service.catalog.infrastructure.persistence.JpaResourceRepository;
import dev.dev.booking_service.common.idempotency.infrastructure.persistence.JpaIdempotencyKeysRepository;
import dev.dev.booking_service.inventory.domain.Inventory;
import dev.dev.booking_service.inventory.infrastructure.persistence.JpaInventoryRepository;
import dev.dev.booking_service.reservation.api.dto.CreateReservationRequest;
import dev.dev.booking_service.reservation.domain.Reservation;
import dev.dev.booking_service.reservation.domain.ReservationRepository;
import dev.dev.booking_service.reservation.domain.ReservationStatus;
import dev.dev.booking_service.support.BaseIntegrationTest;
import dev.dev.booking_service.support.TestDataFactory;
import lombok.extern.log4j.Log4j2;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@SpringBootTest
@AutoConfigureMockMvc
@Log4j2
class ReservationControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JpaResourceRepository resourceJpaRepository;

    @Autowired
    private JpaInventoryRepository inventoryJpaRepository;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private JpaIdempotencyKeysRepository idempotencyKeysRepository;

    @Autowired
    private TestDataFactory testDataFactory;

    @BeforeEach
    void cleanUpBefore() {
        log.info("Cleaning database before ReservationController test");
        idempotencyKeysRepository.deleteAll();
        reservationRepository.deleteAll();
        inventoryJpaRepository.deleteAll();
        resourceJpaRepository.deleteAll();
    }

    @AfterEach
    void cleanUpAfter() {
        log.info("Cleaning database after ReservationController test");
        idempotencyKeysRepository.deleteAll();
        reservationRepository.deleteAll();
        inventoryJpaRepository.deleteAll();
        resourceJpaRepository.deleteAll();
    }

    @Test
    void createReservation_shouldReturn201AndCreateHeldReservation() throws Exception {
        Long resourceId = testDataFactory.createPublishedResourceWithInventory(10, 0, 0);

        CreateReservationRequest request = new CreateReservationRequest(1001L, resourceId, 2);

        mockMvc.perform(post("/api/v1/reservations")
                        .header("Idempotency-Key", "test-idempotency-key-in-progress")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(1001))
                .andExpect(jsonPath("$.resourceId").value(resourceId))
                .andExpect(jsonPath("$.quantity").value(2))
                .andExpect(jsonPath("$.status").value("HELD"));

        Inventory inventory = inventoryJpaRepository.findById(resourceId).orElseThrow();
        assertThat(inventory.getReservedQuantity()).isEqualTo(2);
        assertThat(inventory.getConfirmedQuantity()).isZero();
    }

    @Test
    void createReservation_shouldReturn400_whenRequestIsInvalid() throws Exception {
        String invalidJson = """
                {
                  "userId": null,
                  "resourceId": null,
                  "quantity": 0
                }
                """;

        mockMvc.perform(post("/api/v1/reservations")
                        .header("Idempotency-Key", "test-idempotency-key-in-progress")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void createReservation_shouldReturn409_whenInventoryIsInsufficient() throws Exception {
        Long resourceId = testDataFactory.createPublishedResourceWithInventory(10, 9, 1);

        CreateReservationRequest request = new CreateReservationRequest(1001L, resourceId, 1);

        mockMvc.perform(post("/api/v1/reservations")
                        .header("Idempotency-Key", "test-idempotency-key-in-progress")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void getReservation_shouldReturn200() throws Exception {
        Long reservationId = testDataFactory.createHeldReservation(1, false);

        mockMvc.perform(get("/api/v1/reservations/{id}", reservationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(reservationId))
                .andExpect(jsonPath("$.status").value("HELD"));
    }

    @Test
    void getReservation_shouldReturn404_whenMissing() throws Exception {
        mockMvc.perform(get("/api/v1/reservations/{id}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void confirmReservation_shouldReturn200AndConfirmReservation() throws Exception {
        Long reservationId = testDataFactory.createHeldReservation(1, false);

        mockMvc.perform(post("/api/v1/reservations/{id}/confirm", reservationId)
                        .header("Idempotency-Key", "confirm-" + reservationId + "-success"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(reservationId))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        Reservation reservation = reservationRepository.findByIdOrThrow(reservationId);
        Inventory inventory = inventoryJpaRepository.findById(reservation.getResourceId()).orElseThrow();

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(inventory.getReservedQuantity()).isZero();
        assertThat(inventory.getConfirmedQuantity()).isEqualTo(1);
    }

    @Test
    void confirmReservation_shouldReturn409_whenReservationIsExpired() throws Exception {
        Long reservationId = testDataFactory.createHeldReservation(1, true);

        mockMvc.perform(post("/api/v1/reservations/{id}/confirm", reservationId)
                        .header("Idempotency-Key", "confirm-" + reservationId + "-expired"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").exists());

        Reservation reservation = reservationRepository.findByIdOrThrow(reservationId);
        Inventory inventory = inventoryJpaRepository.findById(reservation.getResourceId()).orElseThrow();

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.HELD);
        assertThat(inventory.getReservedQuantity()).isEqualTo(1);
        assertThat(inventory.getConfirmedQuantity()).isZero();
    }

    @Test
    void cancelReservation_shouldReturn200AndCancelReservation() throws Exception {
        Long reservationId = testDataFactory.createHeldReservation(1, false);

        mockMvc.perform(post("/api/v1/reservations/{id}/cancel", reservationId)
                        .header("Idempotency-Key", "cancel-" + reservationId + "-success"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(reservationId))
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        Reservation reservation = reservationRepository.findByIdOrThrow(reservationId);
        Inventory inventory = inventoryJpaRepository.findById(reservation.getResourceId()).orElseThrow();

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CANCELLED);
        assertThat(inventory.getReservedQuantity()).isZero();
        assertThat(inventory.getConfirmedQuantity()).isZero();
    }
}
