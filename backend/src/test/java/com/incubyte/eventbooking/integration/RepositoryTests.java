package com.incubyte.eventbooking.integration;

import com.incubyte.eventbooking.entity.User;
import com.incubyte.eventbooking.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class RepositoryTests {
    @Autowired
    private UserRepository users;

    @Autowired
    private EntityManager em;

    @Test
    void findsRegisteredEmailsUsingTheSameCaseRulesAsTheUniqueIndex() {
        String email = UUID.randomUUID() + "@example.org";
        assertThat(users.existsByEmail(email)).isFalse();
        assertThat(users.findByEmail(email)).isEmpty();

        User user = users.saveAndFlush(new User("Sam", email, "test-hash"));
        em.clear();

        assertThat(users.existsByEmail(email.toUpperCase(java.util.Locale.ROOT))).isTrue();
        assertThat(users.findByEmail(email)).map(User::getId).contains(user.getId());
    }
}
