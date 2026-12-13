package com.incubyte.eventbooking.integration;

import com.incubyte.eventbooking.entity.Event;
import com.incubyte.eventbooking.entity.User;
import com.incubyte.eventbooking.exception.InvalidBookingException;
import com.incubyte.eventbooking.repository.EventRepository;
import com.incubyte.eventbooking.repository.UserRepository;
import com.incubyte.eventbooking.service.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class BookingConcurrencyTests {
    @Autowired UserRepository users;
    @Autowired EventRepository events;
    @Autowired BookingService service;
    @Autowired JdbcTemplate jdbc;

    @Test
    void simultaneousRequestsCannotBothBuyTheLastSeat() throws Exception {
        // Worker transactions must see committed fixtures. Cleanup targets only this test's IDs.
        String key = UUID.randomUUID().toString();
        User user = users.save(new User("Sam", key + "@example.org", "test-only"));
        Event event = events.save(new Event(key, "Jazz", "Hall", "Music",
                LocalDateTime.now(ZoneOffset.UTC).plusDays(1), BigDecimal.TEN, 1));
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            CyclicBarrier start = new CyclicBarrier(2);
            Callable<Boolean> buy = () -> {
                start.await(10, TimeUnit.SECONDS);
                try {
                    service.book(user.getEmail(), event.getId(), 1);
                    return true;
                } catch (InvalidBookingException soldOut) {
                    return false;
                }
            };
            Future<Boolean> first = workers.submit(buy);
            Future<Boolean> second = workers.submit(buy);
            assertThat(first.get(20, TimeUnit.SECONDS)).isNotEqualTo(second.get(20, TimeUnit.SECONDS));
            assertThat(service.history(user.getEmail())).hasSize(1);
            assertThat(events.findById(event.getId()).orElseThrow().getAvailableSeats()).isZero();
        } finally {
            workers.shutdownNow();
            workers.awaitTermination(10, TimeUnit.SECONDS);
            jdbc.update("DELETE FROM bookings WHERE user_id = ? AND event_id = ?", user.getId(), event.getId());
            events.deleteById(event.getId());
            users.deleteById(user.getId());
        }
    }
}
