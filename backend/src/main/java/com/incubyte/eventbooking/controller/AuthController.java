package com.incubyte.eventbooking.controller;

import com.incubyte.eventbooking.dto.request.LoginRequest;
import com.incubyte.eventbooking.dto.request.RegisterRequest;
import java.util.Map;
import com.incubyte.eventbooking.dto.response.AuthResponse;
import com.incubyte.eventbooking.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return auth.register(request);
    }

    @PostMapping("/login")
    public Map<String, String> login(@Valid @RequestBody LoginRequest request) {
        return auth.login(request);
    }

    @GetMapping("/me")
    public AuthResponse profile(java.security.Principal principal) {
        return auth.profile(principal.getName());
    }
}
