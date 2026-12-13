package com.incubyte.eventbooking.controller;

import com.incubyte.eventbooking.config.ApiErrors;
import com.incubyte.eventbooking.dto.request.AddSeatsRequest;
import com.incubyte.eventbooking.dto.request.EventRequest;
import com.incubyte.eventbooking.dto.request.EventSearch;
import com.incubyte.eventbooking.dto.response.EventResponse;
import com.incubyte.eventbooking.service.EventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.http.HttpStatus.*;

@Tag(name = "Event")
@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {
    private final EventService service;

    @Operation(summary = "Create an event (admin)")
    @SecurityRequirement(name = "bearerAuth")
    @ApiErrors({BAD_REQUEST, UNAUTHORIZED, FORBIDDEN, CONFLICT})
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse create(@Valid @RequestBody EventRequest request) {
        return service.create(request);
    }

    @Operation(summary = "List upcoming events with optional filters",
            description = "Name and venue are substring matches. UTC dates and price bounds are inclusive.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiErrors({BAD_REQUEST, UNAUTHORIZED})
    @GetMapping({"", "/search"})
    public List<EventResponse> upcoming(@ParameterObject @ModelAttribute EventSearch filters) {
        return service.upcoming(filters);
    }

    @Operation(summary = "Replace all event details including available seats (admin)")
    @SecurityRequirement(name = "bearerAuth")
    @ApiErrors({BAD_REQUEST, UNAUTHORIZED, FORBIDDEN, NOT_FOUND, CONFLICT})
    @PutMapping("/{id}")
    public EventResponse update(@PathVariable Long id, @Valid @RequestBody EventRequest request) {
        return service.update(id, request);
    }

    @Operation(summary = "Add a positive number of seats (admin)")
    @SecurityRequirement(name = "bearerAuth")
    @ApiErrors({BAD_REQUEST, UNAUTHORIZED, FORBIDDEN, NOT_FOUND})
    @PostMapping("/{id}/add-seats")
    public EventResponse addSeats(@PathVariable Long id, @Valid @RequestBody AddSeatsRequest request) {
        return service.addSeats(id, request.seats());
    }

    @Operation(summary = "Delete an event without booking history (admin)")
    @SecurityRequirement(name = "bearerAuth")
    @ApiErrors({UNAUTHORIZED, FORBIDDEN, NOT_FOUND, CONFLICT})
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
