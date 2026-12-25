package com.pedepro.menu.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OwnerMenuItemDto(
        UUID id,
        UUID categoryId,
        String categoryName,
        String name,
        String description,
        BigDecimal price,
        String imageUrl,
        boolean available,
        Instant createdAt,
        Instant updatedAt) {}
