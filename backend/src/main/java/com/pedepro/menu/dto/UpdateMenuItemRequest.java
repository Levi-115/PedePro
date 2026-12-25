package com.pedepro.menu.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public record UpdateMenuItemRequest(
        UUID categoryId,

        @Size(max = 120) @Pattern(regexp = ".*\\S.*", message = "must not be blank") String name,

        @Size(max = 500) String description,

        @DecimalMin(value = "0.00") @Digits(integer = 8, fraction = 2) BigDecimal price,

        @Size(max = 500) @Pattern(regexp = "^$|^https?://\\S+$", message = "must be a valid http or https URL") String imageUrl,

        Boolean available) {}
