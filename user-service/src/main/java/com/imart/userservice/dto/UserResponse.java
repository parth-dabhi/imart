package com.imart.userservice.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record UserResponse (
    UUID id,
    String name,
    String email,
    String phone,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) { }
