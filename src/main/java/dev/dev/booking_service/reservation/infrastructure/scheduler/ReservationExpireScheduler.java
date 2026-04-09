package dev.dev.booking_service.reservation.infrastructure.scheduler;

import dev.dev.booking_service.reservation.application.ReservationExpireService;
import dev.dev.booking_service.reservation.domain.ReservationExpireBatchResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Log4j2
public class ReservationExpireScheduler {
    @Value("${booking.reservation.expire.batch-size:100}")
    private int batchSize;

    private final ReservationExpireService reservationExpireService;

    @Scheduled(fixedDelayString = "${booking.reservation.expire.fixed-delay-ms:5000}")
    public void expireReservations() {
        ReservationExpireBatchResult result = reservationExpireService.expireReservations(batchSize);

        if (result.proceed() > 0) {
            log.info("Reservation expiration batch finished: processed={}, expired={}, conflicts={}, failed={}",
                    result.proceed(),
                    result.expired(),
                    result.conflicts(),
                    result.failed());
        }
    }
}
