package com.pedepro.menu.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PublicMenuItemDto(
        UUID id, String name, String description, BigDecimal price, String imageUrl, boolean available) {}
