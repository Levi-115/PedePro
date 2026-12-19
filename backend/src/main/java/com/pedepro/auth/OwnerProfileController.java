package com.pedepro.auth;

import com.pedepro.auth.dto.OwnerMeResponse;
import com.pedepro.common.config.OpenApiConfig;
import com.pedepro.common.security.AuthenticatedOwner;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/owner")
@Tag(name = "Owner Profile", description = "Authenticated owner session and restaurant info")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class OwnerProfileController {

    private final AuthService authService;

    public OwnerProfileController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/me")
    @Operation(summary = "Get the authenticated owner profile and restaurant details")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Authenticated owner profile returned"),
        @ApiResponse(responseCode = "401", description = "Missing or invalid Bearer token")
    })
    public OwnerMeResponse me(@AuthenticationPrincipal AuthenticatedOwner principal) {
        return authService.getCurrentOwner(principal);
    }
}
