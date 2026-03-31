package dev.dev.booking_service.reservation.application;

import dev.dev.booking_service.reservation.api.dto.ReservationResponse;
import dev.dev.booking_service.reservation.domain.Reservation;
import dev.dev.booking_service.reservation.domain.ReservationRepository;
import dev.dev.booking_service.reservation.infrastructure.mapper.ReservationApiMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReservationQueryService {
        private final ReservationRepository reservationRepository;

        public ReservationResponse getReservationById(Long id) {
            Reservation reservation = reservationRepository.findByIdOrThrow(id);
            return ReservationApiMapper.toReservationResponse(reservation);
        }
}
