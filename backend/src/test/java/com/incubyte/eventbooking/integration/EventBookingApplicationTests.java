package com.incubyte.eventbooking.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class EventBookingApplicationTests {

	@Test
	void connectsToBookingDatabase(@Autowired JdbcTemplate jdbc) {
		assertThat(jdbc.queryForObject("SELECT DATABASE()", String.class))
				.isEqualTo("event_booking");
	}

	@Test
	@Transactional
	void enforcesUniqueCodesAndPreservesBookingPrice(@Autowired JdbcTemplate jdbc) {
		String code = UUID.randomUUID().toString();
		String insertEvent = """
				INSERT INTO events (event_code, name, venue, category, starts_at, ticket_price, available_seats)
				VALUES (?, 'Jazz', 'Hall', 'Concert', UTC_TIMESTAMP() + INTERVAL 1 DAY, 12.50, 5)
				""";
		jdbc.update(insertEvent, code);
		assertThatThrownBy(() -> jdbc.update(insertEvent, code))
				.isInstanceOf(DuplicateKeyException.class);
		jdbc.update("INSERT INTO users (name, email, password_hash) VALUES ('Test', ?, 'test-only')",
				code + "@example.org");
		jdbc.update("""
				INSERT INTO bookings (user_id, event_id, tickets, total_price)
				SELECT u.id, e.id, 2, 2 * e.ticket_price FROM users u CROSS JOIN events e
				WHERE u.email = ? AND e.event_code = ?
				""", code + "@example.org", code);
		jdbc.update("UPDATE events SET ticket_price = 20 WHERE event_code = ?", code);
		assertThat(jdbc.queryForObject("""
				SELECT b.total_price FROM bookings b JOIN events e ON b.event_id = e.id
				WHERE e.event_code = ? AND b.status = 'CONFIRMED'
				""", java.math.BigDecimal.class, code)).isEqualByComparingTo("25.00");
	}

	@Test
	void hasInventoryAndTicketConstraints(@Autowired JdbcTemplate jdbc) {
		assertThat(jdbc.queryForList("""
				SELECT constraint_name FROM information_schema.table_constraints
				WHERE table_schema = DATABASE() AND constraint_type = 'CHECK'
				""", String.class)).contains("chk_events_seats", "chk_bookings_tickets");
	}
}
