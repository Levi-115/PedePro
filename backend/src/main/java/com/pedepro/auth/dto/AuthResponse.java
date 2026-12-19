package com.pedepro.auth.dto;

import java.time.Instant;

public record AuthResponse(
        String accessToken,
        String tokenType,
        Instant expiresAt,
        OwnerProfileDto owner,
        OwnerRestaurantDto restaurant) {}
