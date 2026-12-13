package com.incubyte.eventbooking.controller;

import com.incubyte.eventbooking.dto.request.AddSeatsRequest;
import com.incubyte.eventbooking.dto.request.EventRequest;
import com.incubyte.eventbooking.dto.request.EventSearch;
import com.incubyte.eventbooking.dto.response.EventResponse;
import com.incubyte.eventbooking.service.EventService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {
    private final EventService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse create(@Valid @RequestBody EventRequest request) {
        return service.create(request);
    }

    @GetMapping({"", "/search"})
    public List<EventResponse> upcoming(@ModelAttribute EventSearch filters) {
        return service.upcoming(filters);
    }

    @PutMapping("/{id}")
    public EventResponse update(@PathVariable Long id, @Valid @RequestBody EventRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/add-seats")
    public EventResponse addSeats(@PathVariable Long id, @Valid @RequestBody AddSeatsRequest request) {
        return service.addSeats(id, request.seats());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
