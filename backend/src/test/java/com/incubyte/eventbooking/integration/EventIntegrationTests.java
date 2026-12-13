package com.incubyte.eventbooking.integration;

import com.incubyte.eventbooking.entity.Event;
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
}
