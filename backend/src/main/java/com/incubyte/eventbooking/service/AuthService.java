package com.incubyte.eventbooking.service;

import com.incubyte.eventbooking.dto.request.LoginRequest;
import com.incubyte.eventbooking.dto.request.RegisterRequest;
import com.incubyte.eventbooking.dto.response.AuthResponse;
import com.incubyte.eventbooking.dto.response.LoginResponse;
import com.incubyte.eventbooking.entity.User;
import com.incubyte.eventbooking.repository.UserRepository;
import com.incubyte.eventbooking.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwords;

    private final DaoAuthenticationProvider provider;
    private final JwtService jwt;

    public LoginResponse login(LoginRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        try {
            var credentials = UsernamePasswordAuthenticationToken.unauthenticated(request.email(), request.password());
            var authenticated = provider.authenticate(credentials);
            if (request.portal() != null && authenticated.getAuthorities().stream()
                    .noneMatch(role -> role.getAuthority().equals("ROLE_" + request.portal().name()))) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "This account does not match the selected sign-in. Switch to the other role.");
            }
            return new LoginResponse(jwt.issue(authenticated.getName()));
        } catch (AuthenticationException invalid) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }
    }

    public AuthResponse profile(String email) {
        User user = users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return new AuthResponse(user.getEmail(), user.getRole());
    }

    public AuthResponse register(RegisterRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password exceeds 72 bytes");
        }
        String email = request.email().toLowerCase(Locale.ROOT);
        User user = new User(request.name().strip(), email, passwords.encode(request.password()));
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered", duplicate);
        }
        return new AuthResponse(user.getEmail(), user.getRole());
    }
}
