package com.pedepro.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "pedepro.jwt")
public record JwtProperties(String secret, long expirationHours) {}
