package com.incubyte.eventbooking.integration;

import com.incubyte.eventbooking.entity.Booking;
import com.incubyte.eventbooking.entity.Event;
import com.incubyte.eventbooking.entity.User;
import com.incubyte.eventbooking.repository.BookingRepository;
import com.incubyte.eventbooking.repository.EventRepository;
import com.incubyte.eventbooking.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class RepositoryTests {
    @Autowired
    private UserRepository users;

    @Autowired
    private BookingRepository bookings;

    @Autowired
    private EventRepository events;

    @Autowired
    private EntityManager em;

    @Test
    void findsRegisteredEmailsUsingTheSameCaseRulesAsTheUniqueIndex() {
        String email = UUID.randomUUID() + "@example.org";
        assertThat(users.existsByEmail(email)).isFalse();
        assertThat(users.findByEmail(email)).isEmpty();

        User user = users.saveAndFlush(new User("Sam", email, "test-hash"));
        em.clear();

        assertThat(users.existsByEmail(email.toUpperCase(Locale.ROOT))).isTrue();
        assertThat(users.findByEmail(email)).map(User::getId).contains(user.getId());
    }

    private Event newEvent(String category, LocalDateTime start) {
        return events.save(new Event(UUID.randomUUID().toString(), "Jazz", "Hall", category,
                start, new BigDecimal("12.50"), 10));
    }

    @Test
    void checksCodesWithoutRejectingAnUnchangedCodeOnUpdate() {
        Event event = newEvent("Concert", LocalDateTime.now().plusDays(2));
        String code = event.getEventCode();
        assertThat(events.existsByEventCode(code)).isTrue();
        assertThat(events.existsByEventCodeAndIdNot(code, event.getId())).isFalse();
        assertThat(events.existsByEventCodeAndIdNot(code, -1L)).isTrue();
    }

    @Test
    void filtersFutureEventsByCategoryAndStartTime() {
        String category = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();
        newEvent(category, now.minusDays(1));
        Event upcoming = newEvent(category, now.plusDays(1));
        newEvent("Other", now.plusDays(1));
        em.flush();
        em.clear();

        Specification<Event> upcomingInCategory = (root, query, cb) -> cb.and(
                cb.equal(root.get("category"), category),
                cb.greaterThan(root.get("startsAt"), now));
        assertThat(events.findAll(upcomingInCategory))
                .extracting(Event::getId).containsExactly(upcoming.getId());
    }

    @Test
    void locksTheEventForSeatChanges() {
        Long id = newEvent("Concert", LocalDateTime.now().plusDays(1)).getId();
        em.flush();
        em.clear();

        Event locked = events.findByIdForUpdate(id).orElseThrow();
        assertThat(em.getLockMode(locked)).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
        assertThat(events.findByIdForUpdate(-1L)).isEmpty();
    }

    private User newUser() {
        return users.save(new User("Sam", UUID.randomUUID() + "@example.org", "test-hash"));
    }

    @Test
    void returnsOnlyTheOwnersBookingsNewestFirst() {
        User owner = newUser();
        User other = newUser();
        Event event = newEvent("Concert", LocalDateTime.now().plusDays(2));
        Booking first = bookings.save(new Booking(owner, event, 1));
        bookings.save(new Booking(other, event, 2));
        Booking latest = bookings.save(new Booking(owner, event, 3));
        em.flush();
        em.clear();

        assertThat(bookings.findByUserIdOrderByBookedAtDescIdDesc(owner.getId()))
                .extracting(Booking::getId).containsExactly(latest.getId(), first.getId());
    }

    @Test
    void locksABookingForCancellationOnlyForItsOwner() {
        User owner = newUser();
        User other = newUser();
        Event event = newEvent("Concert", LocalDateTime.now().plusDays(2));
        Long id = bookings.saveAndFlush(new Booking(owner, event, 1)).getId();
        em.clear();

        assertThat(bookings.findForUpdateByIdAndUserId(id, other.getId())).isEmpty();
        Booking locked = bookings.findForUpdateByIdAndUserId(id, owner.getId()).orElseThrow();
        assertThat(em.getLockMode(locked)).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
    }
}
