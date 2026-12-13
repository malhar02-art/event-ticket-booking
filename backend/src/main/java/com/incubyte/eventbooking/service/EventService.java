package com.incubyte.eventbooking.service;

import com.incubyte.eventbooking.repository.BookingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.incubyte.eventbooking.dto.request.EventSearch;
import com.incubyte.eventbooking.specification.EventSpecification;
import org.springframework.data.domain.Sort;
import java.util.List;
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
    private final BookingRepository bookings;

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

    @Transactional(readOnly = true)
    public List<EventResponse> upcoming(EventSearch filters) {
        return events.findAll(EventSpecification.upcoming(filters), Sort.by("startsAt", "id"))
                .stream().map(EventMapper::response).toList();
    }

    public EventResponse update(Long id, EventRequest request) {
        Event event = lock(id);
        String code = request.eventCode().strip();
        if (events.existsByEventCodeAndIdNot(code, id)) {
            throw new DuplicateEventCodeException();
        }
        event.update(code, request.name().strip(), request.venue().strip(), request.category().strip(),
                request.startsAt(), request.ticketPrice(), request.availableSeats());
        return save(event);
    }

    public EventResponse addSeats(Long id, int seats) {
        Event event = lock(id);
        try {
            event.addSeats(seats);
        } catch (ArithmeticException overflow) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seat count exceeds maximum");
        }
        return EventMapper.response(event);
    }

    public void delete(Long id) {
        Event event = lock(id);
        if (bookings.existsByEventId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot delete an event with bookings");
        }
        events.delete(event);
    }

    private Event lock(Long id) {
        return events.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
    }
}
