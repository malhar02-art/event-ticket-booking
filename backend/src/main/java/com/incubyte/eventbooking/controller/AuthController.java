package com.incubyte.eventbooking.controller;

import com.incubyte.eventbooking.config.ApiErrors;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import static org.springframework.http.HttpStatus.*;

import com.incubyte.eventbooking.dto.request.LoginRequest;
import com.incubyte.eventbooking.dto.request.RegisterRequest;
import com.incubyte.eventbooking.dto.response.AuthResponse;
import com.incubyte.eventbooking.service.AuthService;
import jakarta.validation.Valid;
import com.incubyte.eventbooking.dto.response.LoginResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Auth")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;

    @Operation(summary = "Register a user")
    @ApiErrors({BAD_REQUEST, CONFLICT})
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return auth.register(request);
    }

    @Operation(summary = "Log in and receive a one-hour JWT")
    @ApiErrors({BAD_REQUEST, UNAUTHORIZED})
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return auth.login(request);
    }

    @Operation(summary = "Get the current account and role")
    @SecurityRequirement(name = "bearerAuth")
    @ApiErrors({UNAUTHORIZED})
    @GetMapping("/me")
    public AuthResponse profile(java.security.Principal principal) {
        return auth.profile(principal.getName());
    }
}
