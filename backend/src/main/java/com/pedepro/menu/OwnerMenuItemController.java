package com.pedepro.menu;

import com.pedepro.common.config.OpenApiConfig;
import com.pedepro.common.security.AuthenticatedOwner;
import com.pedepro.menu.dto.CreateMenuItemRequest;
import com.pedepro.menu.dto.OwnerMenuItemDto;
import com.pedepro.menu.dto.UpdateMenuItemRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/owner/menu-items")
@Tag(name = "Owner Menu Items", description = "Manage menu items for the authenticated owner's restaurant")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class OwnerMenuItemController {

    private final OwnerMenuItemService ownerMenuItemService;

    public OwnerMenuItemController(OwnerMenuItemService ownerMenuItemService) {
        this.ownerMenuItemService = ownerMenuItemService;
    }

    @GetMapping
    @Operation(summary = "List all active (non-deleted) menu items for the authenticated restaurant")
    public List<OwnerMenuItemDto> list(@AuthenticationPrincipal AuthenticatedOwner principal) {
        return ownerMenuItemService.list(principal.restaurantId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new menu item (enforces Free-plan 30 active items limit)")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Menu item created"),
        @ApiResponse(responseCode = "400", description = "Invalid menu item payload"),
        @ApiResponse(responseCode = "404", description = "Category not found for this restaurant"),
        @ApiResponse(responseCode = "422", description = "Free plan active item limit (30) reached")
    })
    public OwnerMenuItemDto create(
            @AuthenticationPrincipal AuthenticatedOwner principal, @Valid @RequestBody CreateMenuItemRequest request) {
        return ownerMenuItemService.create(principal.restaurantId(), request);
    }

    @PatchMapping("/{itemId}")
    @Operation(summary = "Partially update an active menu item")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Menu item updated"),
        @ApiResponse(responseCode = "400", description = "Invalid update payload"),
        @ApiResponse(responseCode = "404", description = "Menu item or target category not found")
    })
    public OwnerMenuItemDto update(
            @AuthenticationPrincipal AuthenticatedOwner principal,
            @PathVariable UUID itemId,
            @Valid @RequestBody UpdateMenuItemRequest request) {
        return ownerMenuItemService.update(principal.restaurantId(), itemId, request);
    }

    @DeleteMapping("/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Soft-delete a menu item (frees a Free-plan slot while preserving order history)")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Menu item soft-deleted"),
        @ApiResponse(responseCode = "404", description = "Menu item not found")
    })
    public void delete(@AuthenticationPrincipal AuthenticatedOwner principal, @PathVariable UUID itemId) {
        ownerMenuItemService.softDelete(principal.restaurantId(), itemId);
    }
}
