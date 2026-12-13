# Local MySQL setup

Use MySQL 8 on localhost port 3306 and Java 17 or newer. Run the commands below from the backend directory in PowerShell.

1. Run `setup-mysql.sql` once in MySQL Workbench as an administrator. The CREATE USER result contains a generated password. If the account already exists, use its existing credentials.
2. Save the following in `backend/application-local.properties` with your password. Escape any literal backslash as two backslashes. Git ignores this file. Keep it private, including when sharing the project outside Git.

   ```properties
   spring.datasource.username=event_booking_app
   spring.datasource.password=
   ```

3. Verify the selected database and start the application.

   ```powershell
   .\mvnw.cmd "-Dspring.profiles.active=local" "-Dtest=EventBookingApplicationTests" test
   .\mvnw.cmd "-Dspring-boot.run.profiles=local" spring-boot:run
   ```

In IntelliJ, set the active Spring profile to `local`. Alternatively, set DB_USERNAME and DB_PASSWORD without the local profile.

Run the full suite with `.\mvnw.cmd test` and Docker running. The default integration test uses an isolated MySQL container. Reserve the local profile for the connection check and development.

Flyway applies pending migrations on startup, including during the local connection test. Use MySQL 8.0.16 or later for enforced CHECK constraints. Store event and booking times in UTC. Add new versioned migrations for schema changes once V1 has run.

## Authentication

Send JSON with `Content-Type: application/json`.

| Request | Body | Success |
| --- | --- | --- |
| POST /api/auth/register | name, email, password | 201 with email and USER role |
| POST /api/auth/login | email, password | 200 with a token field |
| GET /api/auth/me | None | 200 with the authenticated email and current role |

Passwords require at least eight characters and must fit within 72 UTF-8 bytes. Public registration always creates a USER. Admin privileges must be assigned separately by a trusted database administrator.

Send `Authorization: Bearer <token>` on protected requests. Tokens expire after one hour. The application reads the account role from MySQL on each authenticated request. Event creation, edits, deletion and seat additions require ADMIN. Booking and cancellation require authentication. Ownership checks belong in the booking service.

For local development the application generates a signing key on startup. Restarting invalidates previously issued tokens. For persistent sessions across restarts or multiple instances, supply the same `JWT_SECRET` environment variable to each instance using a Base64-encoded random key of at least 32 bytes. Keep the secret out of source control.

Run `.\mvnw.cmd "-Dspring.profiles.active=local" "-Dtest=AuthIntegrationTests" test` to test registration, login and route permissions against local MySQL. Test transactions roll back after each test.
