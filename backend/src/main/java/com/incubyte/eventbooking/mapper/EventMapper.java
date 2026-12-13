package com.incubyte.eventbooking.mapper;

import com.incubyte.eventbooking.dto.response.EventResponse;
import com.incubyte.eventbooking.entity.Event;

public final class EventMapper {
    private EventMapper() {
    }

    public static EventResponse response(Event event) {
        return new EventResponse(event.getId(), event.getEventCode(), event.getName(), event.getVenue(),
                event.getCategory(), event.getStartsAt(), event.getTicketPrice(), event.getAvailableSeats());
    }
}
