package com.pedepro.restaurant.dto;

import com.pedepro.restaurant.PlanType;
import java.math.BigDecimal;
import java.util.UUID;

public record RestaurantSettingsResponse(
        UUID id,
        String name,
        String slug,
        PlanType plan,
        String whatsapp,
        BigDecimal deliveryFee,
        boolean open,
        long activeMenuItemCount,
        Integer maxActiveMenuItems) {}
