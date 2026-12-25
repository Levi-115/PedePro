package com.pedepro.restaurant.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record UpdateRestaurantRequest(
        @Size(max = 120) @Pattern(regexp = ".*\\S.*", message = "must not be blank") String name,

        @Pattern(regexp = "^[0-9]{10,15}$", message = "must contain 10 to 15 digits") String whatsapp,

        @DecimalMin(value = "0.00") @Digits(integer = 8, fraction = 2) BigDecimal deliveryFee,

        Boolean open) {}
