package com.pedepro.common.security;

import java.time.Instant;

public record IssuedToken(String token, Instant expiresAt) {}
