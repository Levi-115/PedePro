package com.pedepro.menu.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record RestaurantSummary(
        UUID id, String name, String slug, String whatsapp, BigDecimal deliveryFee, boolean open) {}
