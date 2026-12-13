package com.incubyte.eventbooking.controller;

import com.incubyte.eventbooking.config.ApiErrors;
import com.incubyte.eventbooking.dto.request.BookingRequest;
import com.incubyte.eventbooking.dto.response.BookingResponse;
import com.incubyte.eventbooking.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

import static org.springframework.http.HttpStatus.*;

@Tag(name = "Booking")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BookingController {
    private final BookingService service;

    @Operation(summary = "Book tickets at the current price")
    @SecurityRequirement(name = "bearerAuth")
    @ApiErrors({BAD_REQUEST, UNAUTHORIZED, FORBIDDEN, NOT_FOUND})
    @PostMapping("/events/{id}/book")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse book(@PathVariable Long id, @Valid @RequestBody BookingRequest request,
                                Principal principal) {
        return service.book(principal.getName(), id, request.tickets());
    }

    @Operation(summary = "List my bookings, newest first")
    @SecurityRequirement(name = "bearerAuth")
    @ApiErrors({UNAUTHORIZED, FORBIDDEN})
    @GetMapping("/bookings/me")
    public List<BookingResponse> history(Principal principal) {
        return service.history(principal.getName());
    }

    @Operation(summary = "Cancel my booking before the event starts")
    @SecurityRequirement(name = "bearerAuth")
    @ApiErrors({BAD_REQUEST, UNAUTHORIZED, FORBIDDEN, NOT_FOUND})
    @PostMapping("/bookings/{id}/cancel")
    public BookingResponse cancel(@PathVariable Long id, Principal principal) {
        return service.cancel(principal.getName(), id);
    }
}
