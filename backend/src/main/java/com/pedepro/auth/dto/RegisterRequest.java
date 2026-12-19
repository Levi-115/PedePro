package com.pedepro.auth.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record RegisterRequest(
        @NotBlank @Size(max = 120) String ownerName,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Size(max = 120) String restaurantName,

        @NotBlank @Size(min = 3, max = 80) @Pattern(
                regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$",
                message = "must contain only lowercase letters, numbers, and single hyphens")
        String restaurantSlug,

        @NotBlank @Pattern(regexp = "^[0-9]{10,15}$", message = "must contain 10 to 15 digits") String whatsapp,

        @DecimalMin(value = "0.00") @Digits(integer = 8, fraction = 2) BigDecimal deliveryFee) {}
