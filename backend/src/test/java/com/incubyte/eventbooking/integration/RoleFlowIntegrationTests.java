package com.incubyte.eventbooking.integration;

import com.incubyte.eventbooking.entity.User;
import com.incubyte.eventbooking.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class RoleFlowIntegrationTests {
    @Autowired UserRepository users;
    @Autowired PasswordEncoder passwords;
    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;

    private String login(MockMvc mvc, String email, String portal, int expected) throws Exception {
        String body = """
                {"email":"%s","password":"test-only-123","portal":"%s"}
                """.formatted(email, portal);
        var response = mvc.perform(post("/api/auth/login").contentType("application/json").content(body))
                .andExpect(status().is(expected)).andReturn().getResponse();
        return "Bearer " + json.readTree(response.getContentAsString()).path("token").asString("");
    }

    @Test
    void separateAccountsPublishDiscoverAndBook(@Autowired WebApplicationContext context) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        String code = UUID.randomUUID().toString();
        String admin = "admin-" + code + "@example.org";
        String buyer = "buyer-" + code + "@example.org";
        String hash = passwords.encode("test-only-123");
        users.save(new User("Organizer", admin, hash));
        users.saveAndFlush(new User("Buyer", buyer, hash));
        jdbc.update("UPDATE users SET role='ADMIN' WHERE email=?", admin);
        em.clear();
        login(mvc, buyer, "ADMIN", 403);
        login(mvc, admin, "USER", 403);
        String organizer = login(mvc, admin, "ADMIN", 200);
        String customer = login(mvc, buyer, "USER", 200);
        String event = """
                {"eventCode":"%s","name":"%s","venue":"Hall","category":"Music",
                "startsAt":"2099-05-01T18:00:00","ticketPrice":25,"availableSeats":3}
                """.formatted(code, code);
        var created = mvc.perform(post("/api/events").header("Authorization", organizer)
                        .contentType("application/json").content(event))
                .andExpect(status().isCreated()).andReturn().getResponse();
        long id = json.readTree(created.getContentAsString()).get("id").asLong();
        mvc.perform(get("/api/events/search").param("name", code).header("Authorization", customer))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].eventCode").value(code));
        String path = "/api/events/" + id;
        mvc.perform(post(path + "/add-seats").header("Authorization", customer)
                        .contentType("application/json").content("{\"seats\":50}"))
                .andExpect(status().isForbidden());
        mvc.perform(post(path + "/add-seats").header("Authorization", organizer)
                        .contentType("application/json").content("{\"seats\":50}"))
                .andExpect(jsonPath("$.availableSeats").value(53));
        mvc.perform(post(path + "/book").header("Authorization", organizer)
                        .contentType("application/json").content("{\"tickets\":2}"))
                .andExpect(status().isForbidden());
        var booking = mvc.perform(post(path + "/book").header("Authorization", customer)
                        .contentType("application/json").content("{\"tickets\":2}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.totalPrice").value(50))
                .andReturn().getResponse();
        mvc.perform(get("/api/events/search").param("name", code).header("Authorization", organizer))
                .andExpect(jsonPath("$[0].availableSeats").value(51));
        String cancel = "/api/bookings/" + json.readTree(booking.getContentAsString()).get("id").asLong() + "/cancel";
        mvc.perform(post(cancel).header("Authorization", customer)).andExpect(status().isOk());
        mvc.perform(get("/api/bookings/me").header("Authorization", organizer)).andExpect(status().isForbidden());
    }
}
