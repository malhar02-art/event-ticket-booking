CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('USER', 'ADMIN') NOT NULL DEFAULT 'USER',
    CONSTRAINT uq_users_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_ci;

CREATE TABLE events (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    event_code VARCHAR(64) NOT NULL,
    name VARCHAR(200) NOT NULL,
    venue VARCHAR(255) NOT NULL,
    category VARCHAR(100) NOT NULL,
    starts_at DATETIME(6) NOT NULL COMMENT 'UTC',
    ticket_price DECIMAL(12, 2) NOT NULL,
    available_seats INT NOT NULL,
    CONSTRAINT uq_events_code UNIQUE (event_code),
    CONSTRAINT chk_events_price CHECK (ticket_price >= 0),
    CONSTRAINT chk_events_seats CHECK (available_seats >= 0),
    INDEX idx_events_start (starts_at),
    INDEX idx_events_category_start (category, starts_at),
    INDEX idx_events_price (ticket_price)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_ci;

CREATE TABLE bookings (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    event_id BIGINT NOT NULL,
    tickets INT NOT NULL,
    total_price DECIMAL(22, 2) NOT NULL,
    booked_at DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),
    status ENUM('CONFIRMED', 'CANCELLED') NOT NULL DEFAULT 'CONFIRMED',
    CONSTRAINT fk_bookings_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_bookings_event FOREIGN KEY (event_id) REFERENCES events (id),
    CONSTRAINT chk_bookings_tickets CHECK (tickets >= 1),
    CONSTRAINT chk_bookings_total CHECK (total_price >= 0),
    INDEX idx_bookings_user_date (user_id, booked_at),
    INDEX idx_bookings_event_status (event_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
