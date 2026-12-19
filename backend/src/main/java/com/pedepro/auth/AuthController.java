package com.pedepro.auth;

import com.pedepro.auth.dto.AuthResponse;
import com.pedepro.auth.dto.LoginRequest;
import com.pedepro.auth.dto.RegisterRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Owner registration and JWT login")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new restaurant and its owner account")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Restaurant and owner created with JWT token"),
        @ApiResponse(responseCode = "400", description = "Invalid registration payload"),
        @ApiResponse(responseCode = "409", description = "Email or restaurant slug already exists")
    })
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate an owner and issue a JWT token")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Authentication succeeded with JWT token"),
        @ApiResponse(responseCode = "400", description = "Invalid login payload"),
        @ApiResponse(responseCode = "401", description = "Invalid email or password")
    })
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
