package com.incubyte.eventbooking.controller;

import com.incubyte.eventbooking.dto.request.EventSearch;
import java.util.List;
import com.incubyte.eventbooking.dto.request.EventRequest;
import com.incubyte.eventbooking.dto.response.EventResponse;
import com.incubyte.eventbooking.service.EventService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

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
}
