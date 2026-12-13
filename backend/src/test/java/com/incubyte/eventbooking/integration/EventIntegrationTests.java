package com.incubyte.eventbooking.integration;

import com.incubyte.eventbooking.entity.Booking;
import com.incubyte.eventbooking.entity.Event;
import com.incubyte.eventbooking.entity.User;
import jakarta.persistence.EntityManager;
import com.incubyte.eventbooking.repository.EventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class EventIntegrationTests {
    @Autowired EventRepository events;
    private MockMvc mvc;
    private final String code = UUID.randomUUID().toString();
    private final LocalDateTime start = LocalDateTime.now(ZoneOffset.UTC).plusDays(5).withNano(0);
    private final String body = """
            {"eventCode":"%s","name":"Jazz Night","venue":"City Hall","category":"Music",
             "startsAt":"%s","ticketPrice":12.50,"availableSeats":10}
            """.formatted(code, start);

    @BeforeEach
    void setup(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private Event seed(String key, LocalDateTime time) {
        return events.saveAndFlush(new Event(key, "Jazz Night", "City Hall", "Music", time,
                new BigDecimal("12.50"), 10));
    }

    @Test
    void onlyAdminsCanCreateEvents() throws Exception {
        mvc.perform(post("/api/events").contentType("application/json").content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/events").with(user("sam")).contentType("application/json").content(body))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/events").with(user("admin").roles("ADMIN"))
                        .contentType("application/json").content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.eventCode").value(code)).andExpect(jsonPath("$.availableSeats").value(10));
        assertThat(events.existsByEventCode(code)).isTrue();
    }

    @Test
    void rejectsDuplicateCodesIgnoringCase() throws Exception {
        seed(code, start);
        mvc.perform(post("/api/events").with(user("admin").roles("ADMIN"))
                        .contentType("application/json").content(body.replace(code, code.toUpperCase())))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value("Event code already exists"));
    }

    @Test
    void rejectsMissingFieldsNegativePriceAndInvalidSeatCounts() throws Exception {
        for (String invalid : new String[]{"{}", body.replace("12.50", "-1"), body.replace(":10}", ":-1}"),
                body.replace(":10}", ":1.5}"), body.replace("City Hall", " ")}) {
            mvc.perform(post("/api/events").with(user("admin").roles("ADMIN"))
                            .contentType("application/json").content(invalid))
                    .andExpect(status().isBadRequest());
        }
        assertThat(events.existsByEventCode(code)).isFalse();
    }

    @Test
    void listsUpcomingEventsInStartOrderIncludingSoldOutEvents() throws Exception {
        seed(code + "-past", start.minusDays(10));
        seed(code + "-later", start.plusDays(1));
        events.saveAndFlush(new Event(code, "Free", "Hall", "Music", start, BigDecimal.ZERO, 0));
        mvc.perform(get("/api/events")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/events").with(user("sam"))).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].eventCode", not(hasItem(code + "-past"))))
                .andExpect(jsonPath("$[?(@.eventCode =~ /^" + code + ".*/)].eventCode",
                        contains(code, code + "-later")));
    }

    @Test
    void combinesTextDateAndPriceFiltersWithInclusiveBounds() throws Exception {
        seed(code, start);
        String day = start.toLocalDate().toString();
        mvc.perform(get("/api/events/search").with(user("sam"))
                        .param("name", "jAz").param("venue", "HALL").param("category", "music")
                        .param("from", day).param("to", day).param("minPrice", "12.50").param("maxPrice", "12.50"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].eventCode", hasItem(code)));
        for (String[] filter : new String[][]{
                {"name", "rock"}, {"venue", "garden"}, {"category", "sports"},
                {"from", start.plusDays(1).toLocalDate().toString()},
                {"to", start.minusDays(1).toLocalDate().toString()},
                {"minPrice", "13"}, {"maxPrice", "12"}, {"name", "%"}}) {
            mvc.perform(get("/api/events/search").with(user("sam")).param(filter[0], filter[1]))
                    .andExpect(status().isOk()).andExpect(jsonPath("$[*].eventCode", not(hasItem(code))));
        }
    }

    @Test
    void rejectsInvalidRanges() throws Exception {
        mvc.perform(get("/api/events/search").with(user("sam")).param("minPrice", "20").param("maxPrice", "10"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/events/search").with(user("sam")).param("from", "2030-02-01").param("to", "2030-01-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void editsFieldsRetainsOwnCodeAndRejectsAnotherEventsCode() throws Exception {
        Long id = seed(code, start).getId();
        seed(code + "-other", start);
        mvc.perform(put("/api/events/{id}", id).with(user("admin").roles("ADMIN"))
                        .contentType("application/json").content(body.replace("City Hall", "Park")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.venue").value("Park"));
        mvc.perform(put("/api/events/{id}", id).with(user("admin").roles("ADMIN"))
                        .contentType("application/json").content(body.replace(code, code + "-other")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value("Event code already exists"));
        assertThat(events.findById(id).orElseThrow().getVenue()).isEqualTo("Park");
    }

    @Test
    void addsPositiveWholeSeatsAndRejectsOverflow() throws Exception {
        Long id = seed(code, start).getId();
        String url = "/api/events/" + id + "/add-seats";
        mvc.perform(post(url).with(user("admin").roles("ADMIN"))
                        .contentType("application/json").content("{\"seats\":50}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.availableSeats").value(60));
        for (String seats : new String[]{"0", "-2", "1.5", "null", "2147483647"}) {
            mvc.perform(post(url).with(user("admin").roles("ADMIN"))
                            .contentType("application/json").content("{\"seats\":" + seats + "}"))
                    .andExpect(status().isBadRequest());
        }
        assertThat(events.findById(id).orElseThrow().getAvailableSeats()).isEqualTo(60);
    }

    @Test
    void deletesUnbookedEventAndReportsMissingIds() throws Exception {
        Long id = seed(code, start).getId();
        String url = "/api/events/" + id;
        mvc.perform(delete(url).with(user("admin").roles("ADMIN"))).andExpect(status().isNoContent());
        assertThat(events.existsById(id)).isFalse();
        mvc.perform(delete(url).with(user("admin").roles("ADMIN"))).andExpect(status().isNotFound());
        mvc.perform(put(url).with(user("admin").roles("ADMIN")).contentType("application/json").content(body))
                .andExpect(status().isNotFound());
        mvc.perform(post(url + "/add-seats").with(user("admin").roles("ADMIN"))
                        .contentType("application/json").content("{\"seats\":1}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void preservesBookingHistoryOnDelete(@Autowired EntityManager em) throws Exception {
        Event event = seed(code, start);
        User owner = new User("Sam", code + "@example.com", "test-hash");
        em.persist(owner);
        em.persist(new Booking(owner, event, 1));
        em.flush();
        mvc.perform(delete("/api/events/{id}", event.getId()).with(user("admin").roles("ADMIN")))
                .andExpect(status().isConflict());
        assertThat(events.existsById(event.getId())).isTrue();
    }
}
