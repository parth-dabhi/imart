package com.imart.locationservice.exception;

import java.time.OffsetDateTime;

public record ErrorDetails(
        OffsetDateTime timestamp,
        String message,
        String details
) {}
