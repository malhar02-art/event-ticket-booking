package com.incubyte.eventbooking.controller;

import com.incubyte.eventbooking.dto.request.BookingRequest;
import com.incubyte.eventbooking.dto.response.BookingResponse;
import com.incubyte.eventbooking.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BookingController {
    private final BookingService service;

    @PostMapping("/events/{id}/book")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse book(@PathVariable Long id, @Valid @RequestBody BookingRequest request,
                                Principal principal) {
        return service.book(principal.getName(), id, request.tickets());
    }

    @GetMapping("/bookings/me")
    public List<BookingResponse> history(Principal principal) {
        return service.history(principal.getName());
    }

    @PostMapping("/bookings/{id}/cancel")
    public BookingResponse cancel(@PathVariable Long id, Principal principal) {
        return service.cancel(principal.getName(), id);
    }
}
