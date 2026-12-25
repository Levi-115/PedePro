package com.pedepro.restaurant;

import com.pedepro.common.config.OpenApiConfig;
import com.pedepro.common.security.AuthenticatedOwner;
import com.pedepro.restaurant.dto.RestaurantSettingsResponse;
import com.pedepro.restaurant.dto.UpdateRestaurantRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/owner/restaurant")
@Tag(name = "Owner Restaurant", description = "Manage authenticated owner's restaurant settings and open/close status")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class OwnerRestaurantController {

    private final OwnerRestaurantService ownerRestaurantService;

    public OwnerRestaurantController(OwnerRestaurantService ownerRestaurantService) {
        this.ownerRestaurantService = ownerRestaurantService;
    }

    @GetMapping
    @Operation(summary = "Get current restaurant settings and active menu item quota")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Restaurant settings returned"),
        @ApiResponse(responseCode = "401", description = "Missing or invalid Bearer token")
    })
    public RestaurantSettingsResponse getSettings(@AuthenticationPrincipal AuthenticatedOwner principal) {
        return ownerRestaurantService.getSettings(principal.restaurantId());
    }

    @PatchMapping
    @Operation(summary = "Partially update restaurant name, WhatsApp, delivery fee, or open/closed status")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Restaurant settings updated"),
        @ApiResponse(responseCode = "400", description = "Invalid settings payload"),
        @ApiResponse(responseCode = "401", description = "Missing or invalid Bearer token")
    })
    public RestaurantSettingsResponse updateSettings(
            @AuthenticationPrincipal AuthenticatedOwner principal,
            @Valid @RequestBody UpdateRestaurantRequest request) {
        return ownerRestaurantService.updateSettings(principal.restaurantId(), request);
    }
}
