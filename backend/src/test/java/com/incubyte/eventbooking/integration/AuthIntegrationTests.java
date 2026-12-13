package com.incubyte.eventbooking.integration;

import com.incubyte.eventbooking.enums.Role;
import com.incubyte.eventbooking.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class AuthIntegrationTests {
    @Autowired UserRepository users;
    private MockMvc mvc;
    private final String email = UUID.randomUUID() + "@example.com";
    private final String registration = """
            {"name":"Sam","email":"%s","password":"test-pass-123","role":"ADMIN"}
            """.formatted(email);

    @BeforeEach
    void setup(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void registrationHashesPasswordAndPreventsSelfPromotion() throws Exception {
        mvc.perform(post("/api/auth/register").contentType("application/json").content(registration))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        var user = users.findByEmail(email).orElseThrow();
        assertThat(user.getRole()).isEqualTo(Role.USER);
        assertThat(new BCryptPasswordEncoder().matches("test-pass-123", user.getPasswordHash())).isTrue();
        mvc.perform(post("/api/auth/register").contentType("application/json").content(registration))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsInvalidRegistration() throws Exception {
        mvc.perform(post("/api/auth/register").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
    }

    private String login() throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content(registration))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").isString())
                .andReturn().getResponse().getContentAsString();
        return JsonMapper.builder().build().readTree(body).get("token").asString();
    }

    @Test
    void loginIssuesABearerTokenAndRejectsBadCredentials() throws Exception {
        mvc.perform(post("/api/auth/register").contentType("application/json").content(registration))
                .andExpect(status().isCreated());
        String token = login();
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("USER"));
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer invalid." + token))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content(registration.replace("test-pass-123", "wrong-password")))
                .andExpect(status().isUnauthorized());
    }
}
