package dev.dev.booking_service.reservation.application;

import dev.dev.booking_service.common.utils.TimeProvider;
import dev.dev.booking_service.reservation.domain.ReservationExpireBatchResult;
import dev.dev.booking_service.reservation.domain.ReservationRepository;
import dev.dev.booking_service.reservation.exceptions.InvalidReservationStateException;
import dev.dev.booking_service.reservation.exceptions.ReservationNotYetExpiredException;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;

@Log4j2
@Service
@RequiredArgsConstructor
public class ReservationExpireService {
    private final ReservationCommandService reservationCommandService;
    private final ReservationRepository reservationRepository;
    private final TimeProvider timeProvider;

    public ReservationExpireBatchResult expireReservations(int limit) {
        OffsetDateTime now = timeProvider.now();

        List<Long> expiredReservationIds = reservationRepository.findExpiredHeldReservationsIds(now, limit);

        int proceed = 0;
        int expired = 0;
        int conflicts = 0;
        int failed = 0;

        for (Long expiredReservationId : expiredReservationIds) {
            proceed++;
            try {
                reservationCommandService.expireReservation(expiredReservationId);
                expired++;
            } catch (ObjectOptimisticLockingFailureException |
                     InvalidReservationStateException |
                     ReservationNotYetExpiredException ex) {
                conflicts++;
                log.info("Skipping reservation {} during expiration: {}", expiredReservationId, ex.getMessage());
            } catch (Exception ex) {
                failed++;
                log.error("Failed to expire reservation {}", expiredReservationId, ex);
            }
        }

        return new ReservationExpireBatchResult(proceed, expired, conflicts, failed);
    }
}
