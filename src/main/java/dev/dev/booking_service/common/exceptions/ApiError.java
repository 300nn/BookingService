package dev.dev.booking_service.common.exceptions;

import java.time.OffsetDateTime;

public record ApiError(
        OffsetDateTime timestamp,
        int status,
        String error,
        String message,
        String apiPath
) {
}
