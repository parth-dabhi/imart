package com.imart.cartservice.exception;

import java.time.OffsetDateTime;

public record ErrorDetails(
        OffsetDateTime timestamp,
        String message,
        String details
) {}
