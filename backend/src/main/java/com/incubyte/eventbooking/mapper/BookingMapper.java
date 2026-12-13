package com.incubyte.eventbooking.mapper;

import com.incubyte.eventbooking.dto.response.BookingResponse;
import com.incubyte.eventbooking.entity.Booking;

public final class BookingMapper {
    private BookingMapper() {
    }

    public static BookingResponse response(Booking booking) {
        var event = booking.getEvent();
        return new BookingResponse(booking.getId(), event.getId(), event.getName(), event.getStartsAt(),
                booking.getTickets(), booking.getTotalPrice(), booking.getBookedAt(), booking.getStatus());
    }
}
