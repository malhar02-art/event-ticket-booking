package com.incubyte.eventbooking.integration;

import com.incubyte.eventbooking.entity.Booking;
import com.incubyte.eventbooking.entity.Event;
import com.incubyte.eventbooking.entity.User;
import com.incubyte.eventbooking.enums.BookingStatus;
import com.incubyte.eventbooking.enums.Role;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class EntityMappingTests {
    @PersistenceContext
    private EntityManager em;

    @Test
    void enumNamesMatchMySqlValues() {
        assertThat(Role.values()).extracting(Enum::name).containsExactly("USER", "ADMIN");
        assertThat(BookingStatus.values()).extracting(Enum::name).containsExactly("CONFIRMED", "CANCELLED");
    }

    @Test
    void registersAllThreeEntities() {
        assertThat(em.getMetamodel().getEntities()).extracting(e -> e.getJavaType().getName())
                .contains(User.class.getName(), Event.class.getName(), Booking.class.getName());
    }

    @Test
    void reloadsBookingWithItsOwnerEventAndOriginalTotal() {
        String code = UUID.randomUUID().toString();
        User user = new User("Sam", code + "@example.org", "test-hash");
        LocalDateTime start = LocalDateTime.of(2035, 6, 1, 18, 30);
        Event event = new Event(code, "Jazz", "Hall", "Concert", start, new BigDecimal("12.35"), 10);
        em.persist(user);
        em.persist(event);
        Booking booking = new Booking(user, event, 3);
        em.persist(booking);
        em.flush();
        em.clear();

        Booking saved = em.find(Booking.class, booking.getId());
        assertThat(saved.getUser().getEmail()).isEqualTo(user.getEmail());
        assertThat(saved.getUser().getRole()).isEqualTo(Role.USER);
        assertThat(saved.getEvent().getEventCode()).isEqualTo(code);
        assertThat(saved.getEvent().getStartsAt()).isEqualTo(start);
        assertThat(saved.getEvent().getAvailableSeats()).isEqualTo(10);
        assertThat(saved.getTickets()).isEqualTo(3);
        assertThat(saved.getTotalPrice()).isEqualByComparingTo("37.05");
        assertThat(saved.getBookedAt()).isNotNull();
        assertThat(saved.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    }
}
