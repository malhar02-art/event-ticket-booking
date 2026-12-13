package com.incubyte.eventbooking.entity;

import com.incubyte.eventbooking.exception.InvalidBookingException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Event {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String eventCode;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false)
    private String venue;

    @Column(nullable = false, length = 100)
    private String category;

    @Column(nullable = false)
    private LocalDateTime startsAt;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal ticketPrice;

    @Column(nullable = false)
    private int availableSeats;

    public Event(String eventCode, String name, String venue, String category,
                 LocalDateTime startsAt, BigDecimal ticketPrice, int availableSeats) {
        update(eventCode, name, venue, category, startsAt, ticketPrice, availableSeats);
    }

    public void reserve(int tickets) {
        if (tickets < 1 || tickets > availableSeats) {
            throw new InvalidBookingException("Ticket count must be positive and within available seats");
        }
        availableSeats -= tickets;
    }

    public void addSeats(int seats) {
        availableSeats = Math.addExact(availableSeats, seats);
    }

    public void update(String eventCode, String name, String venue, String category,
                       LocalDateTime startsAt, BigDecimal ticketPrice, int availableSeats) {
        this.eventCode = eventCode;
        this.name = name;
        this.venue = venue;
        this.category = category;
        this.startsAt = startsAt;
        this.ticketPrice = ticketPrice;
        this.availableSeats = availableSeats;
    }
}
