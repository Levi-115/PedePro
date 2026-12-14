package com.pedepro.menu;

import com.pedepro.menu.dto.PublicMenuResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/restaurants")
@Tag(name = "Public Menu", description = "Public restaurant menu endpoints (no authentication required)")
public class PublicMenuController {

    private final PublicMenuService publicMenuService;

    public PublicMenuController(PublicMenuService publicMenuService) {
        this.publicMenuService = publicMenuService;
    }

    @GetMapping("/{slug}/menu")
    @Operation(summary = "Get a restaurant's public digital menu by slug")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Public menu returned successfully"),
        @ApiResponse(responseCode = "404", description = "Restaurant not found")
    })
    public PublicMenuResponse getPublicMenu(@PathVariable String slug) {
        return publicMenuService.getPublicMenu(slug);
    }
}
