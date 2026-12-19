package com.pedepro.common.security;

import java.util.UUID;

public record AuthenticatedOwner(UUID userId, UUID restaurantId, String email, String role) {}
