package com.pedepro.menu.dto;

import java.time.Instant;
import java.util.UUID;

public record OwnerCategoryDto(UUID id, String name, Instant createdAt) {}
