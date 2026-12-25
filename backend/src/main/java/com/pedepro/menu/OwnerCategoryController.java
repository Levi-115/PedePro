package com.pedepro.menu;

import com.pedepro.common.config.OpenApiConfig;
import com.pedepro.common.security.AuthenticatedOwner;
import com.pedepro.menu.dto.CreateCategoryRequest;
import com.pedepro.menu.dto.OwnerCategoryDto;
import com.pedepro.menu.dto.UpdateCategoryRequest;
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
@RequestMapping("/api/v1/owner/categories")
@Tag(name = "Owner Categories", description = "Manage menu categories for the authenticated owner's restaurant")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class OwnerCategoryController {

    private final OwnerCategoryService ownerCategoryService;

    public OwnerCategoryController(OwnerCategoryService ownerCategoryService) {
        this.ownerCategoryService = ownerCategoryService;
    }

    @GetMapping
    @Operation(summary = "List all menu categories for the authenticated restaurant")
    public List<OwnerCategoryDto> list(@AuthenticationPrincipal AuthenticatedOwner principal) {
        return ownerCategoryService.list(principal.restaurantId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new menu category")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Category created"),
        @ApiResponse(responseCode = "400", description = "Invalid category payload"),
        @ApiResponse(responseCode = "409", description = "Category name already exists in this restaurant")
    })
    public OwnerCategoryDto create(
            @AuthenticationPrincipal AuthenticatedOwner principal, @Valid @RequestBody CreateCategoryRequest request) {
        return ownerCategoryService.create(principal.restaurantId(), request);
    }

    @PatchMapping("/{categoryId}")
    @Operation(summary = "Rename an existing menu category")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Category updated"),
        @ApiResponse(responseCode = "404", description = "Category not found"),
        @ApiResponse(responseCode = "409", description = "Category name already exists in this restaurant")
    })
    public OwnerCategoryDto update(
            @AuthenticationPrincipal AuthenticatedOwner principal,
            @PathVariable UUID categoryId,
            @Valid @RequestBody UpdateCategoryRequest request) {
        return ownerCategoryService.update(principal.restaurantId(), categoryId, request);
    }

    @DeleteMapping("/{categoryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete an empty menu category")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Category deleted"),
        @ApiResponse(responseCode = "404", description = "Category not found"),
        @ApiResponse(responseCode = "422", description = "Category still has active or archived menu items")
    })
    public void delete(@AuthenticationPrincipal AuthenticatedOwner principal, @PathVariable UUID categoryId) {
        ownerCategoryService.delete(principal.restaurantId(), categoryId);
    }
}
