package dev.dev.booking_service.common.utils;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.OffsetDateTime;

@Component
@RequiredArgsConstructor
public class TimeProvider {
    private final Clock clock;

    public OffsetDateTime now() {
        return OffsetDateTime.now(clock);
    }
}
