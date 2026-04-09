package dev.dev.booking_service.reservation.application;

import dev.dev.booking_service.common.utils.TimeProvider;
import dev.dev.booking_service.inventory.application.InventoryCommandService;
import dev.dev.booking_service.reservation.api.dto.CreateReservationRequest;
import dev.dev.booking_service.reservation.api.dto.ReservationResponse;
import dev.dev.booking_service.reservation.domain.Reservation;
import dev.dev.booking_service.reservation.domain.ReservationRepository;
import dev.dev.booking_service.reservation.domain.ReservationStatus;
import dev.dev.booking_service.reservation.infrastructure.mapper.ReservationApiMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
@Transactional
public class ReservationCommandService {
    private final TimeProvider timeProvider;
    private final ReservationRepository reservationRepository;
    private final InventoryCommandService inventoryCommandService;

    public ReservationResponse createReservation(CreateReservationRequest request) {
        OffsetDateTime now = timeProvider.now();
        OffsetDateTime expiresAt = now.plusMinutes(15);

        inventoryCommandService.reserve(request.resourceId(), request.quantity());

        Reservation reservation = new Reservation(
                request.userId(),
                request.resourceId(),
                request.quantity(),
                ReservationStatus.HELD,
                expiresAt,
                now,
                now
        );

        Reservation saved = reservationRepository.saveAndFlush(reservation);

        return ReservationApiMapper.toReservationResponse(saved);
    }

    public ReservationResponse cancelReservation(Long reservationId) {
        OffsetDateTime now = timeProvider.now();

        Reservation reservation = reservationRepository.findByIdOrThrow(reservationId);
        reservation.cancel(now);

        Reservation saved = reservationRepository.saveAndFlush(reservation);

        inventoryCommandService.release(reservation.getResourceId(), reservation.getQuantity());

        return ReservationApiMapper.toReservationResponse(saved);
    }

    public ReservationResponse confirmReservation(Long reservationId) {
        OffsetDateTime now = timeProvider.now();

        Reservation reservation = reservationRepository.findByIdOrThrow(reservationId);
        reservation.confirm(now);

        Reservation saved = reservationRepository.saveAndFlush(reservation);

        inventoryCommandService.confirm(reservation.getResourceId(), reservation.getQuantity());

        return ReservationApiMapper.toReservationResponse(saved);
    }

    public ReservationResponse expireReservation(Long reservationId) {
        OffsetDateTime now = timeProvider.now();

        Reservation reservation = reservationRepository.findByIdOrThrow(reservationId);

        reservation.expire(now);
        Reservation saved = reservationRepository.saveAndFlush(reservation);

        inventoryCommandService.release(reservation.getResourceId(), reservation.getQuantity());



        return ReservationApiMapper.toReservationResponse(saved);
    }
}
