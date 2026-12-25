package com.pedepro.menu.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public record CreateMenuItemRequest(
        @NotNull UUID categoryId,
        @NotBlank @Size(max = 120) String name,
        @Size(max = 500) String description,

        @NotNull @DecimalMin(value = "0.00") @Digits(integer = 8, fraction = 2) BigDecimal price,

        @Size(max = 500) @Pattern(regexp = "^$|^https?://\\S+$", message = "must be a valid http or https URL") String imageUrl,

        Boolean available) {}
