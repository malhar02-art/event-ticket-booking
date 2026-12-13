package com.incubyte.eventbooking.service;

import com.incubyte.eventbooking.dto.request.EventRequest;
import com.incubyte.eventbooking.dto.response.EventResponse;
import com.incubyte.eventbooking.entity.Event;
import com.incubyte.eventbooking.exception.DuplicateEventCodeException;
import com.incubyte.eventbooking.mapper.EventMapper;
import com.incubyte.eventbooking.repository.EventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class EventService {
    private final EventRepository events;

    public EventResponse create(EventRequest request) {
        String code = request.eventCode().strip();
        if (events.existsByEventCode(code)) {
            throw new DuplicateEventCodeException();
        }
        Event event = new Event(code, request.name().strip(), request.venue().strip(), request.category().strip(),
                request.startsAt(), request.ticketPrice(), request.availableSeats());
        return save(event);
    }

    private EventResponse save(Event event) {
        try {
            return EventMapper.response(events.saveAndFlush(event));
        } catch (DataIntegrityViolationException conflict) {
            // A concurrent request may have claimed the code after the pre-check.
            if (conflict.getMostSpecificCause().getMessage().contains("uq_events_code")) {
                throw new DuplicateEventCodeException();
            }
            throw conflict;
        }
    }
}
