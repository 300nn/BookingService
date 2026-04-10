package dev.dev.booking_service.reservation.api;

import dev.dev.booking_service.common.idempotency.application.IdempotencyService;
import dev.dev.booking_service.common.idempotency.domain.IdempotencyOperation;
import dev.dev.booking_service.reservation.api.dto.CreateReservationRequest;
import dev.dev.booking_service.reservation.api.dto.ReservationResponse;
import dev.dev.booking_service.reservation.application.ReservationCommandService;
import dev.dev.booking_service.reservation.application.ReservationQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reservations")
@RequiredArgsConstructor
public class ReservationController {
    private final IdempotencyService idempotencyService;
    private final ReservationQueryService reservationQueryService;
    private final ReservationCommandService reservationCommandService;

    @GetMapping("/{id}")
    public ResponseEntity<ReservationResponse> getReservation(@PathVariable Long id) {
        return ResponseEntity.ok(reservationQueryService.getReservationById(id));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ReservationResponse> cancelReservation(
            @RequestHeader(value = "Idempotency-Key") String idempotencyKey,
            @PathVariable Long id) {
        return ResponseEntity.ok(idempotencyService.execute(
                        IdempotencyOperation.CANCEL_RESERVATION,
                        idempotencyKey,
                        id,
                        ReservationResponse.class,
                        () -> reservationCommandService.cancelReservation(id)
                )
        );
    }

    @PostMapping("/{id}/confirm")
    public ResponseEntity<ReservationResponse> confirmReservation(
            @RequestHeader(value = "Idempotency-Key") String idempotencyKey,
            @PathVariable Long id) {

        return ResponseEntity.ok(idempotencyService.execute(
                        IdempotencyOperation.CONFIRM_RESERVATION,
                        idempotencyKey,
                        id,
                        ReservationResponse.class,
                        () -> reservationCommandService.confirmReservation(id)
                )
        );
    }

    @PostMapping
    public ResponseEntity<ReservationResponse> createReservation(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateReservationRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
                idempotencyService.execute(
                        IdempotencyOperation.CREATE_RESERVATION,
                        idempotencyKey,
                        request,
                        ReservationResponse.class,
                        () -> reservationCommandService.createReservation(request)
                )
        );
    }
}
