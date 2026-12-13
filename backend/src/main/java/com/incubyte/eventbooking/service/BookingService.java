package com.incubyte.eventbooking.service;

import com.incubyte.eventbooking.dto.response.BookingResponse;
import com.incubyte.eventbooking.entity.Booking;
import com.incubyte.eventbooking.entity.Event;
import com.incubyte.eventbooking.entity.User;
import com.incubyte.eventbooking.exception.InvalidBookingException;
import com.incubyte.eventbooking.mapper.BookingMapper;
import com.incubyte.eventbooking.repository.BookingRepository;
import com.incubyte.eventbooking.repository.EventRepository;
import com.incubyte.eventbooking.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
@RequiredArgsConstructor
@Transactional
public class BookingService {
    private final BookingRepository bookings;
    private final EventRepository events;
    private final UserRepository users;

    public BookingResponse book(String email, Long eventId, int tickets) {
        User owner = owner(email);
        Event event = lockUpcomingEvent(eventId);
        event.reserve(tickets);
        return BookingMapper.response(bookings.save(new Booking(owner, event, tickets)));
    }

    private Event lockUpcomingEvent(Long id) {
        Event event = events.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        if (!event.getStartsAt().isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
            throw new InvalidBookingException("Event has already started");
        }
        return event;
    }

    private User owner(String email) {
        return users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
