-- Run once in MySQL Workbench as an administrator.
-- Copy the generated password from the result into application-local.properties.
CREATE DATABASE IF NOT EXISTS event_booking CHARACTER SET utf8mb4;
CREATE USER 'event_booking_app'@'localhost' IDENTIFIED BY RANDOM PASSWORD;
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, DROP, REFERENCES
    ON event_booking.* TO 'event_booking_app'@'localhost';
