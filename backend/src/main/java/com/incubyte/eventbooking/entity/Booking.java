package com.incubyte.eventbooking.entity;

import com.incubyte.eventbooking.exception.InvalidBookingException;
import com.incubyte.eventbooking.enums.BookingStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "bookings")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Booking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(nullable = false)
    private int tickets;

    @Column(nullable = false, precision = 22, scale = 2, updatable = false)
    private BigDecimal totalPrice;

    @Column(nullable = false, updatable = false)
    private LocalDateTime bookedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status = BookingStatus.CONFIRMED;

    public Booking(User user, Event event, int tickets) {
        this.user = user;
        this.event = event;
        this.tickets = tickets;
        this.totalPrice = event.getTicketPrice().multiply(BigDecimal.valueOf(tickets));
        this.bookedAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    public void cancel() {
        if (status == BookingStatus.CANCELLED) {
            throw new InvalidBookingException("Booking already cancelled");
        }
        status = BookingStatus.CANCELLED;
    }
}
