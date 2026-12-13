package com.incubyte.eventbooking.integration;

import com.incubyte.eventbooking.entity.Booking;
import com.incubyte.eventbooking.entity.Event;
import com.incubyte.eventbooking.entity.User;
import com.incubyte.eventbooking.repository.BookingRepository;
import com.incubyte.eventbooking.repository.EventRepository;
import com.incubyte.eventbooking.repository.UserRepository;
import com.incubyte.eventbooking.security.JwtService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class BookingIntegrationTests {
    @Autowired EventRepository events;
    @Autowired UserRepository users;
    @Autowired BookingRepository bookings;
    @Autowired JwtService jwt;
    @Autowired EntityManager em;
    private MockMvc mvc;
    private User owner;
    private Event event;
    private String bearer;

    @BeforeEach
    void setup(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        owner = newUser();
        bearer = "Bearer " + jwt.issue(owner.getEmail());
        event = newEvent(1);
    }

    private User newUser() {
        return users.save(new User("Sam", UUID.randomUUID() + "@example.com", "test-only"));
    }

    private Event newEvent(int days) {
        return events.save(new Event(UUID.randomUUID().toString(), "Jazz", "Hall", "Music",
                LocalDateTime.now(ZoneOffset.UTC).plusDays(days), new BigDecimal("10.25"), 3));
    }

    private ResultActions book(Long id, String count) throws Exception {
        return mvc.perform(post("/api/events/{id}/book", id).header("Authorization", bearer)
                .contentType("application/json").content("{\"tickets\":" + count + "}"));
    }

    @Test
    void recordsTotalAndDecrementsSeatsTogether() throws Exception {
        book(event.getId(), "2").andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalPrice").value(20.50))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.bookedAt").exists());
        em.flush();
        em.clear();
        assertThat(events.findById(event.getId()).orElseThrow().getAvailableSeats()).isOne();
        assertThat(bookings.findByUserIdOrderByBookedAtDescIdDesc(owner.getId()))
                .extracting(Booking::getTickets).containsExactly(2);
    }

    @Test
    void rejectsInvalidCountsPastEventsAndUnknownEvents() throws Exception {
        for (String count : new String[]{"0", "-1", "1.5", "null", "4"}) {
            book(event.getId(), count).andExpect(status().isBadRequest());
        }
        Event past = newEvent(-1);
        book(past.getId(), "1").andExpect(status().isBadRequest());
        book(-1L, "1").andExpect(status().isNotFound());
        assertThat(event.getAvailableSeats()).isEqualTo(3);
        assertThat(past.getAvailableSeats()).isEqualTo(3);
        assertThat(bookings.findByUserIdOrderByBookedAtDescIdDesc(owner.getId())).isEmpty();
    }

    @Test
    void sellsLastSeatsExactlyOnce() throws Exception {
        book(event.getId(), "3").andExpect(status().isCreated());
        book(event.getId(), "1").andExpect(status().isBadRequest());
        assertThat(event.getAvailableSeats()).isZero();
    }

    @Test
    void historyIncludesOnlyMyBookingsWithOriginalPrices() throws Exception {
        bookings.save(new Booking(newUser(), event, 1));
        book(event.getId(), "2").andExpect(status().isCreated());
        event.update(event.getEventCode(), "Jazz", "Hall", "Music", event.getStartsAt(),
                new BigDecimal("99.00"), 1);
        em.flush();
        em.clear();
        mvc.perform(get("/api/bookings/me").header("Authorization", bearer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].totalPrice").value(20.50))
                .andExpect(jsonPath("$[0].eventName").value("Jazz"));
    }

    @Test
    void onlyOwnerCanCancelAndSeatsAreRestoredOnce() throws Exception {
        book(event.getId(), "2").andExpect(status().isCreated());
        Booking booking = bookings.findByUserIdOrderByBookedAtDescIdDesc(owner.getId()).get(0);
        String url = "/api/bookings/" + booking.getId() + "/cancel";
        String other = "Bearer " + jwt.issue(newUser().getEmail());
        mvc.perform(post(url).header("Authorization", other)).andExpect(status().isNotFound());
        assertThat(event.getAvailableSeats()).isOne();
        mvc.perform(post(url).header("Authorization", bearer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(post(url).header("Authorization", bearer)).andExpect(status().isBadRequest());
        em.flush();
        em.clear();
        assertThat(events.findById(event.getId()).orElseThrow().getAvailableSeats()).isEqualTo(3);
        mvc.perform(get("/api/bookings/me").header("Authorization", bearer))
                .andExpect(jsonPath("$[0].status").value("CANCELLED"));
    }

    @Test
    void refusesCancellationAfterStart() throws Exception {
        Event past = newEvent(-1);
        Booking booking = bookings.save(new Booking(owner, past, 1));
        mvc.perform(post("/api/bookings/{id}/cancel", booking.getId()).header("Authorization", bearer))
                .andExpect(status().isBadRequest());
        assertThat(past.getAvailableSeats()).isEqualTo(3);
    }
}
